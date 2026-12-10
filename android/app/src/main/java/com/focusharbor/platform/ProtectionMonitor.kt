package com.focusharbor.platform

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import com.focusharbor.data.repository.AppPreferencesRepository
import com.focusharbor.service.accessibility.FocusAccessibilityService
import com.focusharbor.ui.setup.SetupFlowRules
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class TamperCause(val flag: String) {
    DNS("dns"),
    ACCESSIBILITY("accessibility"),
    DISPLAY("display");

    companion object {
        fun fromFlag(flag: String?): TamperCause? =
            entries.firstOrNull { it.flag == flag }
    }
}

sealed interface ProtectionToggleAction {
    data object RouteToPauseFlow : ProtectionToggleAction
    data object ResumeProtection : ProtectionToggleAction
    data class OpenSetupAtStep(val step: Int, val recordedTamper: TamperCause? = null) : ProtectionToggleAction
    data object TurnProtectionOn : ProtectionToggleAction
}

/**
 * Monitors Private DNS (`family.adguard-dns.com`), Display-over-apps, and Accessibility service state
 * (`02_AppFlow.md` §1 "Tamper state", `04_TRD.md` §5 item 2, `prototype/parts/core.js` L310–323).
 *
 * When any required requirement fails while `protectionEnabled == true`, immediately flips
 * `protectionEnabled = false` and persists `dnsTamperFlag` (`dns` | `accessibility` | `display`).
 * Never auto-resumes protection silently after a restart or OS change.
 */
class ProtectionMonitor(
    context: Context? = null,
    private val preferencesRepository: AppPreferencesRepository,
    private val scope: CoroutineScope,
    private val accessibilityGraceMs: Long = 20_000L,
    private val elapsedRealtime: () -> Long = { android.os.SystemClock.elapsedRealtime() },
    private val statusInspector: () -> ProtectionEnvironmentStatus = {
        val safeContext = requireNotNull(context?.applicationContext ?: context) {
            "Context is required when default statusInspector is used"
        }
        ProtectionStatusChecker.inspect(safeContext)
    },
) {
    private val appContext: Context? = context?.applicationContext ?: context
    private val checkMutex = Mutex()
    private val started = AtomicBoolean(false)
    private var startedAtMs: Long = 0L
    private val serviceEverConnected = AtomicBoolean(false)
    private val graceScheduled = AtomicBoolean(false)

    private var lastNetworkChangeAtMs: Long = 0L
    private val networkSettleMs = 2_000L
    private var networkSettleJob: Job? = null

    private val _environmentFlow = MutableStateFlow(statusInspector())
    val environmentFlow: StateFlow<ProtectionEnvironmentStatus> = _environmentFlow.asStateFlow()

    private val _tamperEvents = MutableSharedFlow<TamperCause>(extraBufferCapacity = 4)
    val tamperEvents: SharedFlow<TamperCause> = _tamperEvents.asSharedFlow()

    private fun onNetworkChanged() {
        lastNetworkChangeAtMs = elapsedRealtime()
        networkSettleJob?.cancel()
        networkSettleJob = scope.launch {
            delay(networkSettleMs)
            checkNow()
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            onNetworkChanged()
        }

        override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
            onNetworkChanged()
        }

        override fun onLost(network: Network) {
            onNetworkChanged()
        }
    }

    fun start() {
        if (!started.compareAndSet(false, true)) return
        if (startedAtMs == 0L) {
            startedAtMs = elapsedRealtime()
        }

        val connectivityManager =
            appContext?.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        runCatching {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
        }

        scope.launch {
            FocusAccessibilityService.isConnected
                .drop(1)
                .collect { connected ->
                    if (connected) {
                        serviceEverConnected.set(true)
                    }
                    checkNow()
                }
        }

        scope.launch {
            checkNow()
        }
    }

    suspend fun checkNow(): ProtectionEnvironmentStatus = checkMutex.withLock {
        val env = withContext(Dispatchers.IO) { statusInspector() }
        _environmentFlow.value = env

        val prefs = preferencesRepository.getSnapshot()
        if (prefs.protectionEnabled) {
            val settling = lastNetworkChangeAtMs != 0L &&
                (elapsedRealtime() - lastNetworkChangeAtMs) < networkSettleMs
            val ignoreDns = !env.hasActiveNetwork || settling
            val cause = detectTamperCause(env, ignoreDns = ignoreDns)
            if (cause != null) {
                if (cause == TamperCause.ACCESSIBILITY && env.accessibilityGranted && !serviceEverConnected.get()) {
                    val elapsed = elapsedRealtime() - startedAtMs
                    if (elapsed < accessibilityGraceMs) {
                        if (graceScheduled.compareAndSet(false, true)) {
                            val remaining = accessibilityGraceMs - elapsed
                            scope.launch {
                                delay(remaining)
                                graceScheduled.set(false)
                                checkNow()
                            }
                        }
                        return@withLock env
                    }
                }
                preferencesRepository.updateProtectionState(
                    enabled = false,
                    tamperFlag = cause.flag,
                )
                _tamperEvents.tryEmit(cause)
            }
        }
        env
    }

    companion object {
        /**
         * Matches `core.js` L312 priority:
         * `dns` -> `accessibility` -> `display`.
         */
        fun detectTamperCause(env: ProtectionEnvironmentStatus, ignoreDns: Boolean = false): TamperCause? = when {
            !ignoreDns && !env.dnsSettingIntact -> TamperCause.DNS
            !env.isAccessibilityOperational -> TamperCause.ACCESSIBILITY
            !env.displayOverOtherAppsGranted -> TamperCause.DISPLAY
            else -> null
        }

        /**
         * Resolves the Home Protection Card toggle action.
         * - ON without an active All Protection pause -> open the gated Pause & Emergency Allowance flow.
         * - ON while an All Protection pause is active -> end that pause and resume Protection.
         * - Setup incomplete -> open setup at stored `setupStep`.
         * - Missing requirement -> record tamper cause & jump to failing setup step (2, 3, or 4).
         * - Otherwise -> turn Protection ON (`tamper = null`)
         */
        fun resolveToggleAction(
            protectionEnabled: Boolean,
            setupCompleted: Boolean,
            setupStep: Int,
            env: ProtectionEnvironmentStatus,
            protectionPauseActive: Boolean = false,
        ): ProtectionToggleAction {
            if (protectionEnabled) {
                return if (protectionPauseActive) {
                    ProtectionToggleAction.ResumeProtection
                } else {
                    ProtectionToggleAction.RouteToPauseFlow
                }
            }
            if (!setupCompleted) {
                return ProtectionToggleAction.OpenSetupAtStep(
                    step = setupStep.coerceIn(
                        SetupFlowRules.STEP_TUTORIAL,
                        SetupFlowRules.STEP_ENABLE,
                    ),
                )
            }
            val ignoreDns = !env.hasActiveNetwork
            val cause = detectTamperCause(env, ignoreDns = ignoreDns)
            if (cause != null) {
                val failingStep = SetupFlowRules.firstFailingVerificationStep(env)
                    ?: SetupFlowRules.STEP_PRIVATE_DNS
                return ProtectionToggleAction.OpenSetupAtStep(
                    step = failingStep,
                    recordedTamper = cause,
                )
            }
            return ProtectionToggleAction.TurnProtectionOn
        }
    }
}
