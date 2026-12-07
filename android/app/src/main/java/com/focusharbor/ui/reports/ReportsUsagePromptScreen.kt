package com.focusharbor.ui.reports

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusharbor.R
import com.focusharbor.platform.DailyUsageBreakdown
import com.focusharbor.platform.HomeUsageSummary
import com.focusharbor.platform.UsageStatsReader
import com.focusharbor.ui.theme.FocusHarborIcon
import com.focusharbor.ui.theme.FocusHarborIcons
import com.focusharbor.ui.theme.FocusHarborTheme
import kotlin.math.abs

/**
 * Productivity Overview / Reports entry route (`ROUTE_REPORTS`, `02_AppFlow.md` §2h & §13)
 * handling Task 1.8a's Usage Access gating for Screen Time and Daily App Usage before Task 4.1
 * wires full charts and Pomodoro/Study/Block logs.
 */
@Composable
fun ReportsRouteScreen(
    summary: HomeUsageSummary,
    breakdown: DailyUsageBreakdown,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onRequestUsageAccess: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val metrics = FocusHarborTheme.metrics
    val typography = FocusHarborTheme.typography
    val cardShape = RoundedCornerShape(metrics.cardCornerRadius)

    Column(
        modifier = Modifier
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
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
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

            Text(
                text = stringResource(R.string.reports_title),
                style = typography.h3,
                color = colors.primaryText,
            )

            Spacer(modifier = Modifier.size(34.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = cardShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.hero_screen_time).uppercase(),
                            style = typography.tinyLabel,
                            color = colors.secondaryText,
                        )
                        if (!summary.usageAccessGranted) {
                            Text(
                                text = stringResource(R.string.hero_enable_usage_access),
                                style = typography.sm.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.forestText,
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onRequestUsageAccess),
                            )
                        } else {
                            Text(
                                text = UsageStatsReader.formatHoursMinutes(summary.todayScreenTimeSeconds),
                                style = typography.h1.copy(
                                    fontFamily = typography.numericFamily,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = colors.primaryText,
                            )
                            val trend = summary.trendPercent
                            val trendText = when {
                                summary.isFirstRun -> stringResource(R.string.hero_first_day)
                                trend != null -> {
                                    val arrow = if (trend >= 0) "▼" else "▲"
                                    "$arrow ${abs(trend)}% ${stringResource(R.string.hero_vs_yesterday)}"
                                }
                                else -> stringResource(R.string.hero_today)
                            }
                            val trendColor = when {
                                trend == null -> colors.secondaryText
                                trend >= 0 -> colors.success
                                else -> colors.error
                            }
                            Text(
                                text = trendText,
                                style = typography.xs,
                                color = trendColor,
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = cardShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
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
                                fontFeatureSettings = "tnum",
                            ),
                            color = colors.primaryText,
                        )
                        Text(
                            text = stringResource(R.string.hero_today),
                            style = typography.xs,
                            color = colors.secondaryText,
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.reports_daily_app_usage),
                style = typography.sm.copy(fontWeight = FontWeight.Bold),
                color = colors.secondaryText,
                modifier = Modifier.padding(top = 4.dp),
            )

            if (!breakdown.usageAccessGranted) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.hero_enable_usage_access),
                            style = typography.h3.copy(fontSize = 15.sp),
                            color = colors.primaryText,
                        )
                        Text(
                            text = stringResource(R.string.usage_dialog_body),
                            style = typography.sm,
                            color = colors.secondaryText,
                        )
                        Button(
                            onClick = onRequestUsageAccess,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primaryForest,
                                contentColor = Color.White,
                            ),
                        ) {
                            Text(
                                text = stringResource(R.string.setup_open_settings),
                                style = typography.btn,
                            )
                        }
                    }
                }
            } else if (breakdown.topApps.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FocusHarborIcon(
                            key = FocusHarborIcons.REPORTS,
                            contentDescription = null,
                            size = 26.dp,
                            tint = colors.secondaryText,
                        )
                        Text(
                            text = stringResource(R.string.reports_empty_period),
                            style = typography.sm,
                            color = colors.secondaryText,
                        )
                    }
                }
            } else {
                val maxSeconds = breakdown.topApps.maxOf { it.foregroundSeconds }.coerceAtLeast(1L)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        breakdown.topApps.forEach { app ->
                            val fraction = (app.foregroundSeconds.toFloat() / maxSeconds.toFloat())
                                .coerceIn(0.04f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = app.appLabel,
                                        style = typography.sm.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = UsageStatsReader.formatHoursMinutes(app.foregroundSeconds),
                                        style = typography.xs.copy(
                                            fontFamily = typography.numericFamily,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = colors.secondaryText,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(colors.outline.copy(alpha = 0.5f)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fraction)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(colors.primaryForest),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
