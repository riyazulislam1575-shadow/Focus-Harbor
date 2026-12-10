package com.focusharbor.ui.allowance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Surface
import androidx.compose.ui.res.stringResource
import com.focusharbor.R
import com.focusharbor.data.repository.AllowanceFundingSource
import com.focusharbor.data.repository.PauseAllowanceRepository
import com.focusharbor.data.repository.PauseAllowanceSnapshot
import com.focusharbor.ui.theme.FocusHarborTheme
import java.text.DateFormat
import java.util.Date
import kotlin.math.min

/** Shared request context for Temporary Unlocks, temporary bypasses, and the fixed Study break draw. */
data class AllowanceRequestUiModel(
    val sourceAction: String,
    val scopeDescription: String,
    val targetPackageName: String? = null,
    val targetId: String? = null,
    val fixedMinutes: Int? = null,
    val expectedStudyBreakSegmentRowId: Long? = null,
) {
    companion object {
        fun focusProfile(profileId: String, profileName: String): AllowanceRequestUiModel? =
            if (profileId.isBlank() || profileName.isBlank()) null else AllowanceRequestUiModel(
                sourceAction = PauseAllowanceRepository.SOURCE_FOCUS_PROFILE,
                scopeDescription = profileName,
                targetId = profileId,
            )

        fun reelsShorts(scopeDescription: String): AllowanceRequestUiModel? =
            if (scopeDescription.isBlank()) null else AllowanceRequestUiModel(
                sourceAction = PauseAllowanceRepository.SOURCE_REELS_SHORTS,
                scopeDescription = scopeDescription,
            )

        /** Fixed-duration request used by the running Study break early-exit affordance. */
        fun studyBreakEarlyExit(
            remainingMinutes: Int,
            expectedSegmentRowId: Long?,
            scopeDescription: String = "Study break",
        ): AllowanceRequestUiModel? =
            if (remainingMinutes !in 1..180 || expectedSegmentRowId == null || scopeDescription.isBlank()) {
                null
            } else {
                AllowanceRequestUiModel(
                    sourceAction = PauseAllowanceRepository.SOURCE_FOCUS_SESSION_EARLY_EXIT,
                    scopeDescription = scopeDescription,
                    fixedMinutes = remainingMinutes,
                    expectedStudyBreakSegmentRowId = expectedSegmentRowId,
                )
            }
    }
}

@Composable
fun AllowanceRequestDialog(
    request: AllowanceRequestUiModel,
    snapshot: PauseAllowanceSnapshot?,
    onDismiss: () -> Unit,
    onContinue: (minutes: Int, funding: AllowanceFundingSource) -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val poolMinutes = (snapshot?.availableSecondsToday ?: 0) / 60
    val grantAvailable = (snapshot?.grantsAvailable ?: 0) > 0
    val fixedMinutes = request.fixedMinutes
    var useCustom by remember(request) { mutableStateOf(false) }
    var funding by remember(request) {
        mutableStateOf(AllowanceFundingSource.SHARED_POOL)
    }
    var selectedMinutes by remember(request, poolMinutes, grantAvailable) {
        mutableIntStateOf(
            fixedMinutes ?: when {
                poolMinutes >= 5 -> 5
                poolMinutes >= 1 -> 1
                grantAvailable -> 10
                else -> 1
            },
        )
    }
    val resetLabel = snapshot?.nextResetAt?.let { DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(it)) }
        ?: snapshot?.resetTime.orEmpty()
    val grantCap = 10
    val currentMaximum = if (funding == AllowanceFundingSource.EXTRA_GRANT) {
        grantCap
    } else {
        min(180, poolMinutes)
    }
    val poolValid = fixedMinutes?.let { snapshot?.availableSecondsToday?.let { seconds -> seconds >= it * 60 } == true }
        ?: (funding == AllowanceFundingSource.EXTRA_GRANT ||
            ((snapshot?.availableSecondsToday ?: 0) >= selectedMinutes * 60))
    val grantValid = grantAvailable && selectedMinutes in 1..grantCap
    val validPayment = when (funding) {
        AllowanceFundingSource.SHARED_POOL -> poolValid && selectedMinutes in 1..180
        AllowanceFundingSource.EXTRA_GRANT -> grantValid && (fixedMinutes == null || fixedMinutes <= grantCap)
    }
    val anyFundingAvailable = if (fixedMinutes != null) {
        poolValid || (grantAvailable && fixedMinutes in 1..grantCap)
    } else {
        poolMinutes > 0 || grantAvailable
    }
    val isBypass = request.sourceAction == PauseAllowanceRepository.SOURCE_FOCUS_PROFILE ||
        request.sourceAction == PauseAllowanceRepository.SOURCE_REELS_SHORTS

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when {
                    fixedMinutes != null -> stringResource(R.string.allowance_break_exit_title)
                    isBypass -> stringResource(R.string.allowance_bypass_title)
                    else -> stringResource(R.string.allowance_request_title)
                },
                color = colors.primaryText,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = when {
                        fixedMinutes != null -> stringResource(R.string.allowance_break_remaining, fixedMinutes)
                        isBypass -> stringResource(R.string.allowance_bypass_scope, request.scopeDescription)
                        else -> stringResource(R.string.allowance_request_scope, request.scopeDescription)
                    },
                    style = typography.sm,
                    color = colors.secondaryText,
                )
                if (fixedMinutes != null) {
                    Text(
                        text = stringResource(R.string.allowance_break_draw_once),
                        style = typography.xs,
                        color = colors.secondaryText,
                    )
                }
                Text(
                    text = stringResource(R.string.allowance_request_pool_left, poolMinutes),
                    style = typography.xs.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.forestText,
                )

                if (fixedMinutes == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(1, 5, 10).forEach { minutes ->
                            val enabled = when (funding) {
                                AllowanceFundingSource.SHARED_POOL -> snapshot?.availableSecondsToday?.let { it >= minutes * 60 } == true
                                AllowanceFundingSource.EXTRA_GRANT -> grantAvailable
                            }
                            OutlinedButton(
                                onClick = {
                                    useCustom = false
                                    selectedMinutes = minutes
                                },
                                enabled = enabled,
                                modifier = Modifier.weight(1f),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp, vertical = 8.dp),
                                border = if (selectedMinutes == minutes && !useCustom) {
                                    BorderStroke(1.5.dp, colors.primarySage)
                                } else {
                                    null
                                },
                            ) {
                                Text(
                                    text = stringResource(R.string.allowance_minutes_short, minutes),
                                    style = typography.chip.copy(fontSize = 11.sp),
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            useCustom = true
                            val max = currentMaximum.coerceAtLeast(1)
                            selectedMinutes = selectedMinutes.coerceIn(1, max)
                        },
                        enabled = currentMaximum >= 1,
                        modifier = Modifier.fillMaxWidth(),
                        border = if (useCustom) BorderStroke(1.5.dp, colors.primarySage) else null,
                    ) {
                        Text(stringResource(R.string.allowance_custom))
                    }
                    if (useCustom && currentMaximum >= 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.allowance_custom_maximum, currentMaximum),
                                style = typography.xs,
                                color = colors.secondaryText,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RequestStepperButton(
                                    label = "−",
                                    enabled = selectedMinutes > 1,
                                    onClick = { selectedMinutes = (selectedMinutes - 1).coerceAtLeast(1) },
                                )
                                Text(
                                    text = stringResource(R.string.allowance_minutes_short, selectedMinutes),
                                    style = typography.chip,
                                    color = colors.primaryText,
                                )
                                RequestStepperButton(
                                    label = "+",
                                    enabled = selectedMinutes < currentMaximum,
                                    onClick = { selectedMinutes = (selectedMinutes + 1).coerceAtMost(currentMaximum) },
                                )
                            }
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = if (funding == AllowanceFundingSource.EXTRA_GRANT) colors.primarySage.copy(alpha = 0.12f) else colors.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (funding == AllowanceFundingSource.EXTRA_GRANT) colors.primarySage else colors.outline.copy(alpha = 0.6f),
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.allowance_grant_row, snapshot?.grantsAvailable ?: 0),
                                style = typography.xs.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.primaryText,
                            )
                        }
                        Button(
                            onClick = {
                                funding = AllowanceFundingSource.EXTRA_GRANT
                                useCustom = false
                                selectedMinutes = if (fixedMinutes != null) fixedMinutes else 10
                            },
                            enabled = grantAvailable && (fixedMinutes == null || fixedMinutes in 1..grantCap),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (funding == AllowanceFundingSource.EXTRA_GRANT) colors.primarySage else colors.surface,
                                contentColor = if (funding == AllowanceFundingSource.EXTRA_GRANT) colors.background else colors.primaryText,
                            ),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(stringResource(R.string.allowance_use_grant), style = typography.xs.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }

                if (!anyFundingAvailable) {
                    Text(
                        text = if (fixedMinutes != null) {
                            stringResource(R.string.allowance_break_exit_exhausted, resetLabel)
                        } else {
                            stringResource(R.string.allowance_request_exhausted, resetLabel)
                        },
                        style = typography.xs,
                        color = colors.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onContinue(selectedMinutes, funding) },
                enabled = validPayment,
            ) {
                val confirmLabel = when {
                    fixedMinutes != null && funding == AllowanceFundingSource.EXTRA_GRANT ->
                        stringResource(R.string.allowance_use_grant)
                    fixedMinutes != null -> stringResource(R.string.allowance_break_use_pool, fixedMinutes)
                    else -> stringResource(R.string.setup_continue)
                }
                Text(confirmLabel, color = if (validPayment) colors.forestText else colors.disabled)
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
private fun RequestStepperButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    Surface(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = colors.surfaceVariant,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.6f)),
    ) {
        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
            Text(label, color = if (enabled) colors.primaryText else colors.disabled, fontWeight = FontWeight.Bold)
        }
    }
}
