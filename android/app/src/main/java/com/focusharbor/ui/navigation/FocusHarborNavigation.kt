package com.focusharbor.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.focusharbor.R
import com.focusharbor.ui.theme.FocusHarborIcon
import com.focusharbor.ui.theme.FocusHarborIcons
import com.focusharbor.ui.theme.FocusHarborTheme

/**
 * Locked 5-tab navigation shell (`02_AppFlow.md` §0, `03_UI_Spec.md` §4 & §5.1).
 * Tab order and names are fixed: Home · Focus · Study · Wave · Settings.
 */
enum class FocusHarborTab(
    val route: String,
    val iconKey: String,
    @param:StringRes val labelRes: Int,
) {
    HOME(
        route = "home",
        iconKey = FocusHarborIcons.NAV_HOME,
        labelRes = R.string.nav_home,
    ),
    FOCUS(
        route = "focus",
        iconKey = FocusHarborIcons.NAV_FOCUS,
        labelRes = R.string.nav_focus,
    ),
    STUDY(
        route = "study",
        iconKey = FocusHarborIcons.NAV_STUDY,
        labelRes = R.string.nav_study,
    ),
    WAVE(
        route = "wave",
        iconKey = FocusHarborIcons.NAV_WAVE,
        labelRes = R.string.nav_wave,
    ),
    SETTINGS(
        route = "settings",
        iconKey = FocusHarborIcons.NAV_SETTINGS,
        labelRes = R.string.nav_settings,
    ),
}

object FocusHarborRoutes {
    const val ROUTE_SETUP = "setup"
    const val ROUTE_HEALTH = "health"
    const val ROUTE_REPORTS = "reports"
    const val ROUTE_REELS = "reels"
    const val ROUTE_APP_BLOCKER = "appblocker"
    const val ROUTE_FOCUS_PROFILE = "focusprofile"
    const val ROUTE_COMMITMENT_SECURITY = "commitment"
    const val ROUTE_CLOCK = "clock"
    const val ROUTE_STUDY_SESSION = "session"
    const val ROUTE_LOCK_SCREEN = "lockscreen"
    const val ROUTE_PAUSE_ALLOWANCE = "pauseallowance"

    private val IMMERSIVE_ROUTES: Set<String> = setOf(
        ROUTE_CLOCK,
        ROUTE_STUDY_SESSION,
        ROUTE_LOCK_SCREEN,
    )

    private val TAB_BY_ROUTE: Map<String, FocusHarborTab> = mapOf(
        FocusHarborTab.HOME.route to FocusHarborTab.HOME,
        FocusHarborTab.FOCUS.route to FocusHarborTab.FOCUS,
        FocusHarborTab.STUDY.route to FocusHarborTab.STUDY,
        FocusHarborTab.WAVE.route to FocusHarborTab.WAVE,
        FocusHarborTab.SETTINGS.route to FocusHarborTab.SETTINGS,
        ROUTE_SETUP to FocusHarborTab.HOME,
        ROUTE_HEALTH to FocusHarborTab.FOCUS,
        ROUTE_REPORTS to FocusHarborTab.HOME,
        ROUTE_REELS to FocusHarborTab.HOME,
        ROUTE_APP_BLOCKER to FocusHarborTab.HOME,
        ROUTE_FOCUS_PROFILE to FocusHarborTab.HOME,
        ROUTE_PAUSE_ALLOWANCE to FocusHarborTab.HOME,
        ROUTE_COMMITMENT_SECURITY to FocusHarborTab.SETTINGS,
    )

    fun tabForRoute(route: String?): FocusHarborTab =
        TAB_BY_ROUTE[route] ?: FocusHarborTab.HOME

    /**
     * Returns `true` when tapping [targetTab] should pop sub-screens (e.g. `ROUTE_REPORTS`,
     * `ROUTE_SETUP`, `ROUTE_HEALTH`) back to [targetTab]'s root instead of running a cross-tab
     * `navigate(..., restoreState = true)` which would keep or restore the child route.
     */
    fun shouldPopCurrentTabToRoot(
        selectedTab: FocusHarborTab,
        currentRoute: String?,
        targetTab: FocusHarborTab,
    ): Boolean = selectedTab == targetTab && currentRoute != targetTab.route

    /**
     * Per `03_UI_Spec.md` §4 and `02_AppFlow.md` §0: the bottom navigation bar hides only
     * on immersive Clock / Study session / Lock My Phone screens or full-screen block overlays.
     */
    fun shouldShowBottomBar(
        route: String?,
        isFullScreenOverlayActive: Boolean = false,
    ): Boolean {
        if (isFullScreenOverlayActive) return false
        if (route != null && route in IMMERSIVE_ROUTES) return false
        return true
    }
}

private val ActivePillShape = RoundedCornerShape(12.dp)
private val ActivePillWidth = 48.dp
private val ActivePillHeight = 30.dp

/**
 * Floating frosted-glass soft-boxy bottom navigation bar (`03_UI_Spec.md` §4, `app.css` L321-326):
 * - Corner radius from `FocusHarborTheme.metrics.bottomNavCornerRadius` (`18.dp`, single swappable token)
 * - No vertical dividers between tabs
 * - 48 x 30 dp pill highlight behind the 22 dp active icon + 10.5 sp bold single-line label
 */
@Composable
fun FocusHarborBottomBar(
    selectedTab: FocusHarborTab,
    onSelectTab: (FocusHarborTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val metrics = FocusHarborTheme.metrics
    val colors = FocusHarborTheme.colors
    val barShape = RoundedCornerShape(metrics.bottomNavCornerRadius)
    val shadowTint = Color(0xFF1E2D23).copy(alpha = if (colors.isDark) 0.34f else 0.16f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                start = metrics.bottomNavHorizontalMargin,
                end = metrics.bottomNavHorizontalMargin,
                bottom = metrics.bottomNavBottomMargin,
            )
            .height(metrics.bottomNavHeight)
            .shadow(
                elevation = metrics.bottomNavShadowElevation,
                shape = barShape,
                ambientColor = shadowTint,
                spotColor = shadowTint,
            )
            .clip(barShape)
            .background(color = colors.glass, shape = barShape)
            .border(width = metrics.bottomNavBorderWidth, color = colors.glassBorder, shape = barShape)
            .testTag("bottom_nav_bar"),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FocusHarborTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab
            val label = stringResource(tab.labelRes)
            val contentTint by animateColorAsState(
                targetValue = if (isSelected) colors.forestText else colors.secondaryText,
                label = "bottom_nav_tint_${tab.route}",
            )
            val pillBackground by animateColorAsState(
                targetValue = if (isSelected) {
                    colors.primarySage.copy(alpha = 0.26f)
                } else {
                    Color.Transparent
                },
                label = "bottom_nav_pill_${tab.route}",
            )
            val interactionSource = remember(tab.route) { MutableInteractionSource() }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .semantics { selected = isSelected }
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelectTab(tab) },
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = ActivePillWidth, height = ActivePillHeight)
                        .clip(ActivePillShape)
                        .background(pillBackground),
                    contentAlignment = Alignment.Center,
                ) {
                    FocusHarborIcon(
                        key = tab.iconKey,
                        contentDescription = null,
                        size = 22.dp,
                        tint = contentTint,
                    )
                }
                Text(
                    text = label,
                    style = FocusHarborTheme.typography.tab,
                    color = contentTint,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
