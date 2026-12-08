package com.focusharbor.ui.reels

import com.focusharbor.data.repository.PrototypeDefaults
import com.focusharbor.data.repository.ReelsShortsToggles
import com.focusharbor.service.accessibility.AccessibilitySurfaceDetector
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReelsShortsUiModelTest {

    @Test
    fun buildsAllFiveGroupsInFixedOrderWithMandatoryAndDefaultOptionalStates() {
        val installed = setOf(
            AccessibilitySurfaceDetector.PACKAGE_YOUTUBE,
            AccessibilitySurfaceDetector.PACKAGE_FACEBOOK_LITE,
            AccessibilitySurfaceDetector.PACKAGE_FACEBOOK,
            AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM,
            AccessibilitySurfaceDetector.TIKTOK_PACKAGES.first(),
        )
        val defaultJson = PrototypeDefaults.json.encodeToString(PrototypeDefaults.defaultReelsShortsToggles())

        val groups = ReelsShortsUiBuilder.buildGroupsFromJson(
            reelsShortsTogglesJson = defaultJson,
            installedPackages = installed,
        )

        // Fixed order regardless of installed Set iteration order
        assertEquals(
            listOf(
                ReelsGroupId.FACEBOOK,
                ReelsGroupId.FACEBOOK_LITE,
                ReelsGroupId.INSTAGRAM,
                ReelsGroupId.YOUTUBE,
                ReelsGroupId.TIKTOK,
            ),
            groups.map { it.group },
        )

        // Facebook: short mandatory ON, full OFF, stories OFF
        val fbRows = groups[0].rows
        assertEquals(
            listOf(
                ReelsSurfaceRowUi(ReelsSurfaceRowKey.FB_SHORT, isMandatory = true, enabled = true),
                ReelsSurfaceRowUi(ReelsSurfaceRowKey.FB_FULL, isMandatory = false, enabled = false),
                ReelsSurfaceRowUi(ReelsSurfaceRowKey.FB_STORIES, isMandatory = false, enabled = false),
            ),
            fbRows,
        )

        // Facebook Lite: short mandatory ON, full OFF, NO Stories row
        val fblRows = groups[1].rows
        assertEquals(
            listOf(
                ReelsSurfaceRowUi(ReelsSurfaceRowKey.FBL_SHORT, isMandatory = true, enabled = true),
                ReelsSurfaceRowUi(ReelsSurfaceRowKey.FBL_FULL, isMandatory = false, enabled = false),
            ),
            fblRows,
        )
        assertFalse(fblRows.any { it.rowKey.key == "fbl_stories" })

        // Instagram: Reels mandatory ON, Stories optional OFF
        val igRows = groups[2].rows
        assertEquals(
            listOf(
                ReelsSurfaceRowUi(ReelsSurfaceRowKey.IG_REELS, isMandatory = true, enabled = true),
                ReelsSurfaceRowUi(ReelsSurfaceRowKey.IG_STORIES, isMandatory = false, enabled = false),
            ),
            igRows,
        )

        // YouTube: Shorts mandatory ON ("Always"), Comments off optional OFF
        val ytRows = groups[3].rows
        assertEquals(
            listOf(
                ReelsSurfaceRowUi(ReelsSurfaceRowKey.YT_SHORTS, isMandatory = true, enabled = true),
                ReelsSurfaceRowUi(ReelsSurfaceRowKey.YT_COMMENTS, isMandatory = false, enabled = false),
            ),
            ytRows,
        )

        // TikTok: whole app optional switch ON by default
        val ttRows = groups[4].rows
        assertEquals(
            listOf(
                ReelsSurfaceRowUi(ReelsSurfaceRowKey.TIKTOK_FULL, isMandatory = false, enabled = true),
            ),
            ttRows,
        )
    }

    @Test
    fun hidesUninstalledPlatformsAndRecognisesAllTikTokRegionalPackages() {
        val installedSubset = setOf(
            AccessibilitySurfaceDetector.PACKAGE_FACEBOOK_LITE,
            "com.ss.android.ugc.trill",
        )

        val groups = ReelsShortsUiBuilder.buildGroupsFromJson(
            reelsShortsTogglesJson = null,
            installedPackages = installedSubset,
        )

        assertEquals(
            listOf(ReelsGroupId.FACEBOOK_LITE, ReelsGroupId.TIKTOK),
            groups.map { it.group },
        )

        val installedGoVariant = setOf("com.zhiliaoapp.musically.go")
        val goGroups = ReelsShortsUiBuilder.buildGroupsFromJson(
            reelsShortsTogglesJson = null,
            installedPackages = installedGoVariant,
        )
        assertEquals(listOf(ReelsGroupId.TIKTOK), goGroups.map { it.group })
    }

    @Test
    fun respectsPersistedOptionalToggleValuesAndKeepsMandatoryRowsAlwaysOn() {
        val customToggles = ReelsShortsToggles(
            ig_reels = false, // Even if stale/corrupted false, UI mandatory row renders Always ON
            yt_shorts = false,
            fb_short = false,
            fbl_short = false,
            fb_full = true,
            fb_stories = true,
            fbl_full = true,
            ig_stories = true,
            yt_comments = true,
            tiktok_full = false,
        )
        val installed = InstalledPackageChecker.ALL_REELS_PACKAGES

        val groups = ReelsShortsUiBuilder.buildGroups(
            toggles = customToggles,
            installedPackages = installed,
        )

        val allRows = groups.flatMap { it.rows }.associateBy { it.rowKey }
        assertTrue(allRows.getValue(ReelsSurfaceRowKey.FB_SHORT).enabled)
        assertTrue(allRows.getValue(ReelsSurfaceRowKey.FBL_SHORT).enabled)
        assertTrue(allRows.getValue(ReelsSurfaceRowKey.IG_REELS).enabled)
        assertTrue(allRows.getValue(ReelsSurfaceRowKey.YT_SHORTS).enabled)

        assertTrue(allRows.getValue(ReelsSurfaceRowKey.FB_FULL).enabled)
        assertTrue(allRows.getValue(ReelsSurfaceRowKey.FB_STORIES).enabled)
        assertTrue(allRows.getValue(ReelsSurfaceRowKey.FBL_FULL).enabled)
        assertTrue(allRows.getValue(ReelsSurfaceRowKey.IG_STORIES).enabled)
        assertTrue(allRows.getValue(ReelsSurfaceRowKey.YT_COMMENTS).enabled)
        assertFalse(allRows.getValue(ReelsSurfaceRowKey.TIKTOK_FULL).enabled)
    }

    @Test
    fun withOptionalToggleMutatesOnlyOptionalRowsAndLeavesMandatoryUntouched() {
        val start = PrototypeDefaults.defaultReelsShortsToggles()
        val afterComments = ReelsShortsUiBuilder.withOptionalToggle(
            toggles = start,
            rowKey = ReelsSurfaceRowKey.YT_COMMENTS,
            enabled = true,
        )
        assertTrue(afterComments.yt_comments)

        val afterMandatoryAttempt = ReelsShortsUiBuilder.withOptionalToggle(
            toggles = afterComments,
            rowKey = ReelsSurfaceRowKey.YT_SHORTS,
            enabled = false,
        )
        assertEquals(afterComments, afterMandatoryAttempt)
        assertTrue(afterMandatoryAttempt.yt_shorts)
    }
}
