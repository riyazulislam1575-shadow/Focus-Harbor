package com.focusharbor.service.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.text.format.DateFormat
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.focusharbor.FocusHarborApplication
import com.focusharbor.MainActivity
import com.focusharbor.data.db.entity.AppPreferencesEntity
import com.focusharbor.data.db.entity.ScheduleEntity
import com.focusharbor.data.db.entity.TrackedAppEntity
import com.focusharbor.data.repository.AppBlockRulesRepository
import com.focusharbor.data.repository.PrototypeDefaults
import com.focusharbor.platform.AccessibilityBlockingGuard
import com.focusharbor.platform.BlockingGateDecision
import com.focusharbor.platform.BlockingNoOpReason
import com.focusharbor.platform.InstalledAppsResolver
import com.focusharbor.platform.ProtectionEnvironmentStatus
import java.time.Duration
import java.time.LocalDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Accessibility service backbone with Task 1.8 fail-safe enforcement, Task 2.1 surface detection,
 * Task 2.4 App Blocker foreground policy evaluation, Task 2.5 Website Blocker redirect-in-place,
 * and Task 2.10 runtime enforcement overlays & 10-second Hard Lock:
 * - Tracks live bind/connection state (`isConnected`) for `ProtectionStatusChecker` and `ProtectionMonitor`.
 * - Before evaluating or rendering any blocker trigger, consults [AccessibilityBlockingGuard];
 *   if Accessibility permission is revoked or the service was stopped, blocking strictly no-ops
 *   and any active overlays are dismissed.
 * - Filters to candidate platforms or resolved browser packages before reading the node tree and
 *   throttles content-change bursts to keep navigation responsive (`07_BugFixes.md` §16a).
 */
class FocusAccessibilityService : AccessibilityService() {

    private var serviceScope: CoroutineScope? = null
    private var overlayController: FocusEnforcementOverlayController? = null
    private var prefsCollectorJob: Job? = null
    private var environmentCollectorJob: Job? = null
    private var blockedWebsitesCollectorJob: Job? = null
    private var schedulesCollectorJob: Job? = null
    private var trackedAppsCollectorJob: Job? = null
    private var allowanceCollectorJob: Job? = null
    private var profileBoundaryJob: Job? = null
    private var websiteRedirectJob: Job? = null

    private val warningDeduplicator = RuntimeWarningDeduplicator()

    private val _activeProfilePackages = MutableStateFlow<Set<String>>(emptySet())
    val activeProfilePackages: StateFlow<Set<String>> = _activeProfilePackages.asStateFlow()

    @Volatile
    private var latestPreferences: AppPreferencesEntity? = null

    @Volatile
    private var latestBlockedDomains: List<String> = emptyList()

    @Volatile
    private var latestSchedules: List<ScheduleEntity> = emptyList()

    @Volatile
    private var latestTrackedAppsByPackage: Map<String, TrackedAppEntity>? = null

    @Volatile
    private var latestWhitelistedPackages: Set<String> = emptySet()

    @Volatile
    private var latestTemporaryUnlockPackages: Set<String> = emptySet()

    @Volatile
    private var latestFocusProfileBypassIds: Set<String> = emptySet()

    @Volatile
    private var isReelsShortsBypassActive: Boolean = false

    @Volatile
    private var isProtectionTemporarilyPaused: Boolean = false

    @Volatile
    private var browserPackages: Set<String> = emptySet()

    @Volatile
    private var launcherPackages: Set<String> = emptySet()

    @Volatile
    private var activeHardLockMeta: HardLockMeta? = null

    @Volatile
    private var lastContentInspectAtMs: Long = 0L

    @Volatile
    private var lastBrowserInspectAtMs: Long = 0L

    @Volatile
    private var lastLoggedKey: String? = null

    @Volatile
    private var lastLoggedBlockedUrl: String? = null

    @Volatile
    private var pendingRedirectUrl: String? = null

    @Volatile
    private var lastForegroundPackage: String? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        _isConnected.value = true

        val app = applicationContext as? FocusHarborApplication ?: return
        overlayController = FocusEnforcementOverlayController(this)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { serviceScope = it }
        prefsCollectorJob = scope.launch {
            app.appPreferencesRepository.preferencesFlow.collect { prefs ->
                latestPreferences = prefs
                app.attemptCounter.onProtectionEnabledChanged(prefs.protectionEnabled)
                overlayController?.updateThemeAndLanguage(prefs.theme, prefs.language)
                if (!prefs.protectionEnabled) {
                    activeHardLockMeta = null
                    lastLoggedKey = null
                    warningDeduplicator.clearAll()
                }
                reconcileActiveOverlays(app, prefsOverride = prefs)
            }
        }
        environmentCollectorJob = scope.launch {
            app.protectionMonitor.environmentFlow.collect { env ->
                reconcileActiveOverlays(app, envOverride = env)
            }
        }
        allowanceCollectorJob = scope.launch {
            runCatching { app.pauseAllowanceRepository.reconcileNow() }
            var previousUnlockPackages = latestTemporaryUnlockPackages
            var previousProfileBypassIds = latestFocusProfileBypassIds
            var previousReelsBypass = isReelsShortsBypassActive
            var previousProtectionPause = isProtectionTemporarilyPaused
            app.pauseAllowanceRepository.snapshotFlow.collect { snapshot ->
                val nextUnlockPackages = snapshot?.activeAppUnlockPackages.orEmpty()
                val nextProfileBypassIds = snapshot?.activeFocusProfileBypassIds.orEmpty()
                val nextReelsBypass = snapshot?.reelsShortsBypassActive == true
                val nextProtectionPause = snapshot?.protectionPauseActive == true
                latestTemporaryUnlockPackages = nextUnlockPackages
                latestFocusProfileBypassIds = nextProfileBypassIds
                isReelsShortsBypassActive = nextReelsBypass
                if (previousReelsBypass != nextReelsBypass) {
                    // Re-evaluate a still-visible surface after a temporary bypass starts or expires.
                    lastLoggedKey = null
                }
                isProtectionTemporarilyPaused = nextProtectionPause
                val allowancePolicyChanged =
                    previousUnlockPackages != nextUnlockPackages ||
                        previousProfileBypassIds != nextProfileBypassIds ||
                        previousReelsBypass != nextReelsBypass ||
                        previousProtectionPause != nextProtectionPause
                if (allowancePolicyChanged) {
                    if (nextProtectionPause) {
                        lastLoggedKey = null
                    }
                    recomputeActiveProfileUnion(app)
                    reconcileActiveOverlays(app)
                    if (!nextProtectionPause) {
                        val prefs = latestPreferences
                        val target = lastForegroundPackage
                        if (prefs?.protectionEnabled == true && !target.isNullOrBlank()) {
                            val env = app.protectionMonitor.environmentFlow.value
                            evaluateAppBlockerOnTransition(
                                app = app,
                                targetPackage = target,
                                protectionEnabled = prefs.protectionEnabled,
                                env = env,
                            )
                        }
                    }
                }
                previousUnlockPackages = nextUnlockPackages
                previousProfileBypassIds = nextProfileBypassIds
                previousReelsBypass = nextReelsBypass
                previousProtectionPause = nextProtectionPause
            }
        }
        blockedWebsitesCollectorJob = scope.launch {
            app.blockedWebsiteRepository.observeAll().collect { entries ->
                latestBlockedDomains = entries.map { it.domainOrUrlPattern }
            }
        }
        schedulesCollectorJob = scope.launch {
            app.scheduleRepository.observeAll().collect { schedules ->
                latestSchedules = schedules
                recomputeActiveProfilesAndScheduleBoundary(app)
                reconcileActiveOverlays(app)
            }
        }
        trackedAppsCollectorJob = scope.launch {
            app.appBlockRulesRepository.trackedAppsFlow.collect { rules ->
                latestTrackedAppsByPackage = rules.associateBy { it.packageName }
                latestWhitelistedPackages = rules
                    .filter { it.blockMode == AppBlockRulesRepository.BLOCK_MODE_WHITELIST }
                    .mapTo(mutableSetOf()) { it.packageName }
                recomputeActiveProfilesAndScheduleBoundary(app)
                reconcileActiveOverlays(app)
            }
        }
        scope.launch {
            val browserLookupStartedAt = SystemClock.uptimeMillis()
            browserPackages = InstalledAppsResolver.resolveBrowserPackages(this@FocusAccessibilityService)
            Log.d(
                APP_BLOCK_TAG,
                "browser_packages_loaded count=${browserPackages.size} " +
                    "elapsedMs=${SystemClock.uptimeMillis() - browserLookupStartedAt}",
            )
            launcherPackages = resolveHomePackages()
            Log.i(
                OVERLAY_PROBE_TAG,
                "service_ready launchers=${launcherPackages.sorted().joinToString()} " +
                    "trackedRulesReady=${latestTrackedAppsByPackage != null} uptimeMs=${SystemClock.uptimeMillis()}",
            )
            app.protectionMonitor.checkNow()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val targetPackage = event.packageName?.toString() ?: return
        if (targetPackage == packageName) return

        val isForegroundTransition =
            event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
                targetPackage != RuntimeEnforcementPolicy.SYSTEM_UI_PACKAGE &&
                targetPackage != lastForegroundPackage
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            Log.d(
                APP_BLOCK_TAG,
                "window_state pkg=$targetPackage foregroundTransition=$isForegroundTransition " +
                    "browserMatch=${targetPackage in browserPackages} " +
                    "uptimeMs=${SystemClock.uptimeMillis()}",
            )
        }

        if (isForegroundTransition) {
            Log.i(
                OVERLAY_PROBE_TAG,
                "foreground_transition pkg=$targetPackage uptimeMs=${SystemClock.uptimeMillis()}",
            )
            lastForegroundPackage = targetPackage
            lastLoggedKey = null
            lastLoggedBlockedUrl = null
            if (RuntimeEnforcementPolicy.shouldDismissWarningOnPackageSwitch(
                    warningPackageName = overlayController?.currentWarningAction()?.packageName,
                    newForegroundPackage = targetPackage,
                )
            ) {
                overlayController?.dismissWarning()
            }
        }

        val app = applicationContext as? FocusHarborApplication ?: return
        val env = app.protectionMonitor.environmentFlow.value
        val prefs = latestPreferences ?: return

        if (event.eventType == AccessibilityEvent.TYPE_VIEW_CLICKED &&
            (targetPackage in launcherPackages || targetPackage.contains("launcher", ignoreCase = true))
        ) {
            val clickedLabels = collectLauncherClickLabels(event)
            val clickAction = resolveFullBlockActionFromLauncherClick(event, clickedLabels)
            Log.i(
                OVERLAY_PROBE_TAG,
                "launcher_click pkg=$targetPackage knownLauncher=${targetPackage in launcherPackages} " +
                    "labels=${clickedLabels.joinToString("|").take(240)} " +
                    "ruleCount=${latestTrackedAppsByPackage?.size ?: -1} match=${clickAction?.packageName ?: "none"} " +
                    "uptimeMs=${SystemClock.uptimeMillis()}",
            )
            if (clickAction != null) {
                serviceScope?.launch(Dispatchers.Main.immediate) {
                    Log.i(
                        OVERLAY_PROBE_TAG,
                        "launcher_click_dispatch_start pkg=${clickAction.packageName} uptimeMs=${SystemClock.uptimeMillis()}",
                    )
                    dispatchEnforcementAction(app = app, action = clickAction)
                }
            }
        }

        if (enforceActiveHardLockIfNeeded(app = app, targetPackage = targetPackage, env = env, prefs = prefs)) {
            return
        }

        if (AccessibilitySurfaceDetector.isCandidatePackage(targetPackage)) {
            inspectReelsAndShortsSurface(
                event = event,
                targetPackage = targetPackage,
                app = app,
                env = env,
                prefs = prefs,
            )
        }

        if (isForegroundTransition) {
            recomputeActiveProfileUnion(app)
            evaluateAppBlockerOnTransition(
                app = app,
                targetPackage = targetPackage,
                protectionEnabled = prefs.protectionEnabled,
                env = env,
            )
        }

        if (
            event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
                event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) {
            val isBrowserPackage = targetPackage in browserPackages
            if (isBrowserPackage) {
                if (overlayController?.isBlockingOverlayVisibleFor(targetPackage) == true) {
                    Log.d(APP_BLOCK_TAG, "browser_inspection_skipped_blocked_overlay pkg=$targetPackage")
                } else {
                    val inspectStartedAt = SystemClock.uptimeMillis()
                    Log.d(APP_BLOCK_TAG, "browser_inspection_start pkg=$targetPackage")
                    inspectBrowserUrlBar(
                        event = event,
                        targetPackage = targetPackage,
                        app = app,
                        env = env,
                        prefs = prefs,
                    )
                    Log.d(
                        APP_BLOCK_TAG,
                        "browser_inspection_end pkg=$targetPackage " +
                            "elapsedMs=${SystemClock.uptimeMillis() - inspectStartedAt}",
                    )
                }
            }
        }
    }

    private fun enforceActiveHardLockIfNeeded(
        app: FocusHarborApplication,
        targetPackage: String,
        env: ProtectionEnvironmentStatus,
        prefs: AppPreferencesEntity,
    ): Boolean {
        val remainingSeconds = app.attemptCounter.hardLockRemainingSeconds()
        if (!RuntimeEnforcementPolicy.shouldProcessHardLock(
                remainingSeconds = remainingSeconds,
                hardLockMetadataPresent = activeHardLockMeta != null,
                hardLockOverlayVisible = overlayController?.isHardLockOverlayVisible() == true,
            )
        ) {
            // Do not let an idle Hard Lock check clear an unrelated App Blocker/Reels block card.
            return false
        }
        val gate = AccessibilityBlockingGuard.evaluateBlockingGate(
            protectionEnabled = prefs.protectionEnabled,
            env = env,
            isPaused = isProtectionTemporarilyPaused,
            packageName = targetPackage,
            systemExemptPackages = app.appBlockRulesRepository.systemPackagesSnapshot(),
        )
        val homes = launcherPackages.ifEmpty {
            resolveHomePackages().also { launcherPackages = it }
        }
        return when (
            RuntimeEnforcementPolicy.resolveHardLockDisposition(
                targetPackage = targetPackage,
                gate = gate,
                launcherPackages = homes,
                remainingSeconds = remainingSeconds,
            )
        ) {
            HardLockTargetDisposition.ABORT_HARD_LOCK_AND_CLEAR_OVERLAY -> {
                activeHardLockMeta = null
                overlayController?.clearAll()
                false
            }
            HardLockTargetDisposition.ALLOW_SYSTEM_EXEMPT_APP -> {
                // Standing exempt system apps (Dialer, Contacts, Messages, Camera) stay unobstructed
                // while preserving the active hard-lock countdown for non-exempt apps.
                overlayController?.clearAll()
                true
            }
            HardLockTargetDisposition.KEEP_OVERLAY_WITHOUT_HOME_ACTION,
            HardLockTargetDisposition.KEEP_AT_HOME_AND_SHOW_OVERLAY -> {
                val action = RuntimeEnforcementPolicy.resolveOngoingHardLockAction(
                    remainingSeconds = remainingSeconds,
                    hardLockMeta = activeHardLockMeta,
                ) ?: return false
                showHardLockOverlay(app, action)
                true
            }
            HardLockTargetDisposition.FORCE_HOME_AND_SHOW_OVERLAY -> {
                val action = RuntimeEnforcementPolicy.resolveOngoingHardLockAction(
                    remainingSeconds = remainingSeconds,
                    hardLockMeta = activeHardLockMeta,
                ) ?: return false
                requestHomeActionWithoutBlockingUi()
                showHardLockOverlay(app, action)
                true
            }
        }
    }

    private fun inspectReelsAndShortsSurface(
        event: AccessibilityEvent,
        targetPackage: String,
        app: FocusHarborApplication,
        env: ProtectionEnvironmentStatus,
        prefs: AppPreferencesEntity,
    ) {
        val gate = AccessibilityBlockingGuard.evaluateBlockingGate(
            protectionEnabled = prefs.protectionEnabled,
            env = env,
            isPaused = isProtectionTemporarilyPaused,
            packageName = targetPackage,
            systemExemptPackages = app.appBlockRulesRepository.systemPackagesSnapshot(),
        )
        if (gate is BlockingGateDecision.NoOp) {
            // Fail-safe no-op whenever permission is revoked, service is disconnected, or Protection is off.
            lastLoggedKey = null
            if (gate.reason != BlockingNoOpReason.SYSTEM_APP_EXEMPT) {
                overlayController?.clearAll()
            }
            return
        }

        if (overlayController?.isBlockingOverlayVisibleFor(targetPackage) == true) {
            return
        }

        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            val nowMs = SystemClock.elapsedRealtime()
            if (nowMs - lastContentInspectAtMs < CONTENT_EVENT_THROTTLE_MS) {
                return
            }
            lastContentInspectAtMs = nowMs
        }

        val snapshot = runCatching {
            AccessibilityNodeExtractor.extract(
                event = event,
                root = rootInActiveWindow,
                targetPackage = targetPackage,
            )
        }.getOrNull() ?: return

        val toggles = ReelsShortsConfigParser.parseToggles(prefs.reelsShortsToggles)
        when (
            val outcome = AccessibilitySurfaceDetector.inspectWithGuard(
                snapshot = snapshot,
                protectionEnabled = prefs.protectionEnabled,
                env = env,
                toggles = toggles,
            )
        ) {
            is AccessibilityInspectionOutcome.Detected -> {
                val detected = outcome.result
                val logKey = "${targetPackage}:${detected.surface.shortFormSubType}:${detected.blockEnabled}"
                if (logKey != lastLoggedKey) {
                    lastLoggedKey = logKey
                    Log.d(
                        TAG,
                        "Detected surface=${detected.surface.shortFormSubType} " +
                            "app=${detected.surface.platform.appId} " +
                            "pkg=$targetPackage " +
                            "blockEnabled=${detected.blockEnabled} " +
                            "countsTowardLock=${detected.surface.countsTowardLock} " +
                            "reason=${detected.reason}",
                    )
                    if (detected.blockEnabled) {
                        val safetyActive = AttemptCounter.isSafetyModeActive(
                            safetyModeJson = prefs.safetyModeJson,
                            nowMillis = System.currentTimeMillis(),
                        )
                        serviceScope?.launch {
                            val decision = app.attemptCounter.onSurfaceDetected(
                                packageName = targetPackage,
                                surface = detected.surface,
                                blockEnabled = true,
                                reason = detected.reason,
                                protectionEnabled = prefs.protectionEnabled,
                                bypassActive = isReelsShortsBypassActive,
                                safetyModeActive = safetyActive,
                            )
                            Log.d(TAG, AttemptCounter.formatLogLine(decision))
                            if (decision is AttemptDecision.HardLockRequest) {
                                activeHardLockMeta = HardLockMeta(
                                    triggeredBySafetyMode = decision.triggeredBySafetyMode,
                                    sourceLabel = decision.sourceLabel,
                                )
                            }
                            val currentPrefs = latestPreferences ?: prefs
                            val currentEnv = app.protectionMonitor.environmentFlow.value
                            val currentGate = AccessibilityBlockingGuard.evaluateBlockingGate(
                                protectionEnabled = currentPrefs.protectionEnabled,
                                env = currentEnv,
                                isPaused = isProtectionTemporarilyPaused,
                                packageName = targetPackage,
                                systemExemptPackages = app.appBlockRulesRepository.systemPackagesSnapshot(),
                            )
                            if (currentGate !is BlockingGateDecision.Enforce) {
                                return@launch
                            }
                            val action = RuntimeEnforcementPolicy.resolveReelsAction(
                                decision = decision,
                                appLabel = resolveAppLabel(app = app, packageName = targetPackage),
                                hardLockMeta = activeHardLockMeta,
                            )
                            dispatchEnforcementAction(
                                app = app,
                                action = action,
                            )
                        }
                    }
                }
            }
            is AccessibilityInspectionOutcome.NoMatch -> {
                lastLoggedKey = null
            }
            is AccessibilityInspectionOutcome.Ignored -> {
                lastLoggedKey = null
            }
        }
    }

    private fun recomputeActiveProfileUnion(app: FocusHarborApplication): Set<String> {
        val now = LocalDateTime.now()
        val active = ActiveProfilePolicy.activeSchedules(
            schedules = latestSchedules,
            dateTime = now,
            bypassedProfileIds = latestFocusProfileBypassIds,
        )
        val union = ActiveProfilePolicy.blockedPackageUnion(
            activeSchedules = active,
            whitelistedPackages = latestWhitelistedPackages,
            systemPackages = app.appBlockRulesRepository.systemPackagesSnapshot(),
        )
        _activeProfilePackages.value = union
        return union
    }

    private fun recomputeActiveProfilesAndScheduleBoundary(app: FocusHarborApplication) {
        recomputeActiveProfileUnion(app)
        profileBoundaryJob?.cancel()
        val now = LocalDateTime.now()
        val next = ActiveProfilePolicy.nextBoundary(now, latestSchedules) ?: return
        val delayMs = Duration.between(now, next).toMillis().coerceAtLeast(1L)
        profileBoundaryJob = serviceScope?.launch {
            delay(delayMs)
            recomputeActiveProfilesAndScheduleBoundary(app)
            reconcileActiveOverlays(app)
            val prefs = latestPreferences
            val target = lastForegroundPackage
            if (prefs?.protectionEnabled == true && !isProtectionTemporarilyPaused && !target.isNullOrBlank()) {
                evaluateAppBlockerOnTransition(
                    app = app,
                    targetPackage = target,
                    protectionEnabled = prefs.protectionEnabled,
                    env = app.protectionMonitor.environmentFlow.value,
                )
            }
        }
    }

    private data class EvaluatedAppBlockerState(
        val rule: TrackedAppEntity?,
        val usedMinutes: Int,
        val blockingSchedule: ScheduleEntity?,
        val now: LocalDateTime,
        val decision: AppBlockDecision,
        val systemPackages: Set<String>,
    )

    private suspend fun evaluateAppBlockerState(
        app: FocusHarborApplication,
        targetPackage: String,
        systemPackages: Set<String> = app.appBlockRulesRepository.systemPackagesSnapshot(),
    ): EvaluatedAppBlockerState {
        val isTikTok = targetPackage in AccessibilitySurfaceDetector.TIKTOK_PACKAGES
        val cachedRules = latestTrackedAppsByPackage
        val rule = when {
            isTikTok -> null
            cachedRules == null -> app.appBlockRulesRepository.getRule(targetPackage)
            else -> cachedRules[targetPackage] ?: app.appBlockRulesRepository.getRule(targetPackage)
        }
        val usedMinutes = if (rule?.blockMode == AppBlockRulesRepository.BLOCK_MODE_TIME_LIMIT) {
            app.dailyUsageMeter.usedMinutesToday(targetPackage)
        } else {
            0
        }
        val perAppDecision = if (isTikTok) {
            AppBlockDecision.None
        } else {
            AppBlockPolicy.evaluate(
                rule = rule,
                usedMinutesToday = usedMinutes,
                tempUnlocked = targetPackage in latestTemporaryUnlockPackages,
            )
        }
        val now = LocalDateTime.now()
        val blockingSchedule = ActiveProfilePolicy.findBlockingSchedule(
            packageName = targetPackage,
            schedules = latestSchedules,
            dateTime = now,
            whitelistedPackages = latestWhitelistedPackages,
            systemPackages = systemPackages,
            bypassedProfileIds = latestFocusProfileBypassIds,
        )
        val finalDecision = AppBlockPolicy.applyFocusProfileBlock(
            appBlockDecision = perAppDecision,
            focusProfileBlocksPackage = blockingSchedule != null,
        )
        return EvaluatedAppBlockerState(
            rule = rule,
            usedMinutes = usedMinutes,
            blockingSchedule = blockingSchedule,
            now = now,
            decision = finalDecision,
            systemPackages = systemPackages,
        )
    }

    private suspend fun reconcileActiveOverlays(
        app: FocusHarborApplication,
        envOverride: ProtectionEnvironmentStatus? = null,
        prefsOverride: AppPreferencesEntity? = null,
    ) {
        val controller = overlayController ?: return
        val env = envOverride ?: app.protectionMonitor.environmentFlow.value
        val prefs = prefsOverride ?: latestPreferences
        val systemPackages = app.appBlockRulesRepository.systemPackagesSnapshot()

        val warningAction = controller.currentWarningAction()
        if (warningAction != null) {
            val warningGate = AccessibilityBlockingGuard.evaluateBlockingGate(
                protectionEnabled = prefs?.protectionEnabled == true,
                env = env,
                isPaused = isProtectionTemporarilyPaused,
                packageName = warningAction.packageName,
                systemExemptPackages = systemPackages,
            )
            if (warningGate !is BlockingGateDecision.Enforce) {
                controller.dismissWarning()
                warningDeduplicator.clearPackage(warningAction.packageName)
            } else {
                val evaluated = evaluateAppBlockerState(app, warningAction.packageName, systemPackages)
                if (evaluated.decision !is AppBlockDecision.Warning) {
                    controller.dismissWarning()
                }
            }
        }

        val blockingAction = controller.currentBlockingAction() ?: return
        val targetPackage = when (blockingAction) {
            is RuntimeEnforcementAction.ShowAppBlockCard -> blockingAction.packageName
            is RuntimeEnforcementAction.ShowReelsBlockCard -> blockingAction.packageName
            is RuntimeEnforcementAction.ShowHardLock -> lastForegroundPackage
            else -> null
        }
        val blockingGate = AccessibilityBlockingGuard.evaluateBlockingGate(
            protectionEnabled = prefs?.protectionEnabled == true,
            env = env,
            isPaused = isProtectionTemporarilyPaused,
            packageName = targetPackage,
            systemExemptPackages = systemPackages,
        )
        val appDecision = if (blockingAction is RuntimeEnforcementAction.ShowAppBlockCard &&
            blockingGate is BlockingGateDecision.Enforce
        ) {
            evaluateAppBlockerState(app, blockingAction.packageName, systemPackages).decision
        } else {
            null
        }
        val toggles = prefs?.reelsShortsToggles?.let { ReelsShortsConfigParser.parseToggles(it) }
        when (
            RuntimeEnforcementPolicy.reconcileBlockingOverlay(
                currentAction = blockingAction,
                gate = blockingGate,
                reelsShortsBypassActive = isReelsShortsBypassActive,
                reelsToggles = toggles,
                appBlockerDecision = appDecision,
                hardLockRemainingSeconds = app.attemptCounter.hardLockRemainingSeconds(),
            )
        ) {
            ActiveOverlayReconcileResult.KEEP -> Unit
            ActiveOverlayReconcileResult.DISMISS_BLOCK_CARD -> {
                lastLoggedKey = null
                controller.dismissBlockingOverlay()
            }
            ActiveOverlayReconcileResult.DISMISS_VISUAL_ONLY -> {
                controller.dismissBlockingOverlay()
            }
            ActiveOverlayReconcileResult.CLEAR_ALL_AND_RESET_HARD_LOCK -> {
                activeHardLockMeta = null
                lastLoggedKey = null
                controller.clearAll()
            }
        }
    }

    private fun collectLauncherClickLabels(event: AccessibilityEvent): List<String> {
        val labels = linkedSetOf<String>()
        fun addLabel(value: CharSequence?) {
            val label = value?.toString()?.trim().orEmpty()
            if (label.isNotEmpty()) labels += label
        }

        event.text.forEach(::addLabel)
        addLabel(event.contentDescription)

        var node = runCatching { event.source }.getOrNull()
        var depth = 0
        while (node != null && depth < 5) {
            val current = node ?: break
            addLabel(current.text)
            addLabel(current.contentDescription)
            val parent = runCatching { current.parent }.getOrNull()
            runCatching { current.recycle() }
            node = parent
            depth++
        }
        runCatching { node?.recycle() }
        return labels.toList()
    }

    private fun resolveFullBlockActionFromLauncherClick(
        event: AccessibilityEvent,
        clickedLabels: List<String>,
    ): RuntimeEnforcementAction.ShowAppBlockCard? {
        val sourcePackage = event.packageName?.toString() ?: return null
        if (sourcePackage !in launcherPackages && !sourcePackage.contains("launcher", ignoreCase = true)) return null
        if (clickedLabels.isEmpty()) return null

        val candidates = latestTrackedAppsByPackage?.values.orEmpty().filter { candidate ->
            candidate.blockMode == AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK &&
                candidate.category != AppBlockRulesRepository.CATEGORY_SYSTEM &&
                candidate.packageName !in latestTemporaryUnlockPackages &&
                candidate.displayName.isNotBlank()
        }
        val exactRule = candidates.firstOrNull { candidate ->
            val name = candidate.displayName.trim()
            clickedLabels.any { label -> label.equals(name, ignoreCase = true) }
        }
        val rule = exactRule ?: candidates
            .filter { candidate ->
                val name = candidate.displayName.trim()
                clickedLabels.any { label -> label.contains(name, ignoreCase = true) }
            }
            .maxByOrNull { it.displayName.trim().length }
            ?: return null

        return RuntimeEnforcementAction.ShowAppBlockCard(
            packageName = rule.packageName,
            appLabel = rule.displayName.ifBlank { rule.packageName },
            reason = AppBlockReason.FULL_BLOCK,
        )
    }

    private fun evaluateAppBlockerOnTransition(
        app: FocusHarborApplication,
        targetPackage: String,
        protectionEnabled: Boolean,
        env: ProtectionEnvironmentStatus,
    ) {
        val transitionStartedAt = SystemClock.uptimeMillis()
        Log.i(
            OVERLAY_PROBE_TAG,
            "block_eval_start pkg=$targetPackage rulesReady=${latestTrackedAppsByPackage != null} " +
                "uptimeMs=$transitionStartedAt",
        )
        val gate = AccessibilityBlockingGuard.evaluateBlockingGate(
            protectionEnabled = protectionEnabled,
            env = env,
            isPaused = isProtectionTemporarilyPaused,
            packageName = targetPackage,
            systemExemptPackages = app.appBlockRulesRepository.systemPackagesSnapshot(),
        )
        if (gate is BlockingGateDecision.NoOp) {
            overlayController?.clearAll()
            return
        }

        // Full-block rules are already in the service's tracked-app cache. Show their card directly
        // from the foreground transition instead of waiting for a Room lookup on the IO dispatcher.
        val cachedRule = latestTrackedAppsByPackage?.get(targetPackage)
        Log.i(
            OVERLAY_PROBE_TAG,
            "block_cache_lookup pkg=$targetPackage rulePresent=${cachedRule != null} " +
                "mode=${cachedRule?.blockMode} category=${cachedRule?.category} " +
                "elapsedSinceTransitionMs=${SystemClock.uptimeMillis() - transitionStartedAt}",
        )
        if (
            cachedRule != null &&
            cachedRule.category != AppBlockRulesRepository.CATEGORY_SYSTEM &&
            cachedRule.blockMode == AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK &&
            targetPackage !in latestTemporaryUnlockPackages &&
            targetPackage !in AccessibilitySurfaceDetector.TIKTOK_PACKAGES
        ) {
            val action = RuntimeEnforcementAction.ShowAppBlockCard(
                packageName = targetPackage,
                appLabel = cachedRule.displayName.takeIf { it.isNotBlank() } ?: targetPackage,
                reason = AppBlockReason.FULL_BLOCK,
            )
            Log.d(
                APP_BLOCK_TAG,
                "fast_cached_full_block pkg=$targetPackage uptimeMs=${SystemClock.uptimeMillis()}",
            )
            Log.i(
                OVERLAY_PROBE_TAG,
                "block_cache_hit pkg=$targetPackage elapsedSinceTransitionMs=${SystemClock.uptimeMillis() - transitionStartedAt}",
            )
            serviceScope?.launch(Dispatchers.Main.immediate) {
                if (lastForegroundPackage == targetPackage) {
                    dispatchEnforcementAction(app = app, action = action)
                }
            }
            return
        }

        serviceScope?.launch {
            val stateLookupStartedAt = SystemClock.uptimeMillis()
            val evaluated = evaluateAppBlockerState(
                app = app,
                targetPackage = targetPackage,
            )
            Log.i(
                OVERLAY_PROBE_TAG,
                "block_state_lookup_done pkg=$targetPackage elapsedMs=${SystemClock.uptimeMillis() - stateLookupStartedAt} " +
                    "elapsedSinceTransitionMs=${SystemClock.uptimeMillis() - transitionStartedAt}",
            )
            val rule = evaluated.rule
            val finalDecision = evaluated.decision
            if (finalDecision !is AppBlockDecision.None || (rule != null && rule.blockMode != AppBlockRulesRepository.BLOCK_MODE_NONE)) {
                Log.d(
                    APP_BLOCK_TAG,
                    "pkg=$targetPackage mode=${rule?.blockMode} usedMin=${evaluated.usedMinutes} decision=$finalDecision",
                )
            }

            if (lastForegroundPackage != targetPackage) {
                return@launch
            }
            val currentPrefs = latestPreferences
            val currentEnv = app.protectionMonitor.environmentFlow.value
            val currentGate = AccessibilityBlockingGuard.evaluateBlockingGate(
                protectionEnabled = currentPrefs?.protectionEnabled == true,
                env = currentEnv,
                isPaused = isProtectionTemporarilyPaused,
                packageName = targetPackage,
                systemExemptPackages = evaluated.systemPackages,
            )
            if (currentGate !is BlockingGateDecision.Enforce) {
                return@launch
            }

            val action = RuntimeEnforcementPolicy.resolveAppBlockerAction(
                packageName = targetPackage,
                appLabel = resolveAppLabel(app = app, packageName = targetPackage, fallback = rule?.displayName),
                decision = finalDecision,
                rule = rule,
                usedMinutesToday = evaluated.usedMinutes,
                blockingSchedule = evaluated.blockingSchedule,
                now = evaluated.now,
                is24Hour = DateFormat.is24HourFormat(this@FocusAccessibilityService),
                warningDeduplicator = warningDeduplicator,
            )
            dispatchEnforcementAction(
                app = app,
                action = action,
            )
        }
    }

    private suspend fun dispatchEnforcementAction(
        app: FocusHarborApplication,
        action: RuntimeEnforcementAction,
    ) = withContext(Dispatchers.Main.immediate) {
        if (action is RuntimeEnforcementAction.None) return@withContext

        val prefs = latestPreferences ?: return@withContext
        val env = app.protectionMonitor.environmentFlow.value
        val targetPackage = when (action) {
            is RuntimeEnforcementAction.ShowWarningBanner -> action.packageName
            is RuntimeEnforcementAction.ShowAppBlockCard -> action.packageName
            is RuntimeEnforcementAction.ShowReelsBlockCard -> action.packageName
            is RuntimeEnforcementAction.ShowHardLock -> null
            RuntimeEnforcementAction.None -> null
        }
        val gate = AccessibilityBlockingGuard.evaluateBlockingGate(
            protectionEnabled = prefs.protectionEnabled,
            env = env,
            isPaused = isProtectionTemporarilyPaused,
            packageName = targetPackage,
            systemExemptPackages = app.appBlockRulesRepository.systemPackagesSnapshot(),
        )
        if (gate !is BlockingGateDecision.Enforce) {
            overlayController?.clearAll()
            return@withContext
        }

        when (action) {
            RuntimeEnforcementAction.None -> Unit
            is RuntimeEnforcementAction.ShowWarningBanner -> {
                overlayController?.showWarning(action)
            }
            is RuntimeEnforcementAction.ShowAppBlockCard,
            is RuntimeEnforcementAction.ShowReelsBlockCard -> {
                overlayController?.showBlockCard(
                    action = action,
                    onGotIt = { dismissedAction ->
                        if (RuntimeEnforcementPolicy.shouldExitAppForAction(dismissedAction)) {
                            lastLoggedKey = null
                            if (targetPackage != null && lastForegroundPackage == targetPackage) {
                                lastForegroundPackage = null
                            }
                            requestHomeActionWithoutBlockingUi()
                        }
                    },
                    onBypassPin = { payload ->
                        lastLoggedKey = null
                        if (targetPackage != null && lastForegroundPackage == targetPackage) {
                            lastForegroundPackage = null
                        }
                        launchAllowanceHandoff(payload)
                    },
                )
            }
            is RuntimeEnforcementAction.ShowHardLock -> {
                showHardLockOverlay(app, action)
            }
        }

        // Keep an App Block card directly over the blocked app. Sending Home at the same time
        // can make some OEMs postpone that accessibility overlay until the launcher transition
        // finishes; the card already blocks input, and Got it still sends the user Home.
        val shouldSendHomeImmediately =
            RuntimeEnforcementPolicy.shouldExitAppForAction(action) &&
                action !is RuntimeEnforcementAction.ShowAppBlockCard
        if (shouldSendHomeImmediately) {
            requestHomeActionWithoutBlockingUi()
        }
    }

    private fun requestHomeActionWithoutBlockingUi() {
        serviceScope?.launch(Dispatchers.IO) {
            val threadName = Thread.currentThread().name
            val startedAt = SystemClock.uptimeMillis()
            Log.d(APP_BLOCK_TAG, "home_action_start thread=$threadName uptimeMs=$startedAt")
            val succeeded = runCatching { performGlobalAction(GLOBAL_ACTION_HOME) }.getOrDefault(false)
            Log.d(
                APP_BLOCK_TAG,
                "home_action_return succeeded=$succeeded " +
                    "elapsedMs=${SystemClock.uptimeMillis() - startedAt} thread=$threadName",
            )
        }
    }

    private fun showHardLockOverlay(
        app: FocusHarborApplication,
        action: RuntimeEnforcementAction.ShowHardLock,
    ) {
        overlayController?.showHardLock(
            initialAction = action,
            remainingSecondsProvider = { app.attemptCounter.hardLockRemainingSeconds() },
            canContinueHardLock = {
                val p = latestPreferences
                val env = app.protectionMonitor.environmentFlow.value
                _isConnected.value &&
                    AccessibilityBlockingGuard.canEnforceBlocking(
                        protectionEnabled = p?.protectionEnabled == true,
                        env = env,
                        isPaused = isProtectionTemporarilyPaused,
                    )
            },
            onHardLockExpired = {
                activeHardLockMeta = null
                lastLoggedKey = null
                lastForegroundPackage = null
                requestHomeActionWithoutBlockingUi()
            },
        )
    }

    private fun launchAllowanceHandoff(payload: AllowanceHandoffPayload) {
        val intent = Intent(this, MainActivity::class.java).apply {
            action = RuntimeEnforcementPolicy.ACTION_OPEN_ALLOWANCE_FROM_BLOCK
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP,
            )
            putExtra(RuntimeEnforcementPolicy.EXTRA_ALLOWANCE_SOURCE_ACTION, payload.sourceAction)
            putExtra(RuntimeEnforcementPolicy.EXTRA_ALLOWANCE_SCOPE, payload.scopeDescription)
            payload.targetPackageName?.let {
                putExtra(RuntimeEnforcementPolicy.EXTRA_ALLOWANCE_TARGET_PACKAGE, it)
            }
            payload.targetId?.let {
                putExtra(RuntimeEnforcementPolicy.EXTRA_ALLOWANCE_TARGET_ID, it)
            }
        }
        runCatching { startActivity(intent) }
    }

    private fun resolveAppLabel(
        app: FocusHarborApplication,
        packageName: String,
        fallback: String? = null,
    ): String {
        val cached = app.installedAppsCatalog.snapshot.value?.allInstalledLabels?.get(packageName)
        if (!cached.isNullOrBlank()) return cached

        val resolved = runCatching {
            val info = packageManager.getApplicationInfo(
                packageName,
                PackageManager.ApplicationInfoFlags.of(0L),
            )
            packageManager.getApplicationLabel(info).toString().trim()
        }.getOrNull()?.takeIf { it.isNotBlank() }

        return resolved ?: fallback?.takeIf { it.isNotBlank() } ?: packageName
    }

    private fun resolveHomePackages(): Set<String> {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val infos = runCatching {
            packageManager.queryIntentActivities(
                homeIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
            )
        }.getOrDefault(emptyList())
        return infos.mapNotNullTo(linkedSetOf()) { it.activityInfo?.packageName?.takeIf { pkg -> pkg.isNotBlank() } }
    }

    private fun inspectBrowserUrlBar(
        event: AccessibilityEvent,
        targetPackage: String,
        app: FocusHarborApplication,
        env: ProtectionEnvironmentStatus,
        prefs: AppPreferencesEntity,
    ) {
        val gate = AccessibilityBlockingGuard.evaluateBlockingGate(
            protectionEnabled = prefs.protectionEnabled,
            env = env,
            isPaused = isProtectionTemporarilyPaused,
            packageName = targetPackage,
            systemExemptPackages = app.appBlockRulesRepository.systemPackagesSnapshot(),
        )
        if (gate !is BlockingGateDecision.Enforce) {
            lastLoggedBlockedUrl = null
            return
        }

        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            val nowMs = SystemClock.elapsedRealtime()
            if (nowMs - lastBrowserInspectAtMs < CONTENT_EVENT_THROTTLE_MS) {
                return
            }
            lastBrowserInspectAtMs = nowMs
        }

        val blockedDomains = latestBlockedDomains
        if (blockedDomains.isEmpty()) return

        val root = runCatching { rootInActiveWindow }.getOrNull() ?: return
        val match = extractBrowserUrlBar(root) ?: run {
            lastLoggedBlockedUrl = null
            return
        }
        val detectedUrl = match.first
        val urlNode = match.second

        if (!WebsiteBlockPolicy.isBlocked(detectedUrl, blockedDomains)) {
            lastLoggedBlockedUrl = null
            return
        }

        val rawRedirect = WebsiteBlockPolicy.resolveRedirectUrl(prefs.websiteBlockerRedirectUrl)
        val redirectUrl = if (WebsiteBlockPolicy.isBlocked(rawRedirect, blockedDomains)) {
            PrototypeDefaults.WEBSITE_BLOCKER_REDIRECT_URL
        } else {
            rawRedirect
        }
        val detectedHost = WebsiteBlockPolicy.extractHost(detectedUrl)
        val redirectHost = WebsiteBlockPolicy.extractHost(redirectUrl)
        if (detectedHost != null && detectedHost == redirectHost) return
        if (WebsiteBlockPolicy.isBlocked(redirectUrl, blockedDomains)) return

        val urlKey = detectedUrl.trim()
        if (urlKey != lastLoggedBlockedUrl) {
            lastLoggedBlockedUrl = urlKey
            Log.d(
                WEBSITE_BLOCK_TAG,
                "Blocked url=$urlKey host=$detectedHost redirect=$redirectUrl pkg=$targetPackage",
            )
        }

        if (pendingRedirectUrl == urlKey && websiteRedirectJob?.isActive == true) {
            return
        }
        pendingRedirectUrl = urlKey

        // Attempt in-place omnibox text replacement + IME submit first (never force-exit browser).
        runCatching {
            urlNode.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
            val args = Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, redirectUrl)
            }
            val setOk = urlNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
            if (setOk) {
                urlNode.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
            }
        }

        websiteRedirectJob?.cancel()
        websiteRedirectJob = serviceScope?.launch {
            delay(WEBSITE_REDIRECT_FALLBACK_DELAY_MS)
            val currentRoot = runCatching { rootInActiveWindow }.getOrNull()
            val currentPkg = currentRoot?.packageName?.toString()
            if (currentPkg != null && currentPkg != targetPackage) {
                if (pendingRedirectUrl == urlKey) pendingRedirectUrl = null
                return@launch
            }
            val currentUrl = currentRoot?.let { extractBrowserUrlBar(it)?.first }
            val stillBlocked = currentUrl != null &&
                WebsiteBlockPolicy.isBlocked(currentUrl, latestBlockedDomains)
            if (stillBlocked) {
                val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(redirectUrl)).apply {
                    setPackage(targetPackage)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { startActivity(fallbackIntent) }
            }
            if (pendingRedirectUrl == urlKey) {
                pendingRedirectUrl = null
            }
        }
    }

    private fun extractBrowserUrlBar(root: AccessibilityNodeInfo): Pair<String, AccessibilityNodeInfo>? {
        val rootRect = Rect()
        root.getBoundsInScreen(rootRect)

        val collectedNodes = ArrayList<AccessibilityNodeInfo>(64)
        val candidates = ArrayList<BrowserUrlNodeCandidate>(64)
        val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        queue.addLast(root to 0)

        while (queue.isNotEmpty() && collectedNodes.size < MAX_BROWSER_NODES) {
            val (node, depth) = queue.removeFirst()
            val visible = runCatching { node.isVisibleToUser }.getOrDefault(true)
            val rect = Rect()
            node.getBoundsInScreen(rect)
            val idx = collectedNodes.size
            collectedNodes.add(node)
            candidates.add(
                BrowserUrlNodeCandidate(
                    index = idx,
                    className = node.className?.toString(),
                    text = node.text?.toString(),
                    boundsTop = rect.top,
                    isVisibleToUser = visible,
                ),
            )
            if (depth < MAX_BROWSER_DEPTH) {
                val childCount = node.childCount
                for (i in 0 until childCount) {
                    if (collectedNodes.size + queue.size >= MAX_BROWSER_NODES) break
                    val child = node.getChild(i) ?: continue
                    queue.addLast(child to (depth + 1))
                }
            }
        }

        val matchedIndex = WebsiteBlockPolicy.findUrlBarCandidateIndex(
            candidates = candidates,
            windowTop = rootRect.top,
            windowHeight = rootRect.height(),
        ) ?: return null

        val matchedNode = collectedNodes.getOrNull(matchedIndex) ?: return null
        val matchedText = candidates.getOrNull(matchedIndex)?.text?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return matchedText to matchedNode
    }

    override fun onInterrupt() {
    }

    override fun onUnbind(intent: Intent?): Boolean {
        _isConnected.value = false
        overlayController?.destroy()
        clearRuntimeScope()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        _isConnected.value = false
        overlayController?.destroy()
        clearRuntimeScope()
        super.onDestroy()
    }

    private fun clearRuntimeScope() {
        overlayController = null
        prefsCollectorJob?.cancel()
        prefsCollectorJob = null
        environmentCollectorJob?.cancel()
        environmentCollectorJob = null
        blockedWebsitesCollectorJob?.cancel()
        blockedWebsitesCollectorJob = null
        schedulesCollectorJob?.cancel()
        schedulesCollectorJob = null
        trackedAppsCollectorJob?.cancel()
        trackedAppsCollectorJob = null
        allowanceCollectorJob?.cancel()
        allowanceCollectorJob = null
        profileBoundaryJob?.cancel()
        profileBoundaryJob = null
        websiteRedirectJob?.cancel()
        websiteRedirectJob = null
        serviceScope?.cancel()
        serviceScope = null
        warningDeduplicator.clearAll()
        activeHardLockMeta = null
        launcherPackages = emptySet()
        latestPreferences = null
        latestBlockedDomains = emptyList()
        latestSchedules = emptyList()
        latestTrackedAppsByPackage = null
        latestWhitelistedPackages = emptySet()
        latestTemporaryUnlockPackages = emptySet()
        latestFocusProfileBypassIds = emptySet()
        isReelsShortsBypassActive = false
        isProtectionTemporarilyPaused = false
        _activeProfilePackages.value = emptySet()
        browserPackages = emptySet()
        lastLoggedKey = null
        lastLoggedBlockedUrl = null
        pendingRedirectUrl = null
        lastForegroundPackage = null
    }

    companion object {
        private const val TAG = "FocusSurfaceDetect"
        private const val APP_BLOCK_TAG = "FocusAppBlock"
        private const val OVERLAY_PROBE_TAG = "FHOverlayProbe"
        private const val WEBSITE_BLOCK_TAG = "FocusWebsiteBlock"
        private const val CONTENT_EVENT_THROTTLE_MS = 250L
        private const val WEBSITE_REDIRECT_FALLBACK_DELAY_MS = 800L
        private const val MAX_BROWSER_DEPTH = 20
        private const val MAX_BROWSER_NODES = 180

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        fun setConnectedForTest(connected: Boolean) {
            _isConnected.value = connected
        }
    }
}
