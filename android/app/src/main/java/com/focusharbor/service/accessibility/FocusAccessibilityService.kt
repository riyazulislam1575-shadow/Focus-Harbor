package com.focusharbor.service.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.focusharbor.FocusHarborApplication
import com.focusharbor.data.db.entity.AppPreferencesEntity
import com.focusharbor.data.db.entity.ScheduleEntity
import com.focusharbor.data.repository.AppBlockRulesRepository
import com.focusharbor.data.repository.PrototypeDefaults
import com.focusharbor.platform.AccessibilityBlockingGuard
import com.focusharbor.platform.BlockingGateDecision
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

/**
 * Accessibility service backbone with Task 1.8 fail-safe enforcement, Task 2.1 surface detection,
 * Task 2.4 App Blocker foreground policy evaluation, and Task 2.5 Website Blocker redirect-in-place:
 * - Tracks live bind/connection state (`isConnected`) for `ProtectionStatusChecker` and `ProtectionMonitor`.
 * - Before evaluating any blocker trigger, consults [AccessibilityBlockingGuard];
 *   if Accessibility permission is revoked or the service was stopped, blocking strictly no-ops.
 * - Filters to candidate platforms or resolved browser packages before reading the node tree and
 *   throttles content-change bursts to keep navigation responsive (`07_BugFixes.md` §16a).
 */
class FocusAccessibilityService : AccessibilityService() {

    private var serviceScope: CoroutineScope? = null
    private var prefsCollectorJob: Job? = null
    private var blockedWebsitesCollectorJob: Job? = null
    private var schedulesCollectorJob: Job? = null
    private var trackedAppsCollectorJob: Job? = null
    private var allowanceCollectorJob: Job? = null
    private var profileBoundaryJob: Job? = null
    private var websiteRedirectJob: Job? = null

    private val _activeProfilePackages = MutableStateFlow<Set<String>>(emptySet())
    val activeProfilePackages: StateFlow<Set<String>> = _activeProfilePackages.asStateFlow()

    @Volatile
    private var latestPreferences: AppPreferencesEntity? = null

    @Volatile
    private var latestBlockedDomains: List<String> = emptyList()

    @Volatile
    private var latestSchedules: List<ScheduleEntity> = emptyList()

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
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { serviceScope = it }
        prefsCollectorJob = scope.launch {
            app.appPreferencesRepository.preferencesFlow.collect { prefs ->
                latestPreferences = prefs
                app.attemptCounter.onProtectionEnabledChanged(prefs.protectionEnabled)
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
                if (allowancePolicyChanged && !nextProtectionPause) {
                    val prefs = latestPreferences
                    val target = lastForegroundPackage
                    if (prefs?.protectionEnabled == true && !target.isNullOrBlank()) {
                        val env = app.protectionMonitor.environmentFlow.value
                        recomputeActiveProfileUnion(app)
                        evaluateAppBlockerOnTransition(
                            app = app,
                            targetPackage = target,
                            protectionEnabled = prefs.protectionEnabled,
                            env = env,
                        )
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
            }
        }
        trackedAppsCollectorJob = scope.launch {
            app.appBlockRulesRepository.trackedAppsFlow.collect { rules ->
                latestWhitelistedPackages = rules
                    .filter { it.blockMode == AppBlockRulesRepository.BLOCK_MODE_WHITELIST }
                    .mapTo(mutableSetOf()) { it.packageName }
                recomputeActiveProfilesAndScheduleBoundary(app)
            }
        }
        scope.launch {
            browserPackages = InstalledAppsResolver.resolveBrowserPackages(this@FocusAccessibilityService)
            app.protectionMonitor.checkNow()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val targetPackage = event.packageName?.toString() ?: return
        if (targetPackage == packageName) return

        val isForegroundTransition =
            event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
                targetPackage != SYSTEM_UI_PACKAGE &&
                targetPackage != lastForegroundPackage

        if (isForegroundTransition) {
            lastForegroundPackage = targetPackage
            lastLoggedKey = null
            lastLoggedBlockedUrl = null
        }

        val app = applicationContext as? FocusHarborApplication ?: return
        val env = app.protectionMonitor.environmentFlow.value
        val prefs = latestPreferences ?: return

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

        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) {
            val browsers = browserPackages.ifEmpty {
                InstalledAppsResolver.resolveBrowserPackages(this).also { browserPackages = it }
            }
            if (targetPackage in browsers) {
                inspectBrowserUrlBar(
                    event = event,
                    targetPackage = targetPackage,
                    app = app,
                    env = env,
                    prefs = prefs,
                )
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
        )
        if (gate !is BlockingGateDecision.Enforce) {
            // Fail-safe no-op whenever permission is revoked, service is disconnected, or Protection is off.
            lastLoggedKey = null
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
                        }
                    }
                }
                // TODO(Task 2.10): Force-exit app, launch block card, and show 10s hard-lock countdown UI.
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
        }
    }

    private fun evaluateAppBlockerOnTransition(
        app: FocusHarborApplication,
        targetPackage: String,
        protectionEnabled: Boolean,
        env: ProtectionEnvironmentStatus,
    ) {
        val gate = AccessibilityBlockingGuard.evaluateBlockingGate(
            protectionEnabled = protectionEnabled,
            env = env,
            isPaused = isProtectionTemporarilyPaused,
            packageName = targetPackage,
            systemExemptPackages = app.appBlockRulesRepository.systemPackagesSnapshot(),
        )
        if (gate !is BlockingGateDecision.Enforce) {
            return
        }

        val activeProfileUnion = _activeProfilePackages.value
        val isTikTok = targetPackage in AccessibilitySurfaceDetector.TIKTOK_PACKAGES

        serviceScope?.launch {
            val rule = if (isTikTok) null else app.appBlockRulesRepository.getRule(targetPackage)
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
            val finalDecision = AppBlockPolicy.applyFocusProfileBlock(
                appBlockDecision = perAppDecision,
                focusProfileBlocksPackage = targetPackage in activeProfileUnion,
            )
            if (finalDecision !is AppBlockDecision.None || (rule != null && rule.blockMode != AppBlockRulesRepository.BLOCK_MODE_NONE)) {
                Log.d(
                    APP_BLOCK_TAG,
                    "pkg=$targetPackage mode=${rule?.blockMode} usedMin=$usedMinutes decision=$finalDecision",
                )
            }
            // TODO(Task 2.10): Launch warning banner / block card when decision is Warning or Blocked.
        }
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
        clearRuntimeScope()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        _isConnected.value = false
        clearRuntimeScope()
        super.onDestroy()
    }

    private fun clearRuntimeScope() {
        prefsCollectorJob?.cancel()
        prefsCollectorJob = null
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
        latestPreferences = null
        latestBlockedDomains = emptyList()
        latestSchedules = emptyList()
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
        private const val WEBSITE_BLOCK_TAG = "FocusWebsiteBlock"
        private const val SYSTEM_UI_PACKAGE = "com.android.systemui"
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
