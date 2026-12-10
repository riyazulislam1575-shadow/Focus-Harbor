package com.focusharbor.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.focusharbor.FocusHarborApplication
import com.focusharbor.R
import com.focusharbor.data.db.entity.AppPreferencesEntity
import com.focusharbor.data.repository.AllowanceFundingSource
import com.focusharbor.data.repository.AllowanceStartCommand
import com.focusharbor.data.repository.AllowanceStartResult
import com.focusharbor.data.repository.AppPreferencesRepository
import com.focusharbor.data.repository.PauseAllowanceRepository
import com.focusharbor.study.StudyPauseResult
import com.focusharbor.study.StudySessionUiState
import com.focusharbor.ui.study.StudyRouteScreen
import com.focusharbor.ui.allowance.AllowanceRequestDialog
import com.focusharbor.ui.allowance.AllowanceRequestUiModel
import com.focusharbor.ui.allowance.PauseAllowanceRouteScreen
import com.focusharbor.platform.AccessibilityBlockingGuard
import com.focusharbor.platform.AccessibilityGateState
import com.focusharbor.platform.DailyUsageBreakdown
import com.focusharbor.platform.HomeUsageSummary
import com.focusharbor.platform.ProtectionEnvironmentStatus
import com.focusharbor.security.PinLockoutPolicy
import com.focusharbor.ui.security.PinModal
import com.focusharbor.ui.security.RecoveryOrSetPinFlow
import com.focusharbor.ui.security.SetNewPinScreen
import com.focusharbor.platform.ProtectionMonitor
import com.focusharbor.platform.ProtectionStatusChecker
import com.focusharbor.platform.ProtectionToggleAction
import com.focusharbor.platform.TamperCause
import com.focusharbor.platform.UsageStatsReader
import com.focusharbor.service.accessibility.ReelsShortsConfigParser
import com.focusharbor.ui.components.AccessibilityRevokedBanner
import com.focusharbor.ui.focusprofile.FocusProfileRouteScreen
import com.focusharbor.ui.health.ProtectionHealthRouteScreen
import com.focusharbor.ui.home.HomeHeroStatRow
import com.focusharbor.ui.home.HomeProtectionSection
import com.focusharbor.ui.home.HomeQuickAccessGrid
import com.focusharbor.ui.home.UsageAccessRationaleDialog
import com.focusharbor.ui.navigation.FocusHarborBottomBar
import com.focusharbor.ui.navigation.FocusHarborRoutes
import com.focusharbor.ui.navigation.FocusHarborTab
import com.focusharbor.ui.reels.ReelsShortsRouteScreen
import com.focusharbor.ui.reels.ReelsShortsUiBuilder
import com.focusharbor.ui.reports.ReportsRouteScreen
import com.focusharbor.ui.settings.CommitmentSecurityRouteScreen
import com.focusharbor.ui.settings.SettingsRouteScreen
import com.focusharbor.ui.setup.SetupFlowRules
import com.focusharbor.ui.setup.SetupScreen
import com.focusharbor.ui.setup.SetupViewModel
import com.focusharbor.ui.theme.FocusHarborTheme
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class ActivePinVerifyPurpose {
    TURN_PROTECTION_OFF,
    ALLOWANCE_ACTION,
    STRICT_FOCUS_BYPASS,
    CHANGE_SELF_LOCK_PIN,
}

private enum class ActivePinSetupPurpose {
    PROTECTION_OFF_FIRST_SETUP,
    ALLOWANCE_ACTION_FIRST_PIN_SETUP,
    STRICT_BYPASS_FIRST_PIN_SETUP,
    SETTINGS_SET_NEW_PIN,
    SETTINGS_CHANGE_PIN,
}

/**
 * Root Compose shell (`06_Plan.md` Task 1.5–1.7):
 * - Always launches Home-first (`FocusHarborTab.HOME.route`), even on a fresh install (1 Dec 2026 human decision).
 * - Checks Private DNS / Display-over / Accessibility on every resume and collects live tamper events.
 * - Renders the 5-tab frosted bottom bar (hidden during immersive routes, full-screen overlays,
 *   first-time/Settings Set New PIN, and Recovery flows) and the compact prototype capsule `.toast` pill.
 */
@Composable
fun FocusHarborApp(
    preferences: AppPreferencesEntity,
    preferencesRepository: AppPreferencesRepository,
    protectionMonitor: ProtectionMonitor,
    isFullScreenOverlayActive: Boolean = false,
    onVerifyPinOverride: (suspend (String) -> Boolean)? = null,
    onBiometricSuccessOverride: (suspend () -> Unit)? = null,
    onSavePinOverride: (suspend (String) -> Result<Unit>)? = null,
    testPinModalBiometricAvailabilityOverride: Boolean? = null,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: FocusHarborTab.HOME.route
    val selectedTab = FocusHarborRoutes.tabForRoute(currentRoute)

    var activePinVerifyPurpose by rememberSaveable { mutableStateOf<ActivePinVerifyPurpose?>(null) }
    var activePinSetupPurpose by rememberSaveable { mutableStateOf<ActivePinSetupPurpose?>(null) }
    var showPinRecoveryOverlay by rememberSaveable { mutableStateOf(false) }
    var pinPurposeAfterSetup by rememberSaveable { mutableStateOf<ActivePinVerifyPurpose?>(null) }
    var pendingAllowanceRequest by remember { mutableStateOf<AllowanceRequestUiModel?>(null) }
    var pendingAllowanceCommand by remember { mutableStateOf<AllowanceStartCommand?>(null) }
    var pendingStudyBreakSegmentRowId by rememberSaveable { mutableStateOf<Long?>(null) }

    val isPinFullScreenActive = activePinSetupPurpose != null || showPinRecoveryOverlay
    val showBottomBar = FocusHarborRoutes.shouldShowBottomBar(
        route = currentRoute,
        isFullScreenOverlayActive = isFullScreenOverlayActive || isPinFullScreenActive,
    )

    val environment by protectionMonitor.environmentFlow.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val focusHarborApplication = remember(context) {
        context.applicationContext as? FocusHarborApplication
    }
    val allowanceRepository = focusHarborApplication?.pauseAllowanceRepository
    val allowanceSnapshotState = allowanceRepository?.snapshotFlow?.collectAsStateWithLifecycle(initialValue = null)
    val allowanceSnapshot = allowanceSnapshotState?.value
    val studySessionController = focusHarborApplication?.studySessionController
    val studyStateFlow = studySessionController?.state?.collectAsStateWithLifecycle()
    val studySessionState = studyStateFlow?.value ?: StudySessionUiState()

    var toastMessage by remember { mutableStateOf<String?>(null) }
    var toastToken by remember { mutableStateOf(0) }
    var showUsageRationaleDialog by remember { mutableStateOf(false) }
    var usageRefreshTick by remember { mutableStateOf(0) }
    val restrictedHintVisitedStepsFlow = remember { MutableStateFlow<Set<Int>>(emptySet()) }
    var heroUsageSummary by remember {
        mutableStateOf(
            UsageStatsReader.computeHeroUsageSummary(
                usageAccessGranted = environment.usageAccessGranted,
                todaySeconds = 0L,
                yesterdaySeconds = 0L,
                timeSavedTodaySeconds = 0L,
                hasAnyRecordedUsage = false,
            ),
        )
    }
    var dailyUsageBreakdown by remember {
        mutableStateOf(
            DailyUsageBreakdown(
                usageAccessGranted = environment.usageAccessGranted,
                todayTotalSeconds = 0L,
                yesterdayTotalSeconds = 0L,
                topApps = emptyList(),
            ),
        )
    }

    LaunchedEffect(environment.usageAccessGranted, usageRefreshTick) {
        val (hero, breakdown) = withContext(Dispatchers.IO) {
            UsageStatsReader.readTodayAndYesterdayUsage(context = context)
        }
        heroUsageSummary = hero
        dailyUsageBreakdown = breakdown
    }

    LaunchedEffect(currentRoute, pendingAllowanceRequest, allowanceRepository) {
        if (currentRoute == FocusHarborRoutes.ROUTE_PAUSE_ALLOWANCE || pendingAllowanceRequest != null) {
            runCatching { allowanceRepository?.reconcileNow() }
        }
    }

    fun showCapsuleToast(message: String) {
        toastMessage = message
        toastToken += 1
    }

    LaunchedEffect(toastToken) {
        if (toastMessage != null) {
            delay(2_800)
            toastMessage = null
        }
    }

    val tamperPrefix = stringResource(R.string.toast_tamper_prefix)
    val dnsReason = stringResource(R.string.tamper_reason_dns)
    val accReason = stringResource(R.string.tamper_reason_accessibility)
    val displayReason = stringResource(R.string.tamper_reason_display)

    LaunchedEffect(protectionMonitor) {
        protectionMonitor.tamperEvents.collect { cause ->
            val reason = when (cause) {
                TamperCause.DNS -> dnsReason
                TamperCause.ACCESSIBILITY -> accReason
                TamperCause.DISPLAY -> displayReason
            }
            showCapsuleToast(tamperPrefix + reason)
        }
    }

    DisposableEffect(lifecycleOwner, protectionMonitor) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                coroutineScope.launch {
                    protectionMonitor.checkNow()
                    usageRefreshTick += 1
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val guardToastText = stringResource(R.string.setup_enable_guard_error)
    val protectionOnToastText = stringResource(R.string.prot_card_title_on)
    val allowanceStartedText = stringResource(R.string.allowance_started_pause)
    val allowanceStartFailedText = stringResource(R.string.allowance_start_failed)
    val allowanceProtectionOffText = stringResource(R.string.allowance_quick_pause_protection_off)
    val recheckedToastText = stringResource(R.string.toast_rechecked_now)
    val repairToastText = stringResource(R.string.toast_repair_rechecked)
    val studyPauseBlockedText = stringResource(R.string.study_strict_pause_blocked)
    val studyFocusStoppedFreeText = stringResource(R.string.study_focus_stopped_free_toast)
    val studyBreakEarlyExitDoneText = stringResource(R.string.study_break_early_exit_done)
    val studyStrictBypassDoneText = stringResource(R.string.study_strict_bypass_done_toast)
    val studyStrictBypassUsedText = stringResource(R.string.study_strict_bypass_used)

    fun openSetupAt(step: Int, recordedTamper: TamperCause? = null) {
        coroutineScope.launch {
            if (recordedTamper != null) {
                preferencesRepository.updateProtectionState(
                    enabled = false,
                    tamperFlag = recordedTamper.flag,
                )
            }
            preferencesRepository.updateSetupState(
                step = step,
                completed = preferences.setupCompleted,
            )
            navController.navigate(FocusHarborRoutes.ROUTE_SETUP) {
                launchSingleTop = true
            }
        }
    }

    fun navigateToAllowance() {
        navController.navigate(FocusHarborRoutes.ROUTE_PAUSE_ALLOWANCE) {
            launchSingleTop = true
        }
    }

    fun handleProtectionCardToggle() {
        coroutineScope.launch {
            val latestEnv = protectionMonitor.checkNow()
            val latestPreferences = preferencesRepository.getSnapshot()
            val latestAllowanceSnapshot = if (latestPreferences.protectionEnabled) {
                allowanceRepository?.reconcileNow()
            } else {
                null
            }
            val protectionPauseActive = latestPreferences.protectionEnabled && (
                latestAllowanceSnapshot?.protectionPauseActive == true ||
                    allowanceSnapshot?.protectionPauseActive == true
                )
            when (
                val action = ProtectionMonitor.resolveToggleAction(
                    protectionEnabled = latestPreferences.protectionEnabled,
                    setupCompleted = latestPreferences.setupCompleted,
                    setupStep = latestPreferences.setupStep,
                    env = latestEnv,
                    protectionPauseActive = protectionPauseActive,
                )
            ) {
                is ProtectionToggleAction.OpenSetupAtStep -> openSetupAt(
                    step = action.step,
                    recordedTamper = action.recordedTamper,
                )
                ProtectionToggleAction.ResumeProtection -> {
                    val activeProtectionPause = latestAllowanceSnapshot?.activePauses?.firstOrNull {
                        it.sourceAction == PauseAllowanceRepository.SOURCE_PROTECTION_PAUSE
                    }
                    if (activeProtectionPause != null) {
                        allowanceRepository?.endPause(activeProtectionPause.id)
                    }
                    showCapsuleToast(protectionOnToastText)
                }
                ProtectionToggleAction.TurnProtectionOn -> {
                    preferencesRepository.updateProtectionState(enabled = true, tamperFlag = null)
                    showCapsuleToast(protectionOnToastText)
                }
                ProtectionToggleAction.RouteToPauseFlow -> navigateToAllowance()
            }
        }
    }

    fun showAllowanceStartResult(result: AllowanceStartResult) {
        when (result) {
            is AllowanceStartResult.Started -> showCapsuleToast(allowanceStartedText)
            AllowanceStartResult.ProtectionOff -> showCapsuleToast(allowanceProtectionOffText)
            AllowanceStartResult.ProtectionPaused,
            AllowanceStartResult.InsufficientAllowance,
            AllowanceStartResult.NoGrantAvailable,
            AllowanceStartResult.InvalidRequest,
            AllowanceStartResult.AlreadyActive -> showCapsuleToast(allowanceStartFailedText)
        }
    }

    fun requestAllowanceAction(
        request: AllowanceRequestUiModel,
        minutes: Int,
        fundingSource: AllowanceFundingSource,
    ) {
        pendingAllowanceCommand = AllowanceStartCommand(
            sourceAction = request.sourceAction,
            scopeDescription = request.scopeDescription,
            durationMinutes = minutes,
            fundingSource = fundingSource,
            targetPackageName = request.targetPackageName,
            targetId = request.targetId,
        )
        pendingStudyBreakSegmentRowId = request.expectedStudyBreakSegmentRowId
        pendingAllowanceRequest = null
        if (preferences.pinHash.isNullOrBlank()) {
            pinPurposeAfterSetup = ActivePinVerifyPurpose.ALLOWANCE_ACTION
            activePinSetupPurpose = ActivePinSetupPurpose.ALLOWANCE_ACTION_FIRST_PIN_SETUP
        } else {
            activePinVerifyPurpose = ActivePinVerifyPurpose.ALLOWANCE_ACTION
        }
    }

    fun requestCompleteOffPin() {
        if (preferences.pinHash.isNullOrBlank()) {
            pinPurposeAfterSetup = ActivePinVerifyPurpose.TURN_PROTECTION_OFF
            activePinSetupPurpose = ActivePinSetupPurpose.PROTECTION_OFF_FIRST_SETUP
        } else {
            activePinVerifyPurpose = ActivePinVerifyPurpose.TURN_PROTECTION_OFF
        }
    }

    fun requestStrictFocusBypassPin() {
        val controller = studySessionController ?: return
        if (!controller.canUseStrictBypassToday(preferences.strictBypassDay)) {
            showCapsuleToast(studyStrictBypassUsedText)
            return
        }
        if (preferences.pinHash.isNullOrBlank()) {
            pinPurposeAfterSetup = ActivePinVerifyPurpose.STRICT_FOCUS_BYPASS
            activePinSetupPurpose = ActivePinSetupPurpose.STRICT_BYPASS_FIRST_PIN_SETUP
        } else {
            activePinVerifyPurpose = ActivePinVerifyPurpose.STRICT_FOCUS_BYPASS
        }
    }

    val metrics = FocusHarborTheme.metrics
    val contentBottomPadding = metrics.bottomNavHeight + metrics.bottomNavBottomMargin + 16.dp

    Surface(
        modifier = modifier.fillMaxSize(),
        color = FocusHarborTheme.colors.background,
        contentColor = FocusHarborTheme.colors.primaryText,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val contentInsets = PaddingValues(
                start = metrics.screenHorizontalPadding,
                end = metrics.screenHorizontalPadding,
                bottom = contentBottomPadding,
            )

            NavHost(
                navController = navController,
                startDestination = FocusHarborTab.HOME.route,
                modifier = Modifier.fillMaxSize(),
                enterTransition = { fadeIn(androidx.compose.animation.core.tween(180)) },
                exitTransition = { fadeOut(androidx.compose.animation.core.tween(120)) },
                popEnterTransition = { fadeIn(androidx.compose.animation.core.tween(180)) },
                popExitTransition = { fadeOut(androidx.compose.animation.core.tween(120)) },
            ) {
                composable(FocusHarborRoutes.ROUTE_SETUP) {
                    val setupViewModel: SetupViewModel = viewModel(
                        factory = SetupViewModel.Factory(
                            preferencesRepository = preferencesRepository,
                            visitedSettingsStepsFlow = restrictedHintVisitedStepsFlow,
                        ),
                    )
                    SetupScreen(
                        viewModel = setupViewModel,
                        onVerificationGuardToast = {
                            showCapsuleToast(guardToastText)
                        },
                        onSetupFinished = {
                      
