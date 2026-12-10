package com.focusharbor.ui.navigation

import androidx.compose.ui.unit.dp
import com.focusharbor.R
import com.focusharbor.ui.theme.FocusHarborIcons
import com.focusharbor.ui.theme.FocusHarborMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BottomNavTest {

    @Test
    fun tabsFollowExactLockedOrderIconsAndStringResources() {
        val tabs = FocusHarborTab.entries
        assertEquals(5, tabs.size)
        assertEquals(
            listOf("home", "focus", "study", "wave", "settings"),
            tabs.map { it.route },
        )
        assertEquals(
            listOf(
                FocusHarborIcons.NAV_HOME,
                FocusHarborIcons.NAV_FOCUS,
                FocusHarborIcons.NAV_STUDY,
                FocusHarborIcons.NAV_WAVE,
                FocusHarborIcons.NAV_SETTINGS,
            ),
            tabs.map { it.iconKey },
        )
        assertEquals(
            listOf(
                R.string.nav_home,
                R.string.nav_focus,
                R.string.nav_study,
                R.string.nav_wave,
                R.string.nav_settings,
            ),
            tabs.map { it.labelRes },
        )

        val bundledKeys = FocusHarborIcons.allKeys()
        tabs.forEach { tab ->
            assertTrue("Missing bottom nav glyph ${tab.iconKey}", tab.iconKey in bundledKeys)
        }
    }

    @Test
    fun bottomBarHidesOnlyOnImmersiveScreensAndFullScreenOverlays() {
        FocusHarborTab.entries.forEach { tab ->
            assertTrue(
                "Bottom bar must show on ${tab.route}",
                FocusHarborRoutes.shouldShowBottomBar(tab.route, isFullScreenOverlayActive = false),
            )
            assertFalse(
                "Bottom bar must hide under full-screen overlay on ${tab.route}",
                FocusHarborRoutes.shouldShowBottomBar(tab.route, isFullScreenOverlayActive = true),
            )
            assertEquals(tab, FocusHarborRoutes.tabForRoute(tab.route))
        }

        assertTrue(FocusHarborRoutes.shouldShowBottomBar(FocusHarborRoutes.ROUTE_SETUP))
        assertEquals(FocusHarborTab.HOME, FocusHarborRoutes.tabForRoute(FocusHarborRoutes.ROUTE_SETUP))

        assertTrue(FocusHarborRoutes.shouldShowBottomBar(FocusHarborRoutes.ROUTE_HEALTH))
        assertEquals(FocusHarborTab.FOCUS, FocusHarborRoutes.tabForRoute(FocusHarborRoutes.ROUTE_HEALTH))

        assertTrue(FocusHarborRoutes.shouldShowBottomBar(FocusHarborRoutes.ROUTE_REPORTS))
        assertEquals(FocusHarborTab.HOME, FocusHarborRoutes.tabForRoute(FocusHarborRoutes.ROUTE_REPORTS))

        assertTrue(FocusHarborRoutes.shouldShowBottomBar(FocusHarborRoutes.ROUTE_REELS))
        assertEquals(FocusHarborTab.HOME, FocusHarborRoutes.tabForRoute(FocusHarborRoutes.ROUTE_REELS))

        assertTrue(FocusHarborRoutes.shouldShowBottomBar(FocusHarborRoutes.ROUTE_APP_BLOCKER))
        assertEquals(FocusHarborTab.HOME, FocusHarborRoutes.tabForRoute(FocusHarborRoutes.ROUTE_APP_BLOCKER))

        assertTrue(FocusHarborRoutes.shouldShowBottomBar(FocusHarborRoutes.ROUTE_FOCUS_PROFILE))
        assertEquals(FocusHarborTab.HOME, FocusHarborRoutes.tabForRoute(FocusHarborRoutes.ROUTE_FOCUS_PROFILE))

        assertTrue(FocusHarborRoutes.shouldShowBottomBar(FocusHarborRoutes.ROUTE_COMMITMENT_SECURITY))
        assertFalse(
            FocusHarborRoutes.shouldShowBottomBar(
                FocusHarborRoutes.ROUTE_COMMITMENT_SECURITY,
                isFullScreenOverlayActive = true,
            ),
        )
        assertEquals(FocusHarborTab.SETTINGS, FocusHarborRoutes.tabForRoute(FocusHarborRoutes.ROUTE_COMMITMENT_SECURITY))

        assertFalse(FocusHarborRoutes.shouldShowBottomBar(FocusHarborRoutes.ROUTE_CLOCK))
        assertFalse(FocusHarborRoutes.shouldShowBottomBar(FocusHarborRoutes.ROUTE_STUDY_SESSION))
        assertFalse(FocusHarborRoutes.shouldShowBottomBar(FocusHarborRoutes.ROUTE_LOCK_SCREEN))
    }

    @Test
    fun bottomBarMetricsUseSingleCornerRadiusAndDedicatedFrostedTokens() {
        val metrics = FocusHarborMetrics()
        assertEquals(18.dp, metrics.bottomNavCornerRadius)
        assertEquals(66.dp, metrics.bottomNavHeight)
        assertEquals(14.dp, metrics.bottomNavHorizontalMargin)
        assertEquals(20.dp, metrics.bottomNavBottomMargin)
        assertEquals(22.dp, metrics.bottomNavBlurRadius)
        assertEquals(1.5f, metrics.bottomNavSaturation, 0.001f)
        assertEquals(18.dp, metrics.glassBlurRadius)
        assertEquals(1.3f, metrics.glassSaturation, 0.001f)
    }

    @Test
    fun tappingSelectedTabFromSubScreenPopsBackToTabRoot() {
        // On Reports (Home tab selected), tapping Home pops back to Home root
        assertTrue(
            FocusHarborRoutes.shouldPopCurrentTabToRoot(
                selectedTab = FocusHarborTab.HOME,
                currentRoute = FocusHarborRoutes.ROUTE_REPORTS,
                targetTab = FocusHarborTab.HOME,
            ),
        )
        // On Home root, tapping Home does not pop
        assertFalse(
            FocusHarborRoutes.shouldPopCurrentTabToRoot(
                selectedTab = FocusHarborTab.HOME,
                currentRoute = FocusHarborTab.HOME.route,
                targetTab = FocusHarborTab.HOME,
            ),
        )
        // On Reports, tapping another tab uses normal tab navigation
        assertFalse(
            FocusHarborRoutes.shouldPopCurrentTabToRoot(
                selectedTab = FocusHarborTab.HOME,
                currentRoute = FocusHarborRoutes.ROUTE_REPORTS,
                targetTab = FocusHarborTab.FOCUS,
            ),
        )
        // On Protection Health (Focus tab selected), tapping Focus pops back to Focus root
        assertTrue(
            FocusHarborRoutes.shouldPopCurrentTabToRoot(
                selectedTab = FocusHarborTab.FOCUS,
                currentRoute = FocusHarborRoutes.ROUTE_HEALTH,
                targetTab = FocusHarborTab.FOCUS,
            ),
        )
    }
}
