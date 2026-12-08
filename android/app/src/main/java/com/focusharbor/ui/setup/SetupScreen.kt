package com.focusharbor.ui.setup

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusharbor.R
import com.focusharbor.data.repository.PrototypeDefaults
import com.focusharbor.platform.OemFamily
import com.focusharbor.platform.OemGuideSpec
import com.focusharbor.platform.ProtectionStatusChecker
import com.focusharbor.ui.theme.FocusHarborIcon
import com.focusharbor.ui.theme.FocusHarborIcons
import com.focusharbor.ui.theme.FocusHarborTheme

/**
 * 7-step First-Time Setup flow (`02_AppFlow.md` §1, `prototype/parts/views2.js` L157–238):
 * 1 Tutorial -> 2 Private DNS -> 3 Display over other apps -> 4 Accessibility
 * -> 5 Battery / Autostart / Background Running -> 6 Verification -> 7 Enable Main Protection.
 */
@Composable
fun SetupScreen(
    viewModel: SetupViewModel,
    onSetupFinished: () -> Unit,
    onVerificationGuardToast: () -> Unit,
    onBackFromTutorial: (() -> Unit)? = null,
    bottomContentPadding: Dp = 28.dp,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(Unit) {
        viewModel.refreshEnvironment(context)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshEnvironment(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val colors = FocusHarborTheme.colors
    val metrics = FocusHarborTheme.metrics
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        SetupHeader(
            step = state.currentStep,
            canGoBack = state.currentStep > 1 || onBackFromTutorial != null,
            onBack = {
                if (state.currentStep > 1) {
                    viewModel.goBackStep()
                } else {
                    onBackFromTutorial?.invoke()
                }
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = metrics.screenHorizontalPadding)
                .padding(bottom = bottomContentPadding),
        ) {
            StepProgressBar(currentStep = state.currentStep)

            when (state.currentStep) {
                SetupFlowRules.STEP_TUTORIAL -> TutorialStepContent(
                    onContinue = { viewModel.goToNextStep(context) },
                )
                SetupFlowRules.STEP_PRIVATE_DNS -> PrivateDnsStepContent(
                    state = state,
                    context = context,
                    onBack = viewModel::goBackStep,
                    onNext = { viewModel.goToNextStep(context) },
                )
                SetupFlowRules.STEP_OVERLAY -> DisplayOverAppsStepContent(
                    state = state,
                    onOpenOverlaySettings = {
                        viewModel.onOpenStepSettings(SetupFlowRules.STEP_OVERLAY)
                        ProtectionStatusChecker.openOverlayPermissionSettings(context)
                    },
                    onOpenAppInfo = {
                        ProtectionStatusChecker.openAppInfoSettings(context)
                    },
                    onBack = viewModel::goBackStep,
                    onNext = { viewModel.goToNextStep(context) },
                )
                SetupFlowRules.STEP_ACCESSIBILITY -> AccessibilityStepContent(
                    state = state,
                    onOpenAccessibilitySettings = {
                        viewModel.onOpenStepSettings(SetupFlowRules.STEP_ACCESSIBILITY)
                        ProtectionStatusChecker.openAccessibilitySettings(context)
                    },
                    onOpenAppInfo = {
                        ProtectionStatusChecker.openAppInfoSettings(context)
                    },
                    onOpenOemBackground = {
                        ProtectionStatusChecker.openOemBackgroundSettings(context, state.oemGuide.family)
                    },
                    onRecheck = {
                        viewModel.refreshEnvironment(context)
                    },
                    onBack = viewModel::goBackStep,
                    onNext = { viewModel.goToNextStep(context) },
                )
                SetupFlowRules.STEP_OEM_BATTERY -> OemBatteryStepContent(
                    state = state,
                    context = context,
                    onOpenBattery = {
                        viewModel.markBatteryPromptOpened()
                        ProtectionStatusChecker.openBatteryOptimizationDialog(context)
                    },
                    onNext = { viewModel.goToNextStep(context) },
                )
                SetupFlowRules.STEP_VERIFICATION -> VerificationStepContent(
                    state = state,
                    onJumpToStep = viewModel::jumpToStep,
                    onBack = viewModel::goBackStep,
                    onNext = { viewModel.goToNextStep(context) },
                )
                SetupFlowRules.STEP_ENABLE -> EnableProtectionStepContent(
                    state = state,
                    onJumpToStep = viewModel::jumpToStep,
                    onEnable = {
                        viewModel.enableMainProtection(
                            context = context,
                            onValidationFailedToast = onVerificationGuardToast,
                            onEnabled = onSetupFinished,
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun SetupHeader(
    step: Int,
    canGoBack: Boolean,
    onBack: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val title = if (step == SetupFlowRules.STEP_TUTORIAL) {
        stringResource(R.string.setup_step_tutorial)
    } else {
        stringResource(R.string.setup_title_main)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (canGoBack) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.5.dp, colors.outline, RoundedCornerShape(10.dp))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                FocusHarborIcon(
                    key = FocusHarborIcons.ACTION_BACK,
                    contentDescription = stringResource(R.string.setup_back),
                    size = 18.dp,
                    tint = colors.primaryText,
                )
            }
        } else {
            Spacer(modifier = Modifier.size(34.dp))
        }

        Text(
            text = title,
            style = FocusHarborTheme.typography.h3,
            color = colors.primaryText,
        )

        Text(
            text = stringResource(R.string.setup_step_counter, step),
            style = FocusHarborTheme.typography.xs,
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun StepProgressBar(currentStep: Int) {
    val colors = FocusHarborTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (index in 1..7) {
            val barColor = when {
                index < currentStep -> colors.primarySage
                index == currentStep -> colors.primaryForest
                else -> colors.outline
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(barColor),
            )
        }
    }
}

@Composable
private fun TutorialStepContent(
    onContinue: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val steps = listOf(
        stringResource(R.string.setup_step_private_dns) to stringResource(R.string.setup_tutorial_adguard_sub),
        stringResource(R.string.setup_step_display_over) to stringResource(R.string.setup_tutorial_permission_sub),
        stringResource(R.string.setup_step_accessibility) to stringResource(R.string.setup_tutorial_permission_sub),
        stringResource(R.string.setup_step_battery_autostart) to stringResource(R.string.setup_tutorial_oem_sub),
        stringResource(R.string.setup_step_verification) to "",
        stringResource(R.string.setup_step_enable) to "",
    )

    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.primarySage.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center,
    ) {
        FocusHarborIcon(
            key = FocusHarborIcons.PROTECTION_ON,
            contentDescription = null,
            size = 30.dp,
            tint = colors.forestText,
        )
    }

    Spacer(modifier = Modifier.height(12.dp))
    Text(
        text = stringResource(R.string.setup_tutorial_headline),
        style = FocusHarborTheme.typography.h2,
        color = colors.primaryText,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.setup_tutorial_body),
        style = FocusHarborTheme.typography.sm,
        color = colors.secondaryText,
    )
    Spacer(modifier = Modifier.height(14.dp))

    SetupSurfaceCard(contentPadding = PaddingValues(vertical = 4.dp)) {
        steps.forEachIndexed { idx, (label, subtitle) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StepNumberBadge(number = idx + 2)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = FocusHarborTheme.typography.sm.copy(fontWeight = FontWeight.Bold),
                        color = colors.primaryText,
                    )
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            style = FocusHarborTheme.typography.xs,
                            color = colors.secondaryText,
                        )
                    }
                }
            }
            if (idx < steps.lastIndex) {
                HorizontalDivider(
                    color = colors.outline.copy(alpha = 0.6f),
                    modifier = Modifier.padding(horizontal = 14.dp),
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))
    PrimarySetupButton(
        text = stringResource(R.string.setup_continue),
        enabled = true,
        onClick = onContinue,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PrivateDnsStepContent(
    state: SetupUiState,
    context: Context,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val ok = state.environment.isPrivateDnsValid

    Text(
        text = stringResource(R.string.setup_step_private_dns),
        style = FocusHarborTheme.typography.h2,
        color = colors.primaryText,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.setup_dns_rationale),
        style = FocusHarborTheme.typography.sm,
        color = colors.secondaryText,
    )
    Spacer(modifier = Modifier.height(12.dp))

    SetupSurfaceCard {
        InstructionRow(
            stepNumber = 1,
            text = buildAnnotatedString {
                append(stringResource(R.string.setup_dns_instr_1_prefix))
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(stringResource(R.string.setup_dns_instr_1_bold))
                }
            },
        )
        InstructionRow(
            stepNumber = 2,
            text = buildAnnotatedString {
                append(stringResource(R.string.setup_dns_instr_2_prefix))
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(stringResource(R.string.setup_dns_instr_2_bold))
                }
            },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            StepNumberBadge(number = 3)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(R.string.setup_dns_instr_3_prefix),
                    style = FocusHarborTheme.typography.sm,
                    color = colors.primaryText,
                )
                Text(
                    text = PrototypeDefaults.REQUIRED_PRIVATE_DNS_HOST,
                    style = FocusHarborTheme.typography.mono,
                    color = colors.primaryText,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.surfaceVariant)
                        .border(1.dp, colors.outline, RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )
                Text(
                    text = stringResource(R.string.setup_dns_instr_3_suffix),
                    style = FocusHarborTheme.typography.sm,
                    color = colors.primaryText,
                )
            }
        }
        InstructionRow(
            stepNumber = 4,
            text = buildAnnotatedString {
                append(stringResource(R.string.setup_dns_instr_4))
            },
        )

        Spacer(modifier = Modifier.height(8.dp))
        SecondarySetupButton(
            text = stringResource(R.string.setup_dns_open_btn),
            iconKey = FocusHarborIcons.SETUP_DNS,
            onClick = { ProtectionStatusChecker.openPrivateDnsSettings(context) },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    val cardModifier = if (ok) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(FocusHarborTheme.metrics.cardCornerRadius))
            .background(colors.surface)
            .border(
                width = 1.5.dp,
                color = colors.success.copy(alpha = 0.55f),
                shape = RoundedCornerShape(FocusHarborTheme.metrics.cardCornerRadius),
            )
    } else {
        val dashColor = colors.outline
        val cornerPx = 18.dp
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerPx))
            .background(colors.surface)
            .drawBehind {
                drawRoundRect(
                    color = dashColor,
                    cornerRadius = CornerRadius(cornerPx.toPx(), cornerPx.toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
                    ),
                )
            }
    }

    Row(
        modifier = cardModifier.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    if (ok) colors.success.copy(alpha = 0.18f)
                    else colors.primarySage.copy(alpha = 0.22f),
                ),
            contentAlignment = Alignment.Center,
        ) {
            FocusHarborIcon(
                key = if (ok) FocusHarborIcons.ACTION_CHECK else FocusHarborIcons.SETUP_DNS,
                contentDescription = null,
                size = 18.dp,
                tint = if (ok) colors.success else colors.forestText,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (ok) {
                    stringResource(R.string.setup_dns_detected)
                } else {
                    stringResource(R.string.setup_dns_waiting)
                },
                style = FocusHarborTheme.typography.sm.copy(fontWeight = FontWeight.Bold),
                color = colors.primaryText,
            )
            val subText = if (ok) {
                stringResource(R.string.setup_dns_verified_sub)
            } else {
                val host = state.environment.privateDnsHostname
                if (host.isNullOrBlank()) {
                    stringResource(R.string.setup_dns_current_auto)
                } else {
                    stringResource(R.string.setup_dns_current_value, host)
                }
            }
            Text(
                text = subText,
                style = FocusHarborTheme.typography.xs,
                color = colors.secondaryText,
            )
        }
    }

    if (!ok) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.setup_dns_unmet),
            style = FocusHarborTheme.typography.xs,
            color = colors.warning,
        )
    }

    SetupNavButtons(
        canProceed = ok,
        nextLabel = stringResource(R.string.setup_next_display_over),
        onBack = onBack,
        onNext = onNext,
    )
    SetupStepsFooter()
}

@Composable
private fun DisplayOverAppsStepContent(
    state: SetupUiState,
    onOpenOverlaySettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val ok = state.environment.displayOverOtherAppsGranted
    val showRestrictedHint = state.shouldShowRestrictedHintFor(SetupFlowRules.STEP_OVERLAY)

    Text(
        text = stringResource(R.string.setup_step_display_over),
        style = FocusHarborTheme.typography.h2,
        color = colors.primaryText,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.setup_overlay_rationale),
        style = FocusHarborTheme.typography.sm,
        color = colors.secondaryText,
    )
    Spacer(modifier = Modifier.height(12.dp))

    SetupSurfaceCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconTile(iconKey = FocusHarborIcons.SETUP_OVERLAY, isPositive = ok)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = FocusHarborTheme.typography.sm.copy(fontWeight = FontWeight.Bold),
                    color = colors.primaryText,
                )
                Text(
                    text = if (ok) {
                        stringResource(R.string.setup_overlay_allowed)
                    } else {
                        stringResource(R.string.setup_overlay_not_allowed)
                    },
                    style = FocusHarborTheme.typography.xs,
                    color = colors.secondaryText,
                )
            }
            StatusTag(
                positive = ok,
                label = if (ok) {
                    stringResource(R.string.setup_badge_granted)
                } else {
                    stringResource(R.string.setup_badge_perm_required)
                },
            )
        }

        if (!ok) {
            Spacer(modifier = Modifier.height(12.dp))
            SecondarySetupButton(
                text = stringResource(R.string.setup_overlay_grant_btn),
                iconKey = FocusHarborIcons.SETUP_OVERLAY,
                onClick = onOpenOverlaySettings,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (!ok) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.setup_overlay_not_allowed),
            style = FocusHarborTheme.typography.xs,
            color = colors.warning,
        )
    }

    if (showRestrictedHint) {
        Spacer(modifier = Modifier.height(12.dp))
        RestrictedSettingsHintCard(onOpenAppInfo = onOpenAppInfo)
    }

    SetupNavButtons(
        canProceed = ok,
        nextLabel = stringResource(R.string.setup_next_accessibility),
        onBack = onBack,
        onNext = onNext,
    )
    SetupStepsFooter()
}

@Composable
private fun AccessibilityStepContent(
    state: SetupUiState,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenOemBackground: () -> Unit,
    onRecheck: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val granted = state.environment.accessibilityGranted
    val operational = state.environment.isAccessibilityOperational
    val showRestrictedHint = state.shouldShowRestrictedHintFor(SetupFlowRules.STEP_ACCESSIBILITY)
    val showRepairCard = SetupFlowRules.shouldShowAccessibilityRepairCard(state.environment)

    var wasRepairCardShown by rememberSaveable { mutableStateOf(false) }
    if (showRepairCard) {
        wasRepairCardShown = true
    }

    if (showRepairCard) {
        AccessibilityRepairCard(
            oemGuide = state.oemGuide,
            onOpenAccessibility = onOpenAccessibilitySettings,
            onOpenOemBackground = onOpenOemBackground,
            onRecheck = onRecheck,
        )
        Spacer(modifier = Modifier.height(12.dp))
    } else if (wasRepairCardShown && operational) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(FocusHarborTheme.metrics.cardCornerRadius),
            color = colors.success.copy(alpha = if (colors.isDark) 0.14f else 0.10f),
            border = BorderStroke(1.dp, colors.success.copy(alpha = 0.55f)),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FocusHarborIcon(
                    key = FocusHarborIcons.ACTION_CHECK,
                    contentDescription = null,
                    size = 16.dp,
                    tint = colors.success,
                )
                Text(
                    text = stringResource(R.string.access_repair_running),
                    style = FocusHarborTheme.typography.xs.copy(fontWeight = FontWeight.Bold),
                    color = colors.success,
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }

    Text(
        text = stringResource(R.string.setup_step_accessibility),
        style = FocusHarborTheme.typography.h2,
        color = colors.primaryText,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.setup_acc_rationale),
        style = FocusHarborTheme.typography.sm,
        color = colors.secondaryText,
    )
    Spacer(modifier = Modifier.height(12.dp))

    SetupSurfaceCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconTile(iconKey = FocusHarborIcons.SETUP_ACCESSIBILITY, isPositive = operational)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.setup_acc_title),
                    style = FocusHarborTheme.typography.sm.copy(fontWeight = FontWeight.Bold),
                    color = colors.primaryText,
                )
                val statusSub = when {
                    operational -> stringResource(R.string.setup_acc_running)
                    granted -> stringResource(R.string.setup_acc_stopped)
                    else -> stringResource(R.string.setup_acc_not_granted)
                }
                Text(
                    text = statusSub,
                    style = FocusHarborTheme.typography.xs,
                    color = colors.secondaryText,
                )
            }
            StatusTag(
                positive = operational,
                label = if (operational) {
                    stringResource(R.string.setup_badge_active)
                } else {
                    stringResource(R.string.setup_badge_perm_required)
                },
            )
        }

        if (!operational) {
            Spacer(modifier = Modifier.height(12.dp))
            SecondarySetupButton(
                text = stringResource(R.string.setup_acc_grant_btn),
                iconKey = FocusHarborIcons.SETUP_ACCESSIBILITY,
                onClick = onOpenAccessibilitySettings,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (!operational) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (granted) {
                stringResource(R.string.setup_acc_stopped)
            } else {
                stringResource(R.string.setup_acc_not_granted)
            },
            style = FocusHarborTheme.typography.xs,
            color = colors.warning,
        )
    }

    if (showRestrictedHint) {
        Spacer(modifier = Modifier.height(12.dp))
        RestrictedSettingsHintCard(onOpenAppInfo = onOpenAppInfo)
    }

    SetupNavButtons(
        canProceed = operational,
        nextLabel = stringResource(R.string.setup_next_oem),
        onBack = onBack,
        onNext = onNext,
    )
    SetupStepsFooter()
}

@Composable
private fun AccessibilityRepairCard(
    oemGuide: OemGuideSpec,
    onOpenAccessibility: () -> Unit,
    onOpenOemBackground: () -> Unit,
    onRecheck: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val shape = RoundedCornerShape(FocusHarborTheme.metrics.cardCornerRadius)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = colors.warning.copy(alpha = if (colors.isDark) 0.14f else 0.10f),
        border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FocusHarborIcon(
                    key = FocusHarborIcons.STATE_WARNING,
                    contentDescription = null,
                    size = 18.dp,
                    tint = colors.warning,
                )
                Text(
                    text = stringResource(R.string.access_repair_card_title),
                    style = FocusHarborTheme.typography.sm.copy(fontWeight = FontWeight.Bold),
                    color = colors.primaryText,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = stringResource(R.string.access_repair_card_body),
                style = FocusHarborTheme.typography.xs,
                color = colors.secondaryText,
            )

            // Step 1: Open Accessibility
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = stringResource(R.string.access_repair_step1_label),
                    style = FocusHarborTheme.typography.xs.copy(fontWeight = FontWeight.Bold),
                    color = colors.primaryText,
                )
                Text(
                    text = stringResource(R.string.access_repair_step1_sub),
                    style = FocusHarborTheme.typography.xs,
                    color = colors.secondaryText,
                )
                Spacer(modifier = Modifier.height(2.dp))
                OutlinedButton(
                    onClick = onOpenAccessibility,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.access_repair_step1_btn),
                        style = FocusHarborTheme.typography.xs.copy(fontWeight = FontWeight.Bold),
                        color = colors.primaryText,
                    )
                }
            }

            // Step 2: OEM Background (if not generic)
            if (oemGuide.family != OemFamily.GENERIC) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = stringResource(R.string.access_repair_step2_label),
                        style = FocusHarborTheme.typography.xs.copy(fontWeight = FontWeight.Bold),
                        color = colors.primaryText,
                    )
                    Text(
                        text = stringResource(R.string.access_repair_step2_sub, oemGuide.badgeLabel),
                        style = FocusHarborTheme.typography.xs,
                        color = colors.secondaryText,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    OutlinedButton(
                        onClick = onOpenOemBackground,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.outline),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.access_repair_step2_btn),
                            style = FocusHarborTheme.typography.xs.copy(fontWeight = FontWeight.Bold),
                            color = colors.primaryText,
                        )
                    }
                }
            }

            // Step 3: Re-check
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = stringResource(R.string.access_repair_step3_label),
                    style = FocusHarborTheme.typography.xs.copy(fontWeight = FontWeight.Bold),
                    color = colors.primaryText,
                )
                Spacer(modifier = Modifier.height(2.dp))
                OutlinedButton(
                    onClick = onRecheck,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    FocusHarborIcon(
                        key = FocusHarborIcons.ACTION_RECHECK,
                        contentDescription = null,
                        size = 14.dp,
                        tint = colors.forestText,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.access_repair_step3_btn),
                        style = FocusHarborTheme.typography.xs.copy(fontWeight = FontWeight.Bold),
                        color = colors.primaryText,
                    )
                }
            }
        }
    }
}

@Composable
private fun RestrictedSettingsHintCard(
    onOpenAppInfo: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val shape = RoundedCornerShape(FocusHarborTheme.metrics.cardCornerRadius)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = colors.warning.copy(alpha = if (colors.isDark) 0.14f else 0.10f),
        border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FocusHarborIcon(
                    key = FocusHarborIcons.STATE_WARNING,
                    contentDescription = null,
                    size = 18.dp,
                    tint = colors.warning,
                )
                Text(
                    text = stringResource(R.string.setup_restricted_hint_title),
                    style = FocusHarborTheme.typography.sm.copy(fontWeight = FontWeight.Bold),
                    color = colors.primaryText,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = stringResource(R.string.setup_restricted_hint_body),
                style = FocusHarborTheme.typography.xs,
                color = colors.secondaryText,
            )
            OutlinedButton(
                onClick = onOpenAppInfo,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, colors.outline),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(
                    text = stringResource(R.string.setup_restricted_hint_action),
                    style = FocusHarborTheme.typography.xs.copy(fontWeight = FontWeight.Bold),
                    color = colors.primaryText,
                )
            }
        }
    }
}

@Composable
private fun OemBatteryStepContent(
    state: SetupUiState,
    context: Context,
    onOpenBattery: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val oem = state.oemGuide

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.setup_oem_title),
            style = FocusHarborTheme.typography.h2,
            color = colors.primaryText,
        )
        StatusTag(
            positive = true,
            label = stringResource(R.string.setup_oem_detected_badge, oem.badgeLabel),
        )
    }

    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = if (oem.isRecognizedOem) {
            stringResource(R.string.setup_oem_intro_recognized, oem.badgeLabel, oem.skinName)
        } else {
            stringResource(R.string.setup_oem_intro_generic)
        },
        style = FocusHarborTheme.typography.sm,
        color = colors.secondaryText,
    )
    Spacer(modifier = Modifier.height(12.dp))

    SetupSurfaceCard {
        OemInstructionLineRow(
            title = stringResource(R.string.setup_oem_battery_title),
            subtitle = stringResource(R.string.setup_oem_battery_sub),
            onOpen = onOpenBattery,
        )
    }

    if (!state.batteryPromptOpened) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.setup_oem_open_first_hint),
            style = FocusHarborTheme.typography.xs,
            color = colors.secondaryText,
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    PrimarySetupButton(
        text = stringResource(R.string.setup_next_verification),
        enabled = state.batteryPromptOpened,
        onClick = onNext,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun VerificationStepContent(
    state: SetupUiState,
    onJumpToStep: (Int) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val env = state.environment
    val checks = listOf(
        Triple(
            SetupFlowRules.STEP_PRIVATE_DNS,
            FocusHarborIcons.SETUP_DNS to stringResource(R.string.setup_step_private_dns),
            env.isPrivateDnsValid,
        ),
        Triple(
            SetupFlowRules.STEP_OVERLAY,
            FocusHarborIcons.SETUP_OVERLAY to stringResource(R.string.setup_step_display_over),
            env.displayOverOtherAppsGranted,
        ),
        Triple(
            SetupFlowRules.STEP_ACCESSIBILITY,
            FocusHarborIcons.SETUP_ACCESSIBILITY to stringResource(R.string.setup_acc_title),
            env.isAccessibilityOperational,
        ),
    )
    val allOk = checks.all { it.third }
    val firstFailing = state.firstFailingStep

    Text(
        text = stringResource(R.string.setup_step_verification),
        style = FocusHarborTheme.typography.h2,
        color = colors.primaryText,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.setup_verify_desc),
        style = FocusHarborTheme.typography.sm,
        color = colors.secondaryText,
    )
    Spacer(modifier = Modifier.height(12.dp))

    SetupSurfaceCard(contentPadding = PaddingValues(vertical = 4.dp)) {
        checks.forEachIndexed { idx, (stepIndex, iconAndLabel, passed) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !passed) { onJumpToStep(stepIndex) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                IconTile(iconKey = iconAndLabel.first, isPositive = passed)
                Text(
                    text = iconAndLabel.second,
                    style = FocusHarborTheme.typography.sm.copy(fontWeight = FontWeight.Bold),
                    color = colors.primaryText,
                    modifier = Modifier.weight(1f),
                )
                StatusTag(
                    positive = passed,
                    label = if (passed) {
                        stringResource(R.string.setup_badge_verified)
                    } else {
                        stringResource(R.string.setup_badge_missing)
                    },
                )
            }
            if (idx < checks.lastIndex) {
                HorizontalDivider(
                    color = colors.outline.copy(alpha = 0.6f),
                    modifier = Modifier.padding(horizontal = 14.dp),
                )
            }
        }
    }

    if (!allOk && firstFailing != null) {
        Spacer(modifier = Modifier.height(12.dp))
        SecondarySetupButton(
            text = stringResource(R.string.setup_verify_failed_fix),
            iconKey = FocusHarborIcons.QUICK_FIX,
            onClick = { onJumpToStep(firstFailing) },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    SetupNavButtons(
        canProceed = allOk,
        nextLabel = stringResource(R.string.setup_next_enable),
        onBack = onBack,
        onNext = onNext,
    )
    SetupStepsFooter()
}

@Composable
private fun EnableProtectionStepContent(
    state: SetupUiState,
    onJumpToStep: (Int) -> Unit,
    onEnable: () -> Unit,
) {
    val colors = FocusHarborTheme.colors

    Text(
        text = stringResource(R.string.setup_enable_title),
        style = FocusHarborTheme.typography.h2,
        color = colors.primaryText,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.setup_enable_desc),
        style = FocusHarborTheme.typography.sm,
        color = colors.secondaryText,
    )
    Spacer(modifier = Modifier.height(14.dp))

    SetupSurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.primaryForest),
                contentAlignment = Alignment.Center,
            ) {
                FocusHarborIcon(
                    key = FocusHarborIcons.PROTECTION_ON,
                    contentDescription = null,
                    size = 28.dp,
                    tint = Color.White,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.setup_enable_card_title),
                style = FocusHarborTheme.typography.h3,
                color = colors.primaryText,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.setup_enable_card_sub),
                style = FocusHarborTheme.typography.xs,
                color = colors.secondaryText,
            )
        }
    }

    val guardStep = state.guardMessageStep
    if (guardStep != null) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.setup_enable_guard_error),
            style = FocusHarborTheme.typography.xs,
            color = colors.error,
        )
        Spacer(modifier = Modifier.height(8.dp))
        SecondarySetupButton(
            text = stringResource(R.string.setup_verify_failed_fix),
            iconKey = FocusHarborIcons.QUICK_FIX,
            onClick = { onJumpToStep(guardStep) },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    Spacer(modifier = Modifier.height(16.dp))
    PrimarySetupButton(
        text = stringResource(R.string.setup_enable_title),
        enabled = true,
        onClick = onEnable,
        modifier = Modifier.fillMaxWidth(),
    )
    SetupStepsFooter()
}

@Composable
private fun OemInstructionLineRow(
    title: String,
    subtitle: String,
    onOpen: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = FocusHarborTheme.typography.sm.copy(fontWeight = FontWeight.Bold),
            color = colors.primaryText,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = FocusHarborTheme.typography.xs,
            color = colors.secondaryText,
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = onOpen,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, colors.outline),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.setup_open),
                style = FocusHarborTheme.typography.xs.copy(fontWeight = FontWeight.Bold),
                color = colors.primaryText,
            )
        }
    }
}

@Composable
private fun SetupSurfaceCard(
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val shape = RoundedCornerShape(FocusHarborTheme.metrics.cardCornerRadius)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.65f)),
    ) {
        Column(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}

@Composable
private fun StepNumberBadge(number: Int) {
    val colors = FocusHarborTheme.colors
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.primarySage.copy(alpha = 0.24f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = number.toString(),
            style = FocusHarborTheme.typography.sub.copy(fontWeight = FontWeight.ExtraBold),
            color = colors.forestText,
        )
    }
}

@Composable
private fun InstructionRow(
    stepNumber: Int,
    text: androidx.compose.ui.text.AnnotatedString,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        StepNumberBadge(number = stepNumber)
        Text(
            text = text,
            style = FocusHarborTheme.typography.sm,
            color = FocusHarborTheme.typography.body.let { FocusHarborTheme.colors.primaryText },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun IconTile(
    iconKey: String,
    isPositive: Boolean,
) {
    val colors = FocusHarborTheme.colors
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(
                if (isPositive) colors.success.copy(alpha = 0.16f)
                else colors.primarySage.copy(alpha = 0.22f),
            ),
        contentAlignment = Alignment.Center,
    ) {
        FocusHarborIcon(
            key = iconKey,
            contentDescription = null,
            size = 18.dp,
            tint = if (isPositive) colors.success else colors.forestText,
        )
    }
}

@Composable
private fun StatusTag(
    positive: Boolean,
    label: String,
) {
    val colors = FocusHarborTheme.colors
    val tint = if (positive) colors.success else colors.warning
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(tint.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FocusHarborIcon(
            key = if (positive) FocusHarborIcons.ACTION_CHECK else FocusHarborIcons.STATE_WARNING,
            contentDescription = null,
            size = 12.dp,
            tint = tint,
        )
        Text(
            text = label,
            style = FocusHarborTheme.typography.xs.copy(fontWeight = FontWeight.Bold),
            color = tint,
        )
    }
}

@Composable
private fun SetupNavButtons(
    canProceed: Boolean,
    nextLabel: String,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TextButton(
            onClick = onBack,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = stringResource(R.string.setup_back),
                style = FocusHarborTheme.typography.btn,
                color = colors.primaryText,
            )
        }
        PrimarySetupButton(
            text = nextLabel,
            enabled = canProceed,
            onClick = onNext,
            modifier = Modifier.weight(2f),
        )
    }
}

@Composable
private fun PrimarySetupButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FocusHarborTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primaryForest,
            contentColor = Color.White,
            disabledContainerColor = colors.outline.copy(alpha = 0.7f),
            disabledContentColor = colors.disabled,
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = FocusHarborTheme.typography.btn,
        )
    }
}

@Composable
private fun SecondarySetupButton(
    text: String,
    iconKey: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FocusHarborTheme.colors
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, colors.outline),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = modifier,
    ) {
        FocusHarborIcon(
            key = iconKey,
            contentDescription = null,
            size = 16.dp,
            tint = colors.forestText,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = FocusHarborTheme.typography.sm.copy(fontWeight = FontWeight.Bold),
            color = colors.primaryText,
        )
    }
}

@Composable
private fun SetupStepsFooter() {
    val stepTrail = listOf(
        stringResource(R.string.setup_step_tutorial),
        stringResource(R.string.setup_step_private_dns),
        stringResource(R.string.setup_step_display_over),
        stringResource(R.string.setup_step_accessibility),
        stringResource(R.string.setup_step_battery_autostart),
        stringResource(R.string.setup_step_verification),
        stringResource(R.string.setup_step_enable),
    ).joinToString(" → ")

    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = stringResource(R.string.setup_steps_footer_prefix) + stepTrail,
        style = FocusHarborTheme.typography.xs,
        color = FocusHarborTheme.colors.secondaryText,
    )
}
