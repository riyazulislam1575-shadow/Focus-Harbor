package com.focusharbor.ui.study

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusharbor.R
import com.focusharbor.data.db.entity.AppPreferencesEntity
import com.focusharbor.study.PomodoroPhase
import com.focusharbor.study.StudyEarlyExitPolicy
import com.focusharbor.study.StudySessionUiState
import com.focusharbor.ui.theme.FocusHarborIcon
import com.focusharbor.ui.theme.FocusHarborIcons
import com.focusharbor.ui.theme.FocusHarborTheme
import java.util.Locale

@Composable
fun StudyRouteScreen(
    preferences: AppPreferencesEntity,
    sessionState: StudySessionUiState,
    protectionEnabled: Boolean,
    canUseStrictBypassToday: Boolean,
    contentPadding: PaddingValues,
    onToggleStrictDefault: (Boolean) -> Unit,
    onStartFocusSession: () -> Unit,
    onPauseOrBlockedClick: () -> Unit,
    onResume: () -> Unit,
    onCompleteFocusToBreak: () -> Unit,
    onStopUnrestrictedFocusEarly: () -> Unit,
    onRequestStrictBypass: () -> Unit,
    onRequestBreakEarlyExit: (remainingMinutes: Int, scopeDescription: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(
                start = FocusHarborTheme.metrics.screenHorizontalPadding,
                end = FocusHarborTheme.metrics.screenHorizontalPadding,
                top = 12.dp,
                bottom = contentPadding.calculateBottomPadding(),
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.screen_study_mode),
            style = typography.h2,
            color = colors.primaryText,
            modifier = Modifier.fillMaxWidth(),
        )

        if (!sessionState.isRunning) {
            IdleStudyCard(
                preferences = preferences,
                onToggleStrictDefault = onToggleStrictDefault,
                onStartFocusSession = onStartFocusSession,
            )
        } else {
            ActiveStudyCard(
                sessionState = sessionState,
                protectionEnabled = protectionEnabled,
                canUseStrictBypassToday = canUseStrictBypassToday,
                onPauseOrBlockedClick = onPauseOrBlockedClick,
                onResume = onResume,
                onCompleteFocusToBreak = onCompleteFocusToBreak,
                onStopUnrestrictedFocusEarly = onStopUnrestrictedFocusEarly,
                onRequestStrictBypass = onRequestStrictBypass,
                onRequestBreakEarlyExit = onRequestBreakEarlyExit,
            )
        }
    }
}

@Composable
private fun IdleStudyCard(
    preferences: AppPreferencesEntity,
    onToggleStrictDefault: (Boolean) -> Unit,
    onStartFocusSession: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.glass,
        border = BorderStroke(1.dp, colors.glassBorder),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(colors.primarySage.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    FocusHarborIcon(
                        key = FocusHarborIcons.POMODORO,
                        contentDescription = null,
                        size = 20.dp,
                        tint = colors.forestText,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.study_timer_card_title),
                        style = typography.h3,
                        color = colors.primaryText,
                    )
                    Text(
                        text = stringResource(
                            R.string.study_config_summary,
                            preferences.pomodoroFocusMinutes,
                            preferences.pomodoroShortBreakMinutes,
                            preferences.pomodoroLongBreakMinutes,
                            preferences.pomodoroLongBreakEvery,
                        ),
                        style = typography.xs,
                        color = colors.secondaryText,
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceVariant,
                border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.6f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FocusHarborIcon(
                        key = FocusHarborIcons.STRICT_FOCUS,
                        contentDescription = null,
                        size = 18.dp,
                        tint = if (preferences.strictFocusDefault) colors.forestText else colors.secondaryText,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.study_strict_default_title),
                            style = typography.sm.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.primaryText,
                        )
                        Text(
                            text = stringResource(R.string.study_strict_default_sub),
                            style = typography.xs,
                            color = colors.secondaryText,
                        )
                    }
                    Switch(
                        checked = preferences.strictFocusDefault,
                        onCheckedChange = onToggleStrictDefault,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.background,
                            checkedTrackColor = colors.forestText,
                        ),
                    )
                }
            }

            Button(
                onClick = onStartFocusSession,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.forestText,
                    contentColor = colors.background,
                ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FocusHarborIcon(
                        key = FocusHarborIcons.PLAY,
                        contentDescription = null,
                        size = 16.dp,
                        tint = colors.background,
                    )
                    Text(
                        text = stringResource(R.string.study_start_focus),
                        style = typography.btn,
                    )
                }
            }

            Text(
                text = stringResource(R.string.study_idle_break_note),
                style = typography.xs,
                color = colors.secondaryText,
            )
        }
    }
}

@Composable
private fun ActiveStudyCard(
    sessionState: StudySessionUiState,
    protectionEnabled: Boolean,
    canUseStrictBypassToday: Boolean,
    onPauseOrBlockedClick: () -> Unit,
    onResume: () -> Unit,
    onCompleteFocusToBreak: () -> Unit,
    onStopUnrestrictedFocusEarly: () -> Unit,
    onRequestStrictBypass: () -> Unit,
    onRequestBreakEarlyExit: (remainingMinutes: Int, scopeDescription: String) -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val isBreak = sessionState.isBreakPhase
    val phaseTitle = when (sessionState.phase) {
        PomodoroPhase.FOCUS -> stringResource(R.string.study_phase_focus)
        PomodoroPhase.SHORT_BREAK -> stringResource(R.string.study_phase_short_break)
        PomodoroPhase.LONG_BREAK -> stringResource(R.string.study_phase_long_break)
        PomodoroPhase.IDLE -> ""
    }
    val progress = if (sessionState.plannedDurationSeconds > 0) {
        (sessionState.elapsedSeconds.toFloat() / sessionState.plannedDurationSeconds.toFloat())
            .coerceIn(0f, 1f)
    } else {
        0f
    }
    val fixedBreakMinutes = if (isBreak) {
        StudyEarlyExitPolicy.remainingBreakMinutes(sessionState.remainingSeconds)
    } else {
        null
    }
    val breakScopeDescription = if (isBreak) {
        stringResource(R.string.study_break_early_exit_scope, phaseTitle)
    } else {
        ""
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.75f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = phaseTitle,
                        style = typography.h3,
                        color = colors.primaryText,
                    )
                    Text(
                        text = stringResource(
                            R.string.study_cycle_label,
                            sessionState.cycleIndex,
                            sessionState.completedFocusCount,
                        ),
                        style = typography.xs,
                        color = colors.secondaryText,
                    )
                }
                if (sessionState.strict) {
                    Text(
                        text = stringResource(R.string.study_strict_badge),
                        style = typography.tinyLabel,
                        color = colors.error,
                    )
                } else if (sessionState.paused) {
                    Text(
                        text = stringResource(R.string.study_paused_badge),
                        style = typography.tinyLabel,
                        color = colors.secondaryText,
                    )
                }
            }

            Text(
                text = formatCountdown(sessionState.remainingSeconds),
                style = typography.heroNumber.copy(fontSize = 42.sp, fontWeight = FontWeight.Bold),
                color = colors.forestText,
            )

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = colors.primarySage,
                trackColor = colors.outline.copy(alpha = 0.35f),
            )

            if (isBreak && sessionState.sessionStrictEnabled) {
                Text(
                    text = stringResource(R.string.study_break_lifted_note),
                    style = typography.xs,
                    color = colors.secondaryText,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        if (sessionState.paused) onResume() else onPauseOrBlockedClick()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (sessionState.paused) R.string.study_resume_btn else R.string.study_pause_btn,
                        ),
                        style = typography.btn,
                        color = if (sessionState.phase == PomodoroPhase.FOCUS && sessionState.strict) {
                            colors.disabled
                        } else {
                            colors.primaryText
                        },
                    )
                }

                if (isBreak && fixedBreakMinutes != null) {
                    Button(
                        onClick = { onRequestBreakEarlyExit(fixedBreakMinutes, breakScopeDescription) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.forestText,
                            contentColor = colors.background,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.study_end_break_early),
                            style = typography.btn,
                        )
                    }
                } else if (sessionState.phase == PomodoroPhase.FOCUS && !sessionState.strict) {
                    OutlinedButton(
                        onClick = onStopUnrestrictedFocusEarly,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.study_stop_focus_early),
                            style = typography.btn,
                            color = colors.error,
                        )
                    }
                }
            }

            if (sessionState.phase == PomodoroPhase.FOCUS && !sessionState.strict) {
                TextButton(
                    onClick = onCompleteFocusToBreak,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(
                        text = stringResource(R.string.study_finish_focus_start_break),
                        color = colors.forestText,
                    )
                }
            }

            if (sessionState.phase == PomodoroPhase.FOCUS && sessionState.strict) {
                Text(
                    text = stringResource(
                        if (canUseStrictBypassToday) R.string.study_strict_bypass_note else R.string.study_strict_bypass_used,
                    ),
                    style = typography.xs,
                    color = colors.secondaryText,
                )
                OutlinedButton(
                    onClick = onRequestStrictBypass,
                    enabled = canUseStrictBypassToday,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.study_strict_bypass_btn),
                        style = typography.btn,
                        color = if (canUseStrictBypassToday) colors.error else colors.disabled,
                    )
                }
            }

            if (isBreak && fixedBreakMinutes != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.study_break_early_exit_cost_note, fixedBreakMinutes),
                    style = typography.xs,
                    color = colors.secondaryText,
                )
                if (!protectionEnabled) {
                    Text(
                        text = stringResource(R.string.study_protection_off_early_exit_note),
                        style = typography.xs,
                        color = colors.error,
                    )
                }
            }
        }
    }
}

private fun formatCountdown(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    return String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
}
