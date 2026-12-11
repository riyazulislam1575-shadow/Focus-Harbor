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
    externalAllowanceRequest: AllowanceRequestUiModel? = null,
    onConsumeExternalAllowanceRequest: () -> Unit = {},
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

    LaunchedEffect(externalAllowanceRequest) {
        if (externalAllowanceRequest != null) {
            pendingAllowanceRequest = externalAllowanceRequest
            onConsumeExternalAllowanceRequest()
        }
    }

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
                            navController.navigate(FocusHarborTab.HOME.route) {
                                popUpTo(FocusHarborRoutes.ROUTE_SETUP) {
                                    inclusive = true
                                }
                                launchSingleTop = true
                            }
                            showCapsuleToast(protectionOnToastText)
                        },
                        onBackFromTutorial = { navController.popBackStack() },
                        bottomContentPadding = if (showBottomBar) contentBottomPadding else 28.dp,
                    )
                }
                composable(FocusHarborRoutes.ROUTE_HEALTH) {
                    ProtectionHealthRouteScreen(
                        protectionEnabled = preferences.protectionEnabled,
                        environment = environment,
                        contentBottomPadding = contentInsets,
                        onBack = { navController.popBackStack() },
                        onRecheck = {
                            coroutineScope.launch {
                                protectionMonitor.checkNow()
                                showCapsuleToast(recheckedToastText)
                            }
                        },
                        onRepairAccessibility = {
                            coroutineScope.launch {
                                showCapsuleToast(repairToastText)
                                delay(700)
                                protectionMonitor.checkNow()
                            }
                        },
                        onOpenSetupStep = { step -> openSetupAt(step) },
                    )
                }
                composable(FocusHarborRoutes.ROUTE_REPORTS) {
                    ReportsRouteScreen(
                        summary = heroUsageSummary,
                        breakdown = dailyUsageBreakdown,
                        contentPadding = contentInsets,
                        onBack = { navController.popBackStack() },
                        onRequestUsageAccess = { showUsageRationaleDialog = true },
                    )
                }
                composable(FocusHarborRoutes.ROUTE_REELS) {
                    val reelsBypassScope = stringResource(R.string.reels_title)
                    ReelsShortsRouteScreen(
                        reelsShortsTogglesJson = preferences.reelsShortsToggles,
                        environment = environment,
                        protectionEnabled = preferences.protectionEnabled,
                        protectionTemporarilyPaused = allowanceSnapshot?.protectionPauseActive == true,
                        temporaryBypassActive = allowanceSnapshot?.reelsShortsBypassActive == true,
                        contentPadding = contentInsets,
                        onBack = { navController.popBackStack() },
                        onOpenProtectionSetupAccessibility = {
                            openSetupAt(SetupFlowRules.STEP_ACCESSIBILITY)
                        },
                        onRequestTemporaryBypass = {
                            pendingAllowanceRequest = AllowanceRequestUiModel.reelsShorts(reelsBypassScope)
                        },
                        onToggleOptionalSurface = { rowKey, newEnabled ->
                            coroutineScope.launch {
                                val latestToggles = ReelsShortsConfigParser.parseToggles(
                                    preferencesRepository.getSnapshot().reelsShortsToggles,
                                )
                                val updated = ReelsShortsUiBuilder.withOptionalToggle(
                                    toggles = latestToggles,
                                    rowKey = rowKey,
                                    enabled = newEnabled,
                                )
                                preferencesRepository.updateReelsShortsToggles(updated)
                            }
                        },
                    )
                }
                composable(FocusHarborRoutes.ROUTE_APP_BLOCKER) {
                    com.focusharbor.ui.appblocker.AppBlockerRouteScreen(
                        environment = environment,
                        protectionEnabled = preferences.protectionEnabled,
                        redirectUrl = preferences.websiteBlockerRedirectUrl,
                        contentPadding = contentInsets,
                        onBack = { navController.popBackStack() },
                        onOpenSetupAccessibility = {
                            openSetupAt(SetupFlowRules.STEP_ACCESSIBILITY)
                        },
                        onSaveRedirectUrl = { url ->
                            coroutineScope.launch {
                                preferencesRepository.updateWebsiteBlockerRedirectUrl(url)
                            }
                        },
                        onShowToast = ::showCapsuleToast,
                        onRequestTemporaryUnlock = { packageName, displayName ->
                            pendingAllowanceRequest = AllowanceRequestUiModel(
                                sourceAction = PauseAllowanceRepository.SOURCE_APP_BLOCKER,
                                scopeDescription = displayName,
                                targetPackageName = packageName,
                            )
                        },
                    )
                }
                composable(FocusHarborRoutes.ROUTE_PAUSE_ALLOWANCE) {
                    PauseAllowanceRouteScreen(
                        snapshot = allowanceSnapshot,
                        protectionEnabled = preferences.protectionEnabled,
                        contentPadding = contentInsets,
                        onBack = { navController.popBackStack() },
                        onStartQuickPause = { minutes ->
                            coroutineScope.launch {
                                val result = allowanceRepository?.startQuickPause(minutes)
                                    ?: AllowanceStartResult.InvalidRequest
                                showAllowanceStartResult(result)
                            }
                        },
                        onEndPause = { id ->
                            coroutineScope.launch { allowanceRepository?.endPause(id) }
                        },
                        onSetDailyAllowance = { minutes ->
                            coroutineScope.launch {
                                preferencesRepository.setDailyPauseAllowanceMinutes(minutes)
                                allowanceRepository?.requestReconcile()
                            }
                        },
                        onSetResetTime = { time ->
                            coroutineScope.launch {
                                preferencesRepository.setEmergencyAllowanceResetTime(time)
                                allowanceRepository?.requestReconcile()
                            }
                        },
                        onClearHistory = {
                            coroutineScope.launch { allowanceRepository?.clearHistory() }
                        },
                        onCompleteOff = ::requestCompleteOffPin,
                    )
                }
                composable(FocusHarborRoutes.ROUTE_FOCUS_PROFILE) {
                    FocusProfileRouteScreen(
                        contentPadding = contentInsets,
                        protectionEnabled = preferences.protectionEnabled,
                        protectionTemporarilyPaused = allowanceSnapshot?.protectionPauseActive == true,
                        accessibilityOperational = AccessibilityBlockingGuard.classifyAccessibilityState(environment) ==
                            AccessibilityGateState.OPERATIONAL,
                        activeTemporaryBypassProfileIds = allowanceSnapshot?.activeFocusProfileBypassIds.orEmpty(),
                        onBack = { navController.popBackStack() },
                        onShowToast = ::showCapsuleToast,
                        onRequestTemporaryBypass = { profileId, profileName ->
                            pendingAllowanceRequest = AllowanceRequestUiModel.focusProfile(profileId, profileName)
                        },
                    )
                }
                composable(FocusHarborTab.HOME.route) {
                    HomeTabDestinationHost(
                        preferences = preferences,
                        protectionPaused = allowanceSnapshot?.protectionPauseActive == true,
                        environment = environment,
                        usageSummary = heroUsageSummary,
                        onRequestUsageAccess = { showUsageRationaleDialog = true },
                        onOpenReports = {
                            navController.navigate(FocusHarborRoutes.ROUTE_REPORTS) {
                                launchSingleTop = true
                            }
                        },
                        onOpenReelsShorts = {
                            navController.navigate(FocusHarborRoutes.ROUTE_REELS) {
                                launchSingleTop = true
                            }
                        },
                        onOpenAppBlocker = {
                            navController.navigate(FocusHarborRoutes.ROUTE_APP_BLOCKER) {
                                launchSingleTop = true
                            }
                        },
                        onOpenFocusProfile = {
                            navController.navigate(FocusHarborRoutes.ROUTE_FOCUS_PROFILE) {
                                launchSingleTop = true
                            }
                        },
                        onQuickAccessUnavailable = ::showCapsuleToast,
                        onToggleProtection = ::handleProtectionCardToggle,
                        onClickDnsStatus = {
                            openSetupAt(SetupFlowRules.STEP_PRIVATE_DNS)
                        },
                        onClickPermissionsStatus = {
                            if (!environment.displayOverOtherAppsGranted || !environment.isAccessibilityOperational) {
                                val target = if (!environment.displayOverOtherAppsGranted) {
                                    SetupFlowRules.STEP_OVERLAY
                                } else {
                                    SetupFlowRules.STEP_ACCESSIBILITY
                                }
                                openSetupAt(target)
                            } else {
                                openSetupAt(SetupFlowRules.STEP_VERIFICATION)
                            }
                        },
                        onFixTamper = {
                            navController.navigate(FocusHarborRoutes.ROUTE_HEALTH) {
                                launchSingleTop = true
                            }
                        },
                        contentPadding = contentInsets,
                    )
                }
                composable(FocusHarborTab.FOCUS.route) {
                    FocusTabDestinationHost(
                        environment = environment,
                        onFixAccessibility = { gate ->
                            when (gate) {
                                AccessibilityGateState.PERMISSION_REVOKED ->
                                    openSetupAt(SetupFlowRules.STEP_ACCESSIBILITY)
                                AccessibilityGateState.SERVICE_STOPPED ->
                                    navController.navigate(FocusHarborRoutes.ROUTE_HEALTH) {
                                        launchSingleTop = true
                                    }
                                AccessibilityGateState.OPERATIONAL -> Unit
                            }
                        },
                        contentPadding = contentInsets,
                    )
                }
                composable(FocusHarborTab.STUDY.route) {
                    StudyRouteScreen(
                        preferences = preferences,
                        sessionState = studySessionState,
                        protectionEnabled = preferences.protectionEnabled,
                        canUseStrictBypassToday = studySessionController?.canUseStrictBypassToday(
                            preferences.strictBypassDay,
                        ) ?: (preferences.strictBypassDay != LocalDate.now().toString()),
                        contentPadding = contentInsets,
                        onToggleStrictDefault = { enabled ->
                            coroutineScope.launch {
                                preferencesRepository.setStrictFocusDefault(enabled)
                            }
                        },
                        onStartFocusSession = {
                            coroutineScope.launch {
                                studySessionController?.startFocusSession(preferencesRepository.getSnapshot())
                            }
                        },
                        onPauseOrBlockedClick = {
                            coroutineScope.launch {
                                if (studySessionController?.pause() == StudyPauseResult.BLOCKED_BY_STRICT_FOCUS) {
                                    showCapsuleToast(studyPauseBlockedText)
                                }
                            }
                        },
                        onResume = {
                            coroutineScope.launch {
                                studySessionController?.resume()
                            }
                        },
                        onCompleteFocusToBreak = {
                            coroutineScope.launch {
                                studySessionController?.completeUnrestrictedFocusToBreak()
                            }
                        },
                        onStopUnrestrictedFocusEarly = {
                            coroutineScope.launch {
                                if (studySessionController?.stopUnrestrictedFocusEarly() == true) {
                                    showCapsuleToast(studyFocusStoppedFreeText)
                                }
                            }
                        },
                        onRequestStrictBypass = ::requestStrictFocusBypassPin,
                        onRequestBreakEarlyExit = { remainingMinutes, scopeDescription ->
                            val request = AllowanceRequestUiModel.studyBreakEarlyExit(
                                remainingMinutes = remainingMinutes,
                                expectedSegmentRowId = studySessionState.activeRowId,
                                scopeDescription = scopeDescription,
                            )
                            if (request == null) {
                                showCapsuleToast(allowanceStartFailedText)
                            } else {
                                pendingAllowanceRequest = request
                            }
                        },
                    )
                }
                composable(FocusHarborTab.WAVE.route) {
                    StandardTabDestinationHost(
                        title = stringResource(R.string.screen_wave),
                        contentPadding = contentInsets,
                    )
                }
                composable(FocusHarborTab.SETTINGS.route) {
                    val comingSoonFmt = stringResource(R.string.settings_coming_soon)
                    SettingsRouteScreen(
                        preferences = preferences,
                        environment = environment,
                        contentPadding = contentInsets,
                        onOpenProtectionOverview = {
                            navController.navigate(FocusHarborRoutes.ROUTE_HEALTH) {
                                launchSingleTop = true
                            }
                        },
                        onOpenPauseAllowance = ::navigateToAllowance,
                        onOpenCommitmentSecurity = {
                            navController.navigate(FocusHarborRoutes.ROUTE_COMMITMENT_SECURITY) {
                                launchSingleTop = true
                            }
                        },
                        onToggleSplashAnimation = { enabled ->
                            coroutineScope.launch {
                                preferencesRepository.setSplashAnimationEnabled(enabled)
                            }
                        },
                        onShowComingSoon = { featureName ->
                            showCapsuleToast(comingSoonFmt.format(featureName))
                        },
                    )
                }
                composable(FocusHarborRoutes.ROUTE_COMMITMENT_SECURITY) {
                    val noPinToast = stringResource(R.string.cs_forgot_pin_need_pin_toast)
                    val lockedCountdownFmt = stringResource(R.string.pin_modal_locked_countdown)
                    CommitmentSecurityRouteScreen(
                        preferences = preferences,
                        contentPadding = contentInsets,
                        onBack = { navController.popBackStack() },
                        onSetOrChangePin = {
                            if (!preferences.pinHash.isNullOrBlank()) {
                                activePinVerifyPurpose = ActivePinVerifyPurpose.CHANGE_SELF_LOCK_PIN
                            } else {
                                pinPurposeAfterSetup = null
                                activePinSetupPurpose = ActivePinSetupPurpose.SETTINGS_SET_NEW_PIN
                            }
                        },
                        onToggleBiometricUnlock = { enabled ->
                            coroutineScope.launch {
                                preferencesRepository.setFingerprintUnlockEnabled(enabled)
                            }
                        },
                        onSelectUnlockFirstMethod = { method ->
                            coroutineScope.launch {
                                preferencesRepository.setPinUnlockFirstMethod(method)
                            }
                        },
                        onForgotPin = {
                            val now = System.currentTimeMillis()
                            if (preferences.pinHash.isNullOrBlank()) {
                                showCapsuleToast(noPinToast)
                            } else if (PinLockoutPolicy.isLockedOut(preferences.pinLockoutUntil, now)) {
                                val sec = PinLockoutPolicy.remainingLockoutSeconds(preferences.pinLockoutUntil, now)
                                showCapsuleToast(lockedCountdownFmt.format(sec))
                            } else {
                                pinPurposeAfterSetup = null
                                showPinRecoveryOverlay = true
                            }
                        },
                    )
                }
            }

            pendingAllowanceRequest?.let { request ->
                AllowanceRequestDialog(
                    request = request,
                    snapshot = allowanceSnapshot,
                    onDismiss = { pendingAllowanceRequest = null },
                    onContinue = { minutes, funding ->
                        requestAllowanceAction(request, minutes, funding)
                    },
                )
            }

            if (activePinVerifyPurpose != null) {
                val app = focusHarborApplication
                val purpose = activePinVerifyPurpose!!
                val requestedScope = pendingAllowanceCommand?.scopeDescription.orEmpty()
                val requestSourceAction = pendingAllowanceCommand?.sourceAction
                val modalTitle = when {
                    purpose == ActivePinVerifyPurpose.TURN_PROTECTION_OFF ->
                        stringResource(R.string.allowance_complete_off_title)
                    purpose == ActivePinVerifyPurpose.CHANGE_SELF_LOCK_PIN ->
                        stringResource(R.string.cs_self_lock_pin_title)
                    purpose == ActivePinVerifyPurpose.STRICT_FOCUS_BYPASS ->
                        stringResource(R.string.study_strict_bypass_pin_title)
                    requestSourceAction == PauseAllowanceRepository.SOURCE_FOCUS_SESSION_EARLY_EXIT ->
                        stringResource(R.string.allowance_break_exit_pin_title)
                    requestSourceAction == PauseAllowanceRepository.SOURCE_FOCUS_PROFILE ||
                        requestSourceAction == PauseAllowanceRepository.SOURCE_REELS_SHORTS ->
                        stringResource(R.string.allowance_bypass_pin_title)
                    else -> stringResource(R.string.allowance_pin_title)
                }
                val modalSubtitle = when {
                    purpose == ActivePinVerifyPurpose.TURN_PROTECTION_OFF ->
                        stringResource(R.string.allowance_complete_off_pin_subtitle)
                    purpose == ActivePinVerifyPurpose.CHANGE_SELF_LOCK_PIN ->
                        stringResource(R.string.cs_pin_change_prompt)
                    purpose == ActivePinVerifyPurpose.STRICT_FOCUS_BYPASS ->
                        stringResource(R.string.study_strict_bypass_pin_subtitle)
                    requestSourceAction == PauseAllowanceRepository.SOURCE_FOCUS_SESSION_EARLY_EXIT ->
                        stringResource(R.string.allowance_break_exit_pin_subtitle)
                    requestSourceAction == PauseAllowanceRepository.SOURCE_FOCUS_PROFILE ||
                        requestSourceAction == PauseAllowanceRepository.SOURCE_REELS_SHORTS ->
                        stringResource(R.string.allowance_bypass_pin_subtitle, requestedScope)
                    else -> stringResource(R.string.allowance_pin_subtitle, requestedScope)
                }
                PinModal(
                    title = modalTitle,
                    subtitle = modalSubtitle,
                    retryCount = preferences.pinRetryCount,
                    lockoutUntilMs = preferences.pinLockoutUntil,
                    fingerprintEnabled = preferences.fingerprintUnlockEnabled,
                    unlockFirstMethod = preferences.pinUnlockFirstMethod,
                    testBiometricAvailabilityOverride = testPinModalBiometricAvailabilityOverride,
                    onDismiss = {
                        activePinVerifyPurpose = null
                        if (purpose == ActivePinVerifyPurpose.ALLOWANCE_ACTION) {
                            pendingAllowanceCommand = null
                            pendingStudyBreakSegmentRowId = null
                        }
                    },
                    onPinSuccess = {
                        activePinVerifyPurpose = null
                        when (purpose) {
                            ActivePinVerifyPurpose.TURN_PROTECTION_OFF -> {
                                coroutineScope.launch {
                                    allowanceRepository?.endAllActivePauses()
                                    preferencesRepository.updateProtectionState(
                                        enabled = false,
                                        tamperFlag = null,
                                    )
                                }
                            }
                            ActivePinVerifyPurpose.ALLOWANCE_ACTION -> {
                                val command = pendingAllowanceCommand
                                val expectedBreakRowId = pendingStudyBreakSegmentRowId
                                pendingAllowanceCommand = null
                                pendingStudyBreakSegmentRowId = null
                                if (command == null) {
                                    showCapsuleToast(allowanceStartFailedText)
                                } else {
                                    coroutineScope.launch {
                                        val isBreakEarlyExit = command.sourceAction ==
                                            PauseAllowanceRepository.SOURCE_FOCUS_SESSION_EARLY_EXIT
                                        val result = if (isBreakEarlyExit) {
                                            val expectedRowId = expectedBreakRowId
                                            if (expectedRowId == null) {
                                                AllowanceStartResult.InvalidRequest
                                            } else {
                                                studySessionController?.startBreakEarlyExitWithAllowance(
                                                    expectedSegmentRowId = expectedRowId,
                                                    startAllowance = { remainingMinutes ->
                                                        allowanceRepository?.startRequest(
                                                            command.copy(durationMinutes = remainingMinutes),
                                                        ) ?: AllowanceStartResult.InvalidRequest
                                                    },
                                                ) ?: AllowanceStartResult.InvalidRequest
                                            }
                                        } else {
                                            allowanceRepository?.startRequest(command)
                                                ?: AllowanceStartResult.InvalidRequest
                                        }

                                        if (isBreakEarlyExit && result is AllowanceStartResult.Started) {
                                            showCapsuleToast(studyBreakEarlyExitDoneText)
                                        } else {
                                            showAllowanceStartResult(result)
                                        }
                                    }
                                }
                            }
                            ActivePinVerifyPurpose.STRICT_FOCUS_BYPASS -> {
                                coroutineScope.launch {
                                    val bypassed = studySessionController?.completeStrictFocusBypass(
                                        strictBypassDay = preferences.strictBypassDay,
                                        persistStrictBypassDay = { day ->
                                            preferencesRepository.recordStrictBypassDay(day)
                                        },
                                    ) == true
                                    if (bypassed) {
                                        showCapsuleToast(studyStrictBypassDoneText)
                                    } else {
                                        showCapsuleToast(studyStrictBypassUsedText)
                                    }
                                }
                            }
                            ActivePinVerifyPurpose.CHANGE_SELF_LOCK_PIN -> {
                                pinPurposeAfterSetup = null
                                activePinSetupPurpose = ActivePinSetupPurpose.SETTINGS_CHANGE_PIN
                            }
                        }
                    },
                    onVerifyPin = { pin ->
                        onVerifyPinOverride?.invoke(pin)
                            ?: requireNotNull(app).pinVerifier.verifyOrThrow(pin)
                    },
                    onBiometricSuccess = {
                        onBiometricSuccessOverride?.invoke()
                            ?: requireNotNull(app).pinVerifier.recordBiometricSuccessOrThrow()
                    },
                    onRecoveryRequested = {
                        activePinVerifyPurpose = null
                        pinPurposeAfterSetup = purpose.takeUnless {
                            it == ActivePinVerifyPurpose.CHANGE_SELF_LOCK_PIN
                        }
                        showPinRecoveryOverlay = true
                    },
                )
            }

            if (activePinSetupPurpose != null) {
                val app = focusHarborApplication
                val setupPurpose = activePinSetupPurpose!!
                val setupSubtitle = when (setupPurpose) {
                    ActivePinSetupPurpose.PROTECTION_OFF_FIRST_SETUP ->
                        stringResource(R.string.protection_gate_title)
                    ActivePinSetupPurpose.ALLOWANCE_ACTION_FIRST_PIN_SETUP ->
                        stringResource(R.string.allowance_pin_setup_subtitle)
                    ActivePinSetupPurpose.STRICT_BYPASS_FIRST_PIN_SETUP ->
                        stringResource(R.string.study_strict_pin_setup_subtitle)
                    ActivePinSetupPurpose.SETTINGS_SET_NEW_PIN,
                    ActivePinSetupPurpose.SETTINGS_CHANGE_PIN ->
                        stringResource(R.string.set_pin_subtitle)
                }
                SetNewPinScreen(
                    subtitle = setupSubtitle,
                    onPinSaved = {
                        activePinSetupPurpose = null
                        val resumePurpose = pinPurposeAfterSetup
                        pinPurposeAfterSetup = null
                        if (resumePurpose != null) activePinVerifyPurpose = resumePurpose
                    },
                    onSavePin = { pin ->
                        onSavePinOverride?.invoke(pin)
                            ?: requireNotNull(app).pinManager.setPin(pin)
                    },
                    onCancel = {
                        activePinSetupPurpose = null
                        val cancelledPurpose = pinPurposeAfterSetup
                        pinPurposeAfterSetup = null
                        if (cancelledPurpose == ActivePinVerifyPurpose.ALLOWANCE_ACTION) {
                            pendingAllowanceCommand = null
                            pendingStudyBreakSegmentRowId = null
                        }
                    },
                )
            }

            if (showPinRecoveryOverlay) {
                val app = focusHarborApplication
                RecoveryOrSetPinFlow(
                    needsRecovery = true,
                    onPinSaved = {
                        showPinRecoveryOverlay = false
                        val resumePurpose = pinPurposeAfterSetup
                        pinPurposeAfterSetup = null
                        if (resumePurpose != null) activePinVerifyPurpose = resumePurpose
                    },
                    onSavePin = { pin ->
                        onSavePinOverride?.invoke(pin)
                            ?: requireNotNull(app).pinManager.setPin(pin)
                    },
                    onCancelRecovery = {
                        showPinRecoveryOverlay = false
                        val cancelledPurpose = pinPurposeAfterSetup
                        pinPurposeAfterSetup = null
                        if (cancelledPurpose == ActivePinVerifyPurpose.ALLOWANCE_ACTION) {
                            pendingAllowanceCommand = null
                            pendingStudyBreakSegmentRowId = null
                        }
                    },
                )
            }

            if (showBottomBar) {
                FocusHarborBottomBar(
                    selectedTab = selectedTab,
                    onSelectTab = { target ->
                        if (FocusHarborRoutes.shouldPopCurrentTabToRoot(selectedTab, currentRoute, target)) {
                            val popped = navController.popBackStack(target.route, inclusive = false)
                            if (!popped) {
                                navController.navigate(target.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        inclusive = false
                                    }
                                    launchSingleTop = true
                                }
                            }
                        } else if (currentRoute != target.route) {
                            navController.navigate(target.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            AnimatedVisibility(
                visible = toastMessage != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(
                        bottom = if (showBottomBar) {
                            metrics.bottomNavHeight + metrics.bottomNavBottomMargin + 14.dp
                        } else {
                            28.dp
                        },
                    ),
            ) {
                val activeToast = toastMessage.orEmpty()
                val pillShape = RoundedCornerShape(999.dp)
                Box(
                    modifier = Modifier
                        .widthIn(max = 340.dp)
                        .shadow(8.dp, pillShape)
                        .clip(pillShape)
                        .background(Color(0xFF2F3D34))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = activeToast,
                        style = FocusHarborTheme.typography.sub.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 15.6.sp,
                        ),
                        color = Color(0xFFF1F0E6),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (showUsageRationaleDialog) {
                UsageAccessRationaleDialog(
                    onOpenSettings = {
                        showUsageRationaleDialog = false
                        ProtectionStatusChecker.openUsageAccessSettings(context)
                    },
                    onDismiss = { showUsageRationaleDialog = false },
                )
            }
        }
    }
}

@Composable
private fun HomeTabDestinationHost(
    preferences: AppPreferencesEntity,
    protectionPaused: Boolean,
    environment: ProtectionEnvironmentStatus,
    usageSummary: HomeUsageSummary,
    onRequestUsageAccess: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenReelsShorts: () -> Unit,
    onOpenAppBlocker: () -> Unit,
    onOpenFocusProfile: () -> Unit,
    onQuickAccessUnavailable: (String) -> Unit,
    onToggleProtection: () -> Unit,
    onClickDnsStatus: () -> Unit,
    onClickPermissionsStatus: () -> Unit,
    onFixTamper: (TamperCause) -> Unit,
    contentPadding: PaddingValues,
) {
    val tamperCause = TamperCause.fromFlag(preferences.dnsTamperFlag)
    val customizeToastTitle = stringResource(R.string.qa_customize)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(top = 12.dp),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = FocusHarborTheme.typography.wordmark,
            color = FocusHarborTheme.colors.primaryText,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.app_tagline),
            style = FocusHarborTheme.typography.tagline,
            color = FocusHarborTheme.colors.secondaryText,
        )
        Spacer(modifier = Modifier.height(12.dp))
        HomeHeroStatRow(
            summary = usageSummary,
            onRequestUsageAccess = onRequestUsageAccess,
            onOpenReports = onOpenReports,
        )
        Spacer(modifier = Modifier.height(16.dp))
        HomeProtectionSection(
            protectionEnabled = preferences.protectionEnabled,
            protectionPaused = protectionPaused,
            tamperCause = tamperCause,
            environment = environment,
            onToggleProtection = onToggleProtection,
            onClickDnsStatus = onClickDnsStatus,
            onClickPermissionsStatus = onClickPermissionsStatus,
            onFixTamper = onFixTamper,
        )
        Spacer(modifier = Modifier.height(14.dp))
        HomeQuickAccessGrid(
            dashboardCardOrder = preferences.dashboardCardOrder,
            onCustomizeClick = { onQuickAccessUnavailable(customizeToastTitle) },
            onCardClick = { id, title ->
                when (id) {
                    "schedule" -> onOpenFocusProfile()
                    "reels" -> onOpenReelsShorts()
                    "appblocker" -> onOpenAppBlocker()
                    else -> onQuickAccessUnavailable(title)
                }
            },
        )
    }
}

@Composable
private fun FocusTabDestinationHost(
    environment: ProtectionEnvironmentStatus,
    onFixAccessibility: (AccessibilityGateState) -> Unit,
    contentPadding: PaddingValues,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(contentPadding)
            .padding(top = 12.dp),
    ) {
        Text(
            text = stringResource(R.string.screen_focus_hub),
            style = FocusHarborTheme.typography.h2,
            color = FocusHarborTheme.colors.primaryText,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(12.dp))
        AccessibilityRevokedBanner(
            environment = environment,
            onFixAction = onFixAccessibility,
        )
    }
}

@Composable
private fun StandardTabDestinationHost(
    title: String,
    contentPadding: PaddingValues,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(contentPadding)
            .padding(top = 12.dp),
    ) {
        Text(
            text = title,
            style = FocusHarborTheme.typography.h2,
            color = FocusHarborTheme.colors.primaryText,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
