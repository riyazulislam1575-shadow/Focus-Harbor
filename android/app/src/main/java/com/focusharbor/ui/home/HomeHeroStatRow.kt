package com.focusharbor.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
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
import com.focusharbor.platform.HomeUsageSummary
import com.focusharbor.platform.UsageStatsReader
import com.focusharbor.ui.theme.FocusHarborIcon
import com.focusharbor.ui.theme.FocusHarborIcons
import com.focusharbor.ui.theme.FocusHarborTheme
import kotlin.math.abs

/**
 * Home Hero Stat Row (`views1.js` L93–101, `app.css` L255–257 & L282–292):
 * - Equal two-column layout (`weight(1f)` / `weight(1f)`):
 *   - Left box: Screen time — real today figure + day-over-day trend pill when Usage Access is
 *     granted, or the inline `"Enable Usage Access to see this ›"` prompt when not.
 *   - Right box: Time saved today.
 */
@Composable
fun HomeHeroStatRow(
    summary: HomeUsageSummary,
    onRequestUsageAccess: () -> Unit,
    onOpenReports: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FocusHarborTheme.colors
    val metrics = FocusHarborTheme.metrics
    val typography = FocusHarborTheme.typography
    val shape = RoundedCornerShape(metrics.cardCornerRadius)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onOpenReports),
        shape = shape,
        color = colors.glass,
        border = BorderStroke(1.dp, colors.glassBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 76.dp)
                .height(IntrinsicSize.Min)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.hero_screen_time).uppercase(),
                    style = typography.tinyLabel,
                    color = colors.secondaryText,
                )
                if (!summary.usageAccessGranted) {
                    Text(
                        text = stringResource(R.string.hero_enable_usage_access),
                        style = typography.sm.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 15.5.sp,
                        ),
                        color = colors.forestText,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onRequestUsageAccess)
                            .padding(vertical = 2.dp),
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = UsageStatsReader.formatHoursMinutes(summary.todayScreenTimeSeconds),
                            style = typography.h1.copy(
                                fontFamily = typography.numericFamily,
                                fontSize = 23.sp,
                                lineHeight = 25.3.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = colors.primaryText,
                            maxLines = 1,
                            softWrap = false,
                        )
                        val trend = summary.trendPercent
                        if (!summary.isFirstRun && trend != null) {
                            val improved = trend >= 0
                            val pillColor = if (improved) colors.success else colors.error
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(pillColor.copy(alpha = 0.16f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                FocusHarborIcon(
                                    key = if (improved) {
                                        FocusHarborIcons.TRENDING_DOWN
                                    } else {
                                        FocusHarborIcons.TRENDING_UP
                                    },
                                    contentDescription = null,
                                    size = 11.dp,
                                    tint = pillColor,
                                )
                                Text(
                                    text = formatTrendPillLabel(trend),
                                    style = typography.tinyLabel.copy(
                                        fontFamily = typography.numericFamily,
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp,
                                        letterSpacing = (-0.2).sp,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = pillColor,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }

                    when {
                        summary.isFirstRun -> Text(
                            text = stringResource(R.string.hero_first_day),
                            style = typography.xs.copy(
                                fontSize = 11.sp,
                                lineHeight = 13.75.sp,
                            ),
                            color = colors.secondaryText,
                        )
                        summary.trendPercent == null -> Text(
                            text = stringResource(R.string.hero_no_usage_yesterday),
                            style = typography.sm.copy(fontSize = 12.sp),
                            color = colors.secondaryText,
                        )
                        else -> Text(
                            text = stringResource(R.string.hero_vs_yesterday),
                            style = typography.sm.copy(fontSize = 12.sp),
                            color = colors.secondaryText,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(colors.outline.copy(alpha = 0.8f)),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.hero_time_saved).uppercase(),
                    style = typography.tinyLabel,
                    color = colors.secondaryText,
                )
                Text(
                    text = UsageStatsReader.formatHoursMinutes(summary.timeSavedTodaySeconds),
                    style = typography.h1.copy(
                        fontFamily = typography.numericFamily,
                        fontSize = 23.sp,
                        lineHeight = 25.3.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = colors.primaryText,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = stringResource(R.string.hero_today),
                    style = typography.sm.copy(fontSize = 12.sp),
                    color = colors.secondaryText,
                )
            }
        }
    }
}

/**
 * Plain-language rationale shown before launching Android's Usage Access settings (`02_AppFlow.md` §1, §2h).
 */
@Composable
fun UsageAccessRationaleDialog(
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedSurface,
        titleContentColor = colors.primaryText,
        textContentColor = colors.secondaryText,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = stringResource(R.string.usage_dialog_title),
                style = typography.h3,
                color = colors.primaryText,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.usage_dialog_body),
                    style = typography.sm,
                    color = colors.secondaryText,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryForest,
                    contentColor = androidx.compose.ui.graphics.Color.White,
                ),
            ) {
                Text(
                    text = stringResource(R.string.setup_open_settings),
                    style = typography.btn,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    style = typography.btn,
                    color = colors.secondaryText,
                )
            }
        },
    )
}

internal fun formatTrendPillLabel(trendPercent: Int): String = "${abs(trendPercent)}%"

