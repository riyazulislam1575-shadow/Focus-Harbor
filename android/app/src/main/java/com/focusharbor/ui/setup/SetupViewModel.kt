package com.focusharbor.ui.setup

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.focusharbor.data.repository.AppPreferencesRepository
import com.focusharbor.platform.OemBatteryGuide
import com.focusharbor.platform.OemGuideSpec
import com.focusharbor.platform.ProtectionEnvironmentStatus
import com.focusharbor.platform.ProtectionStatusChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SetupUiState(
    val currentStep: Int = 1,
    val setupCompleted: Boolean = false,
    val batteryAck: Boolean = false,
    val environment: ProtectionEnvironmentStatus = ProtectionEnvironmentStatus(
        privateDnsActive = false,
        privateDnsHostname = null,
        hasActiveNetwork = true,
        displayOverOtherAppsGranted = false,
        accessibilityGranted = false,
        accessibilityRunning = false,
        ignoringBatteryOptimizations = false,
    ),
    val oemGuide: OemGuideSpec = OemBatteryGuide.detectOemProfile("", ""),
    val guardMessageStep: Int? = null,
    val visitedSettingsSteps: Set<Int> = emptySet(),
) {
    val canAdvanceCurrentStep: Boolean
        get() = SetupFlowRules.canAdvanceFromStep(
            step = currentStep,
            environment = environment,
            batteryAck = batteryAck,
        )

    val firstFailingStep: Int?
        get() = SetupFlowRules.firstFailingVerificationStep(environment)

    fun shouldShowRestrictedHintFor(step: Int): Boolean =
        SetupFlowRules.shouldShowRestrictedHint(
            step = step,
            hasVisitedSettingsForStep = step in visitedSettingsSteps,
            environment = environment,
        )
}

/**
 * Pure gating and verification-recovery rules for Task 1.6 (`02_AppFlow.md` §1).
 */
object SetupFlowRules {
    const val STEP_TUTORIAL = 1
    const val STEP_PRIVATE_DNS = 2
    const val STEP_OVERLAY = 3
    const val STEP_ACCESSIBILITY = 4
    const val STEP_OEM_BATTERY = 5
    const val STEP_VERIFICATION = 6
    const val STEP_ENABLE = 7

    fun canAdvanceFromStep(
        step: Int,
        environment: ProtectionEnvironmentStatus,
        batteryAck: Boolean,
    ): Boolean = when (step) {
        STEP_TUTORIAL -> true
        STEP_PRIVATE_DNS -> environment.isPrivateDnsValid
        STEP_OVERLAY -> environment.displayOverOtherAppsGranted
        STEP_ACCESSIBILITY -> environment.isAccessibilityOperational
        STEP_OEM_BATTERY -> batteryAck
        STEP_VERIFICATION -> environment.allVerificationChecksPass
        STEP_ENABLE -> environment.allVerificationChecksPass
        else -> false
    }

    /**
     * Per `02_AppFlow.md` §1: if Verification (or Enable) detects a missing requirement,
     * the user returns directly to the specific failing step (2, 3, or 4) — never back to step 1.
     */
    fun firstFailingVerificationStep(environment: ProtectionEnvironmentStatus): Int? = when {
        !environment.isPrivateDnsValid -> STEP_PRIVATE_DNS
        !environment.displayOverOtherAppsGranted -> STEP_OVERLAY
        !environment.isAccessibilityOperational -> STEP_ACCESSIBILITY
        else -> null
    }
    /**
     * D-116 (`02_AppFlow.md` §1): shows the sideloaded-install "Allow restricted settings" hint
     * only on Display-over and Accessibility steps, only after returning from that step's system
     * settings at least once during the session without the permission granted.
     */
    fun shouldShowRestrictedHint(
        step: Int,
        hasVisitedSettingsForStep: Boolean,
        environment: ProtectionEnvironmentStatus,
    ): Boolean {
        if (!hasVisitedSettingsForStep) return false
        return when (step) {
            STEP_OVERLAY -> !environment.displayOverOtherAppsGranted
            STEP_ACCESSIBILITY -> !environment.accessibilityGranted
            else -> false
        }
    }

    fun recordFailedSettingsReturn(
        currentVisitedSteps: Set<Int>,
        returnedStep: Int?,
        environment: ProtectionEnvironmentStatus,
    ): Set<Int> {
        if (returnedStep == null) return currentVisitedSteps
        val grantedOnReturn = when (returnedStep) {
            STEP_OVERLAY -> environment.displayOverOtherAppsGranted
            STEP_ACCESSIBILITY -> environment.accessibilityGranted
            else -> return currentVisitedSteps
        }
        return if (!grantedOnReturn) currentVisitedSteps + returnedStep else currentVisitedSteps
    }
}

class SetupViewModel(
    private val preferencesRepository: AppPreferencesRepository,
    initialOemGuide: OemGuideSpec = OemBatteryGuide.detectCurrentDevice(),
    private val visitedSettingsStepsFlow: MutableStateFlow<Set<Int>> = MutableStateFlow(emptySet()),
) : ViewModel() {

    private var pendingSettingsReturnStep: Int? = null

    private val environmentFlow = MutableStateFlow(
        ProtectionEnvironmentStatus(
            privateDnsActive = false,
            privateDnsHostname = null,
            hasActiveNetwork = true,
            displayOverOtherAppsGranted = false,
            accessibilityGranted = false,
            accessibilityRunning = false,
            ignoringBatteryOptimizations = false,
        ),
    )
    private val oemGuideFlow = MutableStateFlow(initialOemGuide)
    private val guardStepFlow = MutableStateFlow<Int?>(null)

    val uiState: StateFlow<SetupUiState> = combine(
        preferencesRepository.preferencesFlow,
        environmentFlow,
        oemGuideFlow,
        guardStepFlow,
        visitedSettingsStepsFlow,
    ) { prefs, env, oem, guardStep, visitedSteps ->
        SetupUiState(
            currentStep = prefs.setupStep.coerceIn(
                SetupFlowRules.STEP_TUTORIAL,
                SetupFlowRules.STEP_ENABLE,
            ),
            setupCompleted = prefs.setupCompleted,
            batteryAck = prefs.batteryOptimizationAcknowledged,
            environment = env,
            oemGuide = oem,
            guardMessageStep = guardStep,
            visitedSettingsSteps = visitedSteps,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SetupUiState(
            oemGuide = initialOemGuide,
            visitedSettingsSteps = visitedSettingsStepsFlow.value,
        ),
    )

    fun refreshEnvironment(context: Context) {
        oemGuideFlow.value = OemBatteryGuide.detectCurrentDevice()
        val env = ProtectionStatusChecker.inspect(context.applicationContext)
        environmentFlow.value = env
        onReturnedFromSettings(env)
    }

    fun onOpenStepSettings(step: Int) {
        if (step == SetupFlowRules.STEP_OVERLAY || step == SetupFlowRules.STEP_ACCESSIBILITY) {
            pendingSettingsReturnStep = step
        }
    }

    fun onReturnedFromSettings(env: ProtectionEnvironmentStatus) {
        val returnedStep = pendingSettingsReturnStep ?: return
        pendingSettingsReturnStep = null
        visitedSettingsStepsFlow.value = SetupFlowRules.recordFailedSettingsReturn(
            currentVisitedSteps = visitedSettingsStepsFlow.value,
            returnedStep = returnedStep,
            environment = env,
        )
    }

    fun goToNextStep(context: Context) {
        refreshEnvironment(context)
        val snapshot = uiState.value
        if (!snapshot.canAdvanceCurrentStep) {
            guardStepFlow.value = snapshot.currentStep
            return
        }
        val next = (snapshot.currentStep + 1).coerceAtMost(SetupFlowRules.STEP_ENABLE)
        guardStepFlow.value = null
        viewModelScope.launch {
            preferencesRepository.updateSetupState(
                step = next,
                completed = snapshot.setupCompleted,
                batteryAck = snapshot.batteryAck,
            )
        }
    }

    fun goBackStep() {
        val snapshot = uiState.value
        val previous = (snapshot.currentStep - 1).coerceAtLeast(SetupFlowRules.STEP_TUTORIAL)
        guardStepFlow.value = null
        viewModelScope.launch {
            preferencesRepository.updateSetupState(
                step = previous,
                completed = snapshot.setupCompleted,
                batteryAck = snapshot.batteryAck,
            )
        }
    }

    fun jumpToStep(step: Int) {
        val snapshot = uiState.value
        guardStepFlow.value = null
        viewModelScope.launch {
            preferencesRepository.updateSetupState(
                step = step.coerceIn(SetupFlowRules.STEP_TUTORIAL, SetupFlowRules.STEP_ENABLE),
                completed = snapshot.setupCompleted,
                batteryAck = snapshot.batteryAck,
            )
        }
    }

    fun toggleBatteryAcknowledged() {
        val snapshot = uiState.value
        guardStepFlow.value = null
        viewModelScope.launch {
            preferencesRepository.updateSetupState(
                step = snapshot.currentStep,
                completed = snapshot.setupCompleted,
                batteryAck = !snapshot.batteryAck,
            )
        }
    }

    fun enableMainProtection(
        context: Context,
        onValidationFailedToast: () -> Unit,
        onEnabled: () -> Unit,
    ) {
        refreshEnvironment(context)
        val snapshot = uiState.value
        val failingStep = snapshot.firstFailingStep
        if (failingStep != null) {
            guardStepFlow.value = failingStep
            onValidationFailedToast()
            return
        }
        guardStepFlow.value = null
        viewModelScope.launch {
            preferencesRepository.updateSetupState(
                step = SetupFlowRules.STEP_ENABLE,
                completed = true,
                batteryAck = snapshot.batteryAck,
            )
            preferencesRepository.updateProtectionState(
                enabled = true,
                tamperFlag = null,
            )
            onEnabled()
        }
    }

    class Factory(
        private val preferencesRepository: AppPreferencesRepository,
        private val visitedSettingsStepsFlow: MutableStateFlow<Set<Int>> = MutableStateFlow(emptySet()),
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SetupViewModel(
                preferencesRepository = preferencesRepository,
                visitedSettingsStepsFlow = visitedSettingsStepsFlow,
            ) as T
        }
    }
}
