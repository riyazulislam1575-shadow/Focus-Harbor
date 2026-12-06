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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.focusharbor.R
import com.focusharbor.data.db.entity.AppPreferencesEntity
import com.focusharbor.data.repository.AppPreferencesRepository
import com.focusharbor.platform.ProtectionEnvironmentStatus
import com.focusharbor.platform.ProtectionMonitor
import com.focusharbor.platform.ProtectionToggleAction
import com.focusharbor.platform.TamperCause
import com.focusharbor.ui.home.HomeProtectionSection
import com.focusharbor.ui.navigation.FocusHarborBottomBar
import com.focusharbor.ui.navigation.FocusHarborRoutes
import com.focusharbor.ui.navigation.FocusHarborTab
import com.focusharbor.ui.setup.SetupFlowRules
import com.focusharbor.ui.setup.SetupScreen
import com.focusharbor.ui.setup.SetupViewModel
import com.focusharbor.ui.theme.FocusHarborTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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

    var toastMessage by remember { mutableStateOf<String?>(null) }
    var toastToken by remember { mutableStateOf(0) }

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
                batteryAck = preferences.batteryOptimizationAcknowledged,
            )
            navController.navigate(FocusHarborRoutes.ROUTE_SETUP) {
                launchSingleTop = true
            }
        }
    }

    fun handleProtectionCardToggle() {
        coroutineScope.launch {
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
            ) {
                composable(FocusHarborRoutes.ROUTE_SETUP) {
                    val setupViewModel: SetupViewModel = viewModel(
                        factory = SetupViewModel.Factory(preferencesRepository),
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
                composable(FocusHarborTab.HOME.route) {
                    HomeTabDestinationHost(
                        preferences = preferences,
                        environment = environment,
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
                        onFixTamper = { cause ->
                            val step = when (cause) {
                                TamperCause.DNS -> SetupFlowRules.STEP_PRIVATE_DNS
                                TamperCause.DISPLAY -> SetupFlowRules.STEP_OVERLAY
                                TamperCause.ACCESSIBILITY -> SetupFlowRules.STEP_ACCESSIBILITY
                            }
                            openSetupAt(step)
                        },
                        contentPadding = contentInsets,
                    )
                }
                composable(FocusHarborTab.FOCUS.route) {
                    StandardTabDestinationHost(
                        title = stringResource(R.string.screen_focus_hub),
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
                        navController.navigate(target.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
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
        }
    }
}

@Composable
private fun HomeTabDestinationHost(
    preferences: AppPreferencesEntity,
    environment: ProtectionEnvironmentStatus,
    onToggleProtection: () -> Unit,
    onClickDnsStatus: () -> Unit,
    onClickPermissionsStatus: () -> Unit,
    onFixTamper: (TamperCause) -> Unit,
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
        Spacer(modifier = Modifier.height(16.dp))
        HomeProtectionSection(
            protectionEnabled = preferences.protectionEnabled,
            tamperCause = TamperCause.fromFlag(preferences.dnsTamperFlag),
            environment = environment,
            onToggleProtection = onToggleProtection,
            onClickDnsStatus = onClickDnsStatus,
            onClickPermissionsStatus = onClickPermissionsStatus,
            onFixTamper = onFixTamper,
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
