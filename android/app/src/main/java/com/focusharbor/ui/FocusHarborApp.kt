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
import com.focusharbor.data.repository.AppPreferencesRepository
import com.focusharbor.platform.AccessibilityGateState
import com.focusharbor.platform.DailyUsageBreakdown
import com.focusharbor.platform.HomeUsageSummary
import com.focusharbor.platform.ProtectionEnvironmentStatus
import com.focusharbor.security.ProtectionGateDecision
import com.focusharbor.security.ProtectionToggleGate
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
import com.focusharbor.ui.setup.SetupFlowRules
import com.focusharbor.ui.setup.SetupScreen
import com.focusharbor.ui.setup.SetupViewModel
import com.focusharbor.ui.theme.FocusHarborTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Root Compose shell (`06_Plan.md` Task 1.5–1.7):
 * - Always launches Home-first (`FocusHarborTab.HOME.route`), even on a fresh install (1 Dec 2026 human decision).
 * - Checks Private DNS / Display-over / Accessibility on every resume and collects live tamper events.
 * - Renders the 5-tab frosted bottom bar and the compact prototype capsule `.toast` pill (`app.css` L352).
 */
@Composable
fun FocusHarborApp(
    preferences: AppPreferencesEntity,
    preferencesRepository: AppPreferencesRepository,
    protectionMonitor: ProtectionMonitor,
    isFullScreenOverlayActive: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: FocusHarborTab.HOME.route
    val selectedTab = FocusHarborRoutes.tabForRoute(currentRoute)
    val showBottomBar = FocusHarborRoutes.shouldShowBottomBar(
        route = currentRoute,
        isFullScreenOverlayActive = isFullScreenOverlayActive,
    )

    val environment by protectionMonitor.environmentFlow.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current

    var toastMessage by remember { mutableStateOf<String?>(null) }
    var toastToken by remember { mutableStateOf(0) }
    var showUsageRationaleDialog by remember { mutableStateOf(false) }
    var showProtectionPinModal by rememberSaveable { mutableStateOf(false) }
    var showProtectionPinSetup by rememberSaveable { mutableStateOf(false) }
    var showProtectionRecovery by rememberSaveable { mutableStateOf(false) }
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
    val pausePendingToastText = stringResource(R.string.toast_pause_pending)
    val recheckedToastText = stringResource(R.string.toast_rechecked_now)
    val repairToastText = stringResource(R.string.toast_repair_rechecked)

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

    fun handleProtectionCardToggle() {
        coroutineScope.launch {
            if (preferences.protectionEnabled) {
                val hasPin = !preferences.pinHash.isNullOrBlank()
                when (ProtectionToggleGate.decide(targetOff = true, hasPinSet = hasPin)) {
                    ProtectionGateDecision.NeedsPin -> {
                        showProtectionPinModal = true
                    }
                    ProtectionGateDecision.NeedsPinSetup -> {
                        showProtectionPinSetup = true
                    }
                    ProtectionGateDecision.Proceed -> {
                        preferencesRepository.updateProtectionState(
                            enabled = false,
                            tamperFlag = null,
                        )
                    }
                    ProtectionGateDecision.Stay -> {}
                }
            } else {
                val latestEnv = protectionMonitor.checkNow()
                val action = ProtectionMonitor.resolveToggleAction(
                    protectionEnabled = preferences.protectionEnabled,
                    setupCompleted = preferences.setupCompleted,
                    setupStep = preferences.setupStep,
                    env = latestEnv,
                )
                when (action) {
                    is ProtectionToggleAction.OpenSetupAtStep -> {
                        openSetupAt(
                            step = action.step,
                            recordedTamper = action.recordedTamper,
                        )
                    }
                    ProtectionToggleAction.TurnProtectionOn -> {
                        preferencesRepository.updateProtectionState(
                            enabled = true,
                            tamperFlag = null,
                        )
                        showCapsuleToast(protectionOnToastText)
                    }
                    ProtectionToggleAction.RouteToPauseFlow -> {
                        showCapsuleToast(pausePendingToastText)
                    }
                }
            }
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
                    ReelsShortsRouteScreen(
                        reelsShortsTogglesJson = preferences.reelsShortsToggles,
                        environment = environment,
                        contentPadding = contentInsets,
                        onBack = { navController.popBackStack() },
                        onOpenProtectionSetupAccessibility = {
                            openSetupAt(SetupFlowRules.STEP_ACCESSIBILITY)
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
                    )
                }
                composable(FocusHarborRoutes.ROUTE_FOCUS_PROFILE) {
                    FocusProfileRouteScreen(
                        contentPadding = contentInsets,
                        onBack = { navController.popBackStack() },
                        onShowToast = ::showCapsuleToast,
                    )
                }
                composable(FocusHarborTab.HOME.route) {
                    HomeTabDestinationHost(
                        preferences = preferences,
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

                    if (showProtectionPinModal) {
                        val app = context.applicationContext as FocusHarborApplication
                        PinModal(
                            title = stringResource(R.string.protection_gate_prompt),
                            retryCount = preferences.pinRetryCount,
                            lockoutUntilMs = preferences.pinLockoutUntil,
                            fingerprintEnabled = preferences.fingerprintUnlockEnabled,
                            onDismiss = {
                                showProtectionPinModal = false
                            },
                            onPinSuccess = {
                                showProtectionPinModal = false
                                coroutineScope.launch {
                                    preferencesRepository.updateProtectionState(
                                        enabled = false,
                                        tamperFlag = null,
                                    )
                                }
                            },
                            onVerifyPin = { pin ->
                                app.pinVerifier.verifyOrThrow(pin)
                            },
                            onBiometricSuccess = {
                                app.pinVerifier.recordBiometricSuccessOrThrow()
                            },
                            onRecoveryRequested = {
                                showProtectionPinModal = false
                                showProtectionRecovery = true
                            },
                        )
                    }

                    if (showProtectionPinSetup) {
                        val app = context.applicationContext as FocusHarborApplication
                        SetNewPinScreen(
                            subtitle = stringResource(R.string.protection_gate_title),
                            onPinSaved = {
                                showProtectionPinSetup = false
                                showProtectionPinModal = true
                            },
                            onSavePin = { pin ->
                                app.pinManager.setPin(pin)
                            },
                            onCancel = {
                                showProtectionPinSetup = false
                            },
                        )
                    }

                    if (showProtectionRecovery) {
                        val app = context.applicationContext as FocusHarborApplication
                        RecoveryOrSetPinFlow(
                            needsRecovery = true,
                            onPinSaved = {
                                showProtectionRecovery = false
                                showProtectionPinModal = true
                            },
                            onSavePin = { pin ->
                                app.pinManager.setPin(pin)
                            },
                            onCancelRecovery = {
                                showProtectionRecovery = false
                            },
                        )
                    }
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
                    StandardTabDestinationHost(
                        title = stringResource(R.string.screen_study_mode),
                        contentPadding = contentInsets,
                    )
                }
                composable(FocusHarborTab.WAVE.route) {
                    StandardTabDestinationHost(
                        title = stringResource(R.string.screen_wave),
                        contentPadding = contentInsets,
                    )
                }
                composable(FocusHarborTab.SETTINGS.route) {
                    StandardTabDestinationHost(
                        title = stringResource(R.string.screen_settings),
                        contentPadding = contentInsets,
                    )
                }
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
