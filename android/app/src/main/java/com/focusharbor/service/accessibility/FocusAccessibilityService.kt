package com.focusharbor.service.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.focusharbor.FocusHarborApplication
import com.focusharbor.data.db.entity.AppPreferencesEntity
import com.focusharbor.platform.AccessibilityBlockingGuard
import com.focusharbor.platform.BlockingGateDecision
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Accessibility service backbone with Task 1.8 fail-safe enforcement and Task 2.1 surface detection:
 * - Tracks live bind/connection state (`isConnected`) for `ProtectionStatusChecker` and `ProtectionMonitor`.
 * - Before evaluating any blocker trigger, consults [AccessibilityBlockingGuard];
 *   if Accessibility permission is revoked or the service was stopped, blocking strictly no-ops.
 * - Filters to candidate platforms before reading the node tree and throttles content-change bursts
 *   to keep navigation responsive (`07_BugFixes.md` §16a).
 */
class FocusAccessibilityService : AccessibilityService() {

    private var serviceScope: CoroutineScope? = null
    private var prefsCollectorJob: Job? = null

    @Volatile
    private var latestPreferences: AppPreferencesEntity? = null

    @Volatile
    private var lastContentInspectAtMs: Long = 0L

    @Volatile
    private var lastLoggedKey: String? = null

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
        scope.launch {
            app.protectionMonitor.checkNow()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val targetPackage = event.packageName?.toString() ?: return
        if (targetPackage == packageName) return

        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            targetPackage != SYSTEM_UI_PACKAGE &&
            targetPackage != lastForegroundPackage
        ) {
            lastForegroundPackage = targetPackage
            lastLoggedKey = null
        }

        if (!AccessibilitySurfaceDetector.isCandidatePackage(targetPackage)) {
            return
        }

        val app = applicationContext as? FocusHarborApplication ?: return
        val env = app.protectionMonitor.environmentFlow.value
        val prefs = latestPreferences ?: return

        val gate = AccessibilityBlockingGuard.evaluateBlockingGate(
            protectionEnabled = prefs.protectionEnabled,
            env = env,
            isPaused = false,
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
                                bypassActive = false,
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
        serviceScope?.cancel()
        serviceScope = null
        latestPreferences = null
        lastLoggedKey = null
        lastForegroundPackage = null
    }

    companion object {
        private const val TAG = "FocusSurfaceDetect"
        private const val SYSTEM_UI_PACKAGE = "com.android.systemui"
        private const val CONTENT_EVENT_THROTTLE_MS = 250L

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        fun setConnectedForTest(connected: Boolean) {
            _isConnected.value = connected
        }
    }
}
