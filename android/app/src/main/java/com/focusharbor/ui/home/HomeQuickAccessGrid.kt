package com.focusharbor.ui.home

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusharbor.R
import com.focusharbor.data.repository.AppPreferencesRepository
import com.focusharbor.ui.theme.FocusHarborIcon
import com.focusharbor.ui.theme.FocusHarborIcons
import com.focusharbor.ui.theme.FocusHarborTheme

data class QuickAccessCardSpec(
    val id: String,
    val iconKey: String,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descRes: Int,
)

private val QUICK_ACCESS_SPECS: Map<String, QuickAccessCardSpec> = listOf(
    QuickAccessCardSpec(
        id = "schedule",
        iconKey = FocusHarborIcons.FOCUS_PROFILE,
        titleRes = R.string.qa_schedule_title,
        descRes = R.string.qa_schedule_desc,
    ),
    QuickAccessCardSpec(
        id = "reels",
        iconKey = FocusHarborIcons.REELS_SHORTS,
        titleRes = R.string.qa_reels_title,
        descRes = R.string.qa_reels_desc,
    ),
    QuickAccessCardSpec(
        id = "clock",
        iconKey = FocusHarborIcons.CLOCK,
        titleRes = R.string.qa_clock_title,
        descRes = R.string.qa_clock_desc,
    ),
    QuickAccessCardSpec(
        id = "appblocker",
        iconKey = FocusHarborIcons.APP_BLOCKER,
        titleRes = R.string.qa_appblocker_title,
        descRes = R.string.qa_appblocker_desc,
    ),
    QuickAccessCardSpec(
        id = "calm",
        iconKey = FocusHarborIcons.CALM_SPACE,
        titleRes = R.string.qa_calm_title,
        descRes = R.string.qa_calm_desc,
    ),
    QuickAccessCardSpec(
        id = "tutorial",
        iconKey = FocusHarborIcons.TUTORIAL,
        titleRes = R.string.qa_tutorial_title,
        descRes = R.string.qa_tutorial_desc,
    ),
).associateBy { it.id }

/**
 * Home Quick Access 3x2 glass grid (`02_AppFlow.md` §2e, `03_UI_Spec.md` §7.1, `views1.js` L15–22 & L120–122).
 * Uses `vertical-video` (D-115) for the Reels & Shorts tile and enforces equal card heights per row.
 */
@Composable
fun HomeQuickAccessGrid(
    dashboardCardOrder: String,
    onCustomizeClick: () -> Unit,
    onCardClick: (id: String, title: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    val orderedIds = remember(dashboardCardOrder) {
        val raw = dashboardCardOrder.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        AppPreferencesRepository.normaliseDashboardOrder(raw)
    }
    val rows = remember(orderedIds) {
        orderedIds.mapNotNull { QUICK_ACCESS_SPECS[it] }.chunked(3)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.qa_section_title),
                style = typography.hubCardTitle.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp,
                ),
                color = colors.primaryText,
            )
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .clickable(onClick = onCustomizeClick),
                contentAlignment = Alignment.Center,
            ) {
                FocusHarborIcon(
                    key = FocusHarborIcons.SETTINGS_CUSTOMIZE_HUB,
                    contentDescription = stringResource(R.string.qa_customize),
                    size = 16.dp,
                    tint = colors.secondaryText,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { rowSpecs ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    rowSpecs.forEach { spec ->
                        QuickAccessTile(
                            spec = spec,
                            onClick = onCardClick,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .defaultMinSize(minHeight = 101.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAccessTile(
    spec: QuickAccessCardSpec,
    onClick: (id: String, title: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FocusHarborTheme.colors
    val metrics = FocusHarborTheme.metrics
    val typography = FocusHarborTheme.typography

    val title = stringResource(spec.titleRes)
    val desc = stringResource(spec.descRes)
    var titleLineCount by remember(title) { mutableIntStateOf(1) }
    val shape = RoundedCornerShape(metrics.cardCornerRadius)

    Surface(
        modifier = modifier
            .clip(shape)
            .clickable { onClick(spec.id, title) },
        shape = shape,
        color = colors.glass,
        border = BorderStroke(1.dp, colors.glassBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 8.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.primarySage.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                FocusHarborIcon(
                    key = spec.iconKey,
                    contentDescription = null,
                    size = 17.dp,
                    tint = colors.forestText,
                )
            }

            Text(
                text = title,
                style = typography.focusHubCardTitle.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 15.sp,
                ),
                color = colors.primaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { result ->
                    if (titleLineCount != result.lineCount) {
                        titleLineCount = result.lineCount
                    }
                },
            )

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = desc,
                style = typography.focusHubDesc.copy(
                    fontSize = 11.sp,
                    lineHeight = 13.2.sp,
                ),
                color = colors.secondaryText,
                maxLines = if (titleLineCount >= 2) 1 else 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
