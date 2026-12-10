package com.focusharbor.ui.allowance

import android.app.TimePickerDialog
import android.text.format.DateFormat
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusharbor.R
import com.focusharbor.data.db.entity.PauseLogEntity
import com.focusharbor.data.repository.PauseAllowanceRepository
import com.focusharbor.data.repository.PauseAllowanceSnapshot
import com.focusharbor.ui.theme.FocusHarborIcon
import com.focusharbor.ui.theme.FocusHarborIcons
import com.focusharbor.ui.theme.FocusHarborTheme
import java.text.DateFormat as JavaDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

@Composable
fun PauseAllowanceRouteScreen(
    snapshot: PauseAllowanceSnapshot?,
    protectionEnabled: Boolean,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onStartQuickPause: (Int) -> Unit,
    onEndPause: (Long) -> Unit,
    onSetDailyAllowance: (Int) -> Unit,
    onSetResetTime: (String) -> Unit,
    onClearHistory: () -> Unit,
    onCompleteOff: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val context = LocalContext.current
    var showCustomDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .border(1.dp, colors.outline, RoundedCornerShape(11.dp))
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
            Text(
                text = stringResource(R.string.allowance_screen_title),
                style = typography.h3,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = FocusHarborTheme.metrics.screenHorizontalPadding,
                    end = FocusHarborTheme.metrics.screenHorizontalPadding,
                    bottom = contentPadding.calculateBottomPadding(),
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (snapshot == null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(color = colors.primarySage, strokeWidth = 3.dp)
                        Text(
                            text = stringResource(R.string.allowance_loading),
                            style = typography.sm,
                            color = colors.secondaryText,
                        )
                    }
                }
            } else {
                val activeQuickPause = snapshot.activePauses.firstOrNull {
                    it.sourceAction == PauseAllowanceRepository.SOURCE_PROTECTION_PAUSE
                }
                SummaryCard(
                    snapshot = snapshot,
                    protectionEnabled = protectionEnabled,
                    activeQuickPause = activeQuickPause,
                    onEndPause = onEndPause,
                )
                QuickPauseCard(
                    snapshot = snapshot,
                    protectionEnabled = protectionEnabled,
                    activeQuickPause = activeQuickPause,
                    onStart = onStartQuickPause,
                    onCustom = { showCustomDialog = true },
                )
                ActivePausesCard(
                    snapshot = snapshot,
                    onEndPause = onEndPause,
                )
                AllowanceSettingsCard(
                    snapshot = snapshot,
                    onSetDailyAllowance = onSetDailyAllowance,
                    onSetResetTime = { current ->
                        val parts = current.split(":")
                        val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 0
                        val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
                        TimePickerDialog(
                            context,
                            { _, selectedHour, selectedMinute ->
                                onSetResetTime(String.format(Locale.ROOT, "%02d:%02d", selectedHour, selectedMinute))
                            },
                            hour,
                            minute,
                            DateFormat.is24HourFormat(context),
                        ).show()
                    },
                )
                EmergencyGrantsCard(snapshot = snapshot)
                CompleteOffCard(
                    protectionEnabled = protectionEnabled,
                    onCompleteOff = onCompleteOff,
                )
                PauseHistoryCard(
                    history = snapshot.history,
                    onClear = { showClearDialog = true },
                )
            }
        }
    }

    if (showCustomDialog && snapshot != null) {
        CustomPauseDialog(
            maximumMinutes = (snapshot.availableSecondsToday / 60).coerceAtMost(180),
            onDismiss = { showCustomDialog = false },
            onStart = { minutes ->
                showCustomDialog = false
                onStartQuickPause(minutes)
            },
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.allowance_clear_title)) },
            text = { Text(stringResource(R.string.allowance_clear_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    },
                ) {
                    Text(stringResource(R.string.allowance_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.pin_modal_cancel))
                }
            },
        )
    }
}

@Composable
private fun SummaryCard(
    snapshot: PauseAllowanceSnapshot,
    protectionEnabled: Boolean,
    activeQuickPause: PauseLogEntity?,
    onEndPause: (Long) -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val availableMinutes = snapshot.availableSecondsToday / 60
    val totalMinutes = snapshot.state.remainingSecondsToday.coerceAtLeast(0) / 60
    val resetText = formatReset(snapshot.nextResetAt)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(colors.primarySage.copy(alpha = 0.17f)),
                    contentAlignment = Alignment.Center,
                ) {
                    FocusHarborIcon(
                        key = "pause",
                        contentDescription = null,
                        size = 25.dp,
                        tint = colors.forestText,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.allowance_summary_left, availableMinutes),
                        style = typography.h3.copy(fontSize = 18.sp),
                        color = colors.primaryText,
                    )
                    Text(
                        text = stringResource(R.string.allowance_summary_remaining, totalMinutes),
                        style = typography.xs,
                        color = colors.secondaryText,
                    )
                }
                Text(
                    text = stringResource(R.string.allowance_remaining_badge, snapshot.grantsAvailable),
                    style = typography.tinyLabel.copy(letterSpacing = 0.sp),
                    color = colors.forestText,
                )
            }
            HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
            Text(
                text = stringResource(R.string.allowance_reset_info, resetText),
                style = typography.sm,
                color = colors.secondaryText,
            )
            if (!protectionEnabled) {
                InfoBanner(text = stringResource(R.string.allowance_protection_off_note), isError = false)
            }
            if (activeQuickPause != null) {
                InfoBanner(text = stringResource(R.string.allowance_protection_paused), isError = false)
            }
            if (snapshot.availableSecondsToday < 60 && activeQuickPause == null) {
                InfoBanner(
                    text = stringResource(R.string.allowance_exhausted, resetText),
                    isError = true,
                )
            }
        }
    }
}

@Composable
private fun QuickPauseCard(
    snapshot: PauseAllowanceSnapshot,
    protectionEnabled: Boolean,
    activeQuickPause: PauseLogEntity?,
    onStart: (Int) -> Unit,
    onCustom: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val canStart = protectionEnabled && activeQuickPause == null

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.glass,
        border = BorderStroke(1.dp, colors.glassBorder),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.allowance_quick_pause_title),
                style = typography.h3,
                color = colors.primaryText,
            )
            Text(
                text = stringResource(R.string.allowance_quick_pause_subtitle),
                style = typography.xs,
                color = colors.secondaryText,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(1, 5, 10).forEach { minutes ->
                    val enabled = canStart && snapshot.availableSecondsToday >= minutes * 60
                    OutlinedButton(
                        onClick = { onStart(minutes) },
                        enabled = enabled,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.allowance_minutes_short, minutes),
                            style = typography.btn.copy(fontSize = 12.sp),
                            maxLines = 1,
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = onCustom,
                enabled = canStart && snapshot.availableSecondsToday >= 60,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.allowance_custom))
            }
        }
    }
}

@Composable
private fun ActivePausesCard(
    snapshot: PauseAllowanceSnapshot,
    onEndPause: (Long) -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionTitle(
                title = stringResource(R.string.allowance_active_title),
                subtitle = stringResource(R.string.allowance_actual_usage_note),
            )
            if (snapshot.activePauses.isEmpty()) {
                Text(
                    text = stringResource(R.string.allowance_no_active),
                    style = typography.xs,
                    color = colors.secondaryText,
                )
            } else {
                snapshot.activePauses.forEachIndexed { index, entry ->
                    if (index > 0) HorizontalDivider(color = colors.outline.copy(alpha = 0.45f))
                    ActivePauseRow(
                        entry = entry,
                        snapshot = snapshot,
                        onEnd = { onEndPause(entry.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivePauseRow(
    entry: PauseLogEntity,
    snapshot: PauseAllowanceSnapshot,
    onEnd: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val remainingMs = if (entry.startedBootCount == snapshot.currentBootCount) {
        (entry.startedElapsedRealtimeMs + entry.durationMinutes * 60_000L - snapshot.nowElapsedRealtimeMs).coerceAtLeast(0L)
    } else {
        0L
    }
    val remainingMinutes = ceil(remainingMs / 60_000.0).toInt()
    val label = when (entry.sourceAction) {
        PauseAllowanceRepository.SOURCE_PROTECTION_PAUSE -> stringResource(R.string.allowance_scope_protection)
        PauseAllowanceRepository.SOURCE_APP_BLOCKER -> entry.scopeDescription
        PauseAllowanceRepository.SOURCE_FOCUS_PROFILE -> entry.scopeDescription
        PauseAllowanceRepository.SOURCE_REELS_SHORTS -> entry.scopeDescription
        PauseAllowanceRepository.SOURCE_FOCUS_SESSION_EARLY_EXIT -> entry.scopeDescription
        else -> entry.scopeDescription
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FocusHarborIcon(
            key = "pause",
            contentDescription = null,
            size = 18.dp,
            tint = colors.forestText,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = typography.sm.copy(fontWeight = FontWeight.SemiBold), color = colors.primaryText)
            Text(
                text = stringResource(R.string.allowance_active_remaining, remainingMinutes),
                style = typography.xs,
                color = colors.secondaryText,
            )
        }
        TextButton(onClick = onEnd) {
            Text(stringResource(R.string.allowance_end_now), color = colors.forestText)
        }
    }
}

@Composable
private fun AllowanceSettingsCard(
    snapshot: PauseAllowanceSnapshot,
    onSetDailyAllowance: (Int) -> Unit,
    onSetResetTime: (String) -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle(
                title = stringResource(R.string.allowance_settings_title),
                subtitle = stringResource(R.string.allowance_settings_subtitle),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.allowance_daily_setting_label), style = typography.sm.copy(fontWeight = FontWeight.SemiBold), color = colors.primaryText)
                    Text(
                        stringResource(R.string.allowance_daily_setting_subtitle, snapshot.dailyAllowanceMinutes),
                        style = typography.xs,
                        color = colors.secondaryText,
                    )
                }
                StepperButton(
                    text = "−",
                    enabled = snapshot.dailyAllowanceMinutes > 1,
                    onClick = { onSetDailyAllowance((snapshot.dailyAllowanceMinutes - 5).coerceAtLeast(1)) },
                )
                Text(
                    text = stringResource(R.string.allowance_minutes_short, snapshot.dailyAllowanceMinutes),
                    style = typography.chip,
                    color = colors.primaryText,
                )
                StepperButton(
                    text = "+",
                    enabled = snapshot.dailyAllowanceMinutes < 180,
                    onClick = { onSetDailyAllowance((snapshot.dailyAllowanceMinutes + 5).coerceAtMost(180)) },
                )
            }
            HorizontalDivider(color = colors.outline.copy(alpha = 0.45f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSetResetTime(snapshot.resetTime) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FocusHarborIcon(
                    key = FocusHarborIcons.TIMER,
                    contentDescription = null,
                    size = 20.dp,
                    tint = colors.forestText,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.allowance_reset_time_title), style = typography.sm.copy(fontWeight = FontWeight.SemiBold), color = colors.primaryText)
                    Text(stringResource(R.string.allowance_reset_time_subtitle), style = typography.xs, color = colors.secondaryText)
                }
                Text(
                    text = snapshot.resetTime,
                    style = typography.chip.copy(fontWeight = FontWeight.Bold),
                    color = colors.forestText,
                )
            }
        }
    }
}

@Composable
private fun EmergencyGrantsCard(snapshot: PauseAllowanceSnapshot) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(
                title = stringResource(R.string.allowance_grants_title),
                subtitle = stringResource(R.string.allowance_grants_count, snapshot.grantsAvailable),
            )
            Text(
                text = stringResource(R.string.allowance_grants_subtitle),
                style = typography.xs,
                color = colors.secondaryText,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GrantPill(
                    label = stringResource(if (snapshot.extraGrant1Available) R.string.allowance_grant_one_available else R.string.allowance_grant_one_used),
                    available = snapshot.extraGrant1Available,
                    modifier = Modifier.weight(1f),
                )
                GrantPill(
                    label = stringResource(if (snapshot.extraGrant2Available) R.string.allowance_grant_two_available else R.string.allowance_grant_two_used),
                    available = snapshot.extraGrant2Available,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun CompleteOffCard(
    protectionEnabled: Boolean,
    onCompleteOff: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FocusHarborIcon(
                    key = FocusHarborIcons.PROTECTION_OFF,
                    contentDescription = null,
                    size = 22.dp,
                    tint = colors.error,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.allowance_complete_off_title), style = typography.h3, color = colors.primaryText)
                    Text(stringResource(R.string.allowance_complete_off_subtitle), style = typography.xs, color = colors.secondaryText)
                }
            }
            Button(
                onClick = onCompleteOff,
                enabled = protectionEnabled,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.error,
                    contentColor = Color.White,
                    disabledContainerColor = colors.disabled.copy(alpha = 0.35f),
                    disabledContentColor = colors.secondaryText,
                ),
            ) {
                Text(stringResource(R.string.allowance_complete_off_button), style = typography.btn)
            }
        }
    }
}

@Composable
private fun PauseHistoryCard(
    history: List<PauseLogEntity>,
    onClear: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.allowance_history_title),
                    style = typography.h3,
                    color = colors.primaryText,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onClear, enabled = history.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.allowance_clear),
                        color = if (history.isNotEmpty()) colors.forestText else colors.disabled,
                    )
                }
            }
            if (history.isEmpty()) {
                Text(
                    text = stringResource(R.string.allowance_history_empty),
                    style = typography.xs,
                    color = colors.secondaryText,
                )
            } else {
                history.take(60).forEachIndexed { index, entry ->
                    if (index > 0) HorizontalDivider(color = colors.outline.copy(alpha = 0.4f))
                    HistoryRow(entry)
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(entry: PauseLogEntity) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val timestamp = remember(entry.startedAt) {
        JavaDateFormat.getDateTimeInstance(JavaDateFormat.SHORT, JavaDateFormat.SHORT).format(Date(entry.startedAt))
    }
    val fundingLabel = when (entry.drawnFrom) {
        PauseAllowanceRepository.DRAWN_FROM_EXTRA_GRANT_1 -> stringResource(R.string.allowance_grant_history_one)
        PauseAllowanceRepository.DRAWN_FROM_EXTRA_GRANT_2 -> stringResource(R.string.allowance_grant_history_two)
        else -> stringResource(R.string.allowance_shared_pool)
    }
    val selectedDuration = stringResource(R.string.allowance_minutes_short, entry.durationMinutes)
    val usedSeconds = entry.actualUsedSeconds.coerceAtLeast(0)
    val usedMinutes = usedSeconds / 60
    val remainingSeconds = usedSeconds % 60
    val actualDuration = if (usedMinutes > 0) {
        stringResource(R.string.allowance_used_minutes_seconds, usedMinutes, remainingSeconds)
    } else {
        stringResource(R.string.allowance_used_seconds, remainingSeconds)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = if (entry.sourceAction == PauseAllowanceRepository.SOURCE_PROTECTION_PAUSE) {
                stringResource(R.string.allowance_scope_protection)
            } else {
                entry.scopeDescription
            },
            style = typography.sm.copy(fontWeight = FontWeight.SemiBold),
            color = colors.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(R.string.allowance_history_detail, timestamp, selectedDuration, actualDuration, fundingLabel),
            style = typography.xs,
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun CustomPauseDialog(
    maximumMinutes: Int,
    onDismiss: () -> Unit,
    onStart: (Int) -> Unit,
) {
    val safeMax = maximumMinutes.coerceIn(1, 180)
    var selectedMinutes by remember(safeMax) { mutableIntStateOf(minOf(15, safeMax)) }
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.allowance_custom_title), color = colors.primaryText) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.allowance_custom_subtitle, safeMax),
                    style = typography.xs,
                    color = colors.secondaryText,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StepperButton(
                        text = "−",
                        enabled = selectedMinutes > 1,
                        onClick = { selectedMinutes = (selectedMinutes - 1).coerceAtLeast(1) },
                    )
                    Text(
                        text = stringResource(R.string.allowance_minutes_short, selectedMinutes),
                        style = typography.h3,
                        color = colors.primaryText,
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                    StepperButton(
                        text = "+",
                        enabled = selectedMinutes < safeMax,
                        onClick = { selectedMinutes = (selectedMinutes + 1).coerceAtMost(safeMax) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onStart(selectedMinutes) }) {
                Text(stringResource(R.string.allowance_start_pause), color = colors.forestText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.pin_modal_cancel), color = colors.secondaryText)
            }
        },
    )
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = typography.h3, color = colors.primaryText)
        Text(subtitle, style = typography.xs, color = colors.secondaryText)
    }
}

@Composable
private fun InfoBanner(text: String, isError: Boolean) {
    val colors = FocusHarborTheme.colors
    val color = if (isError) colors.error else colors.info
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FocusHarborIcon(
                key = if (isError) FocusHarborIcons.STATE_WARNING else FocusHarborIcons.HEALTH,
                contentDescription = null,
                size = 16.dp,
                tint = color,
            )
            Text(text, style = FocusHarborTheme.typography.xs, color = colors.primaryText)
        }
    }
}

@Composable
private fun GrantPill(
    label: String,
    available: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = FocusHarborTheme.colors
    val tint = if (available) colors.success else colors.secondaryText
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
    ) {
        Text(
            text = label,
            style = FocusHarborTheme.typography.xs.copy(fontWeight = FontWeight.SemiBold),
            color = tint,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            maxLines = 2,
        )
    }
}

@Composable
private fun StepperButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (enabled) colors.surfaceVariant else colors.surfaceVariant.copy(alpha = 0.45f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = FocusHarborTheme.typography.h3,
            color = if (enabled) colors.primaryText else colors.disabled,
        )
    }
}

private fun formatReset(epochMs: Long): String =
    JavaDateFormat.getTimeInstance(JavaDateFormat.SHORT).format(Date(epochMs))
