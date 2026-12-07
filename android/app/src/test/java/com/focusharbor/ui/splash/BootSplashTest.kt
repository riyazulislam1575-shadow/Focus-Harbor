package com.focusharbor.ui.splash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BootSplashTest {

    @Test
    fun firstBootAlwaysPlaysStormShelterSceneUnlessReduceMotionIsEnabled() {
        assertEquals(
            BootSplashMode.STORM_SHELTER_SCENE,
            BootSplashRules.resolveMode(
                firstBootDone = false,
                splashAnimationEnabled = false,
                reduceMotionEnabled = false,
            ),
        )
        assertEquals(
            BootSplashMode.STORM_SHELTER_SCENE,
            BootSplashRules.resolveMode(
                firstBootDone = false,
                splashAnimationEnabled = true,
                reduceMotionEnabled = false,
            ),
        )
        assertEquals(
            BootSplashMode.REDUCE_MOTION_LOGO,
            BootSplashRules.resolveMode(
                firstBootDone = false,
                splashAnimationEnabled = true,
                reduceMotionEnabled = true,
            ),
        )
    }

    @Test
    fun subsequentColdStartsFollowSplashAnimationToggleAndReduceMotionOverride() {
        assertEquals(
            BootSplashMode.STORM_SHELTER_SCENE,
            BootSplashRules.resolveMode(
                firstBootDone = true,
                splashAnimationEnabled = true,
                reduceMotionEnabled = false,
            ),
        )
        assertEquals(
            BootSplashMode.LOGO_SWEEP,
            BootSplashRules.resolveMode(
                firstBootDone = true,
                splashAnimationEnabled = false,
                reduceMotionEnabled = false,
            ),
        )
        assertEquals(
            BootSplashMode.REDUCE_MOTION_LOGO,
            BootSplashRules.resolveMode(
                firstBootDone = true,
                splashAnimationEnabled = false,
                reduceMotionEnabled = true,
            ),
        )
    }

    @Test
    fun holdAndFadeTimingsMatchSpecWithinBounds() {
        assertEquals(3_600L, BootSplashRules.holdDurationMillis(BootSplashMode.STORM_SHELTER_SCENE))
        assertEquals(1_300L, BootSplashRules.holdDurationMillis(BootSplashMode.LOGO_SWEEP))
        assertEquals(1_200L, BootSplashRules.holdDurationMillis(BootSplashMode.REDUCE_MOTION_LOGO))

        assertTrue(BootSplashRules.fadeOutDurationMillis(BootSplashMode.STORM_SHELTER_SCENE) <= 300)
        assertTrue(BootSplashRules.fadeOutDurationMillis(BootSplashMode.LOGO_SWEEP) <= 300)
        assertEquals(0, BootSplashRules.fadeOutDurationMillis(BootSplashMode.REDUCE_MOTION_LOGO))
    }

    @Test
    fun stormToShelterTimelineStagesProgressCorrectly() {
        assertEquals(1f, BootSplashRules.doorScaleXAt(0f), 0.001f)
        assertEquals(0.12f, BootSplashRules.doorScaleXAt(2_350f), 0.001f)
        assertEquals(1f, BootSplashRules.doorScaleXAt(2_900f), 0.001f)

        assertEquals(0f, BootSplashRules.windowGlowAlphaAt(2_500f), 0.001f)
        assertEquals(1f, BootSplashRules.windowGlowAlphaAt(3_000f), 0.001f)

        assertEquals(0f, BootSplashRules.calmAlphaAt(2_350f), 0.001f)
        assertEquals(1f, BootSplashRules.calmAlphaAt(3_050f), 0.001f)
    }
}
