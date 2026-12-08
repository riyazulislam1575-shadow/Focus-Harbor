package com.focusharbor.service.accessibility

import com.focusharbor.data.repository.PrototypeDefaults
import com.focusharbor.data.repository.ReelsShortsToggles
import com.focusharbor.platform.BlockingNoOpReason
import com.focusharbor.platform.ProtectionEnvironmentStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SurfaceDetectorTest {

    private fun operationalEnv(
        accessibilityGranted: Boolean = true,
        accessibilityRunning: Boolean = true,
    ) = ProtectionEnvironmentStatus(
        privateDnsActive = true,
        privateDnsHostname = PrototypeDefaults.REQUIRED_PRIVATE_DNS_HOST,
        hasActiveNetwork = true,
        displayOverOtherAppsGranted = true,
        accessibilityGranted = accessibilityGranted,
        accessibilityRunning = accessibilityRunning,
        ignoringBatteryOptimizations = true,
        dnsSettingIntact = true,
    )

    @Test
    fun durationParserDistinguishesUnderThreeMinutesFromThreeMinutesOrLonger() {
        assertEquals(45, DurationParser.parseDurationSeconds("0:45"))
        assertEquals(179, DurationParser.parseDurationSeconds("2:59"))
        assertEquals(180, DurationParser.parseDurationSeconds("3:00"))
        assertEquals(130, DurationParser.parseDurationSeconds("0:35 / 2:10"))
        assertEquals(312, DurationParser.parseDurationSeconds("0:45 / 5:12"))
        assertEquals(3910, DurationParser.parseDurationSeconds("1:05:10"))
        assertEquals(100, DurationParser.parseDurationSeconds("-1:40"))
        assertNull(DurationParser.parseDurationSeconds("12:30 PM"))
        assertNull(DurationParser.parseDurationSeconds("8:05 AM"))
    }

    @Test
    fun instagramReelsAndStoriesAreClassifiedSeparatelyWithoutHomeFeedFalsePositives() {
        val igHomeFeed = AccessibilityWindowSnapshot(
            packageName = AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM,
            nodes = listOf(
                AccessibilityNodeSnapshot(text = "Your story"),
                AccessibilityNodeSnapshot(contentDescription = "alex's story"),
                AccessibilityNodeSnapshot(contentDescription = "Home", isSelected = true),
                AccessibilityNodeSnapshot(contentDescription = "Search", isSelected = false),
                AccessibilityNodeSnapshot(contentDescription = "Reels", isSelected = false),
                AccessibilityNodeSnapshot(contentDescription = "Profile", isSelected = false),
            ),
        )
        assertNull(AccessibilitySurfaceDetector.classifySurface(igHomeFeed))

        val igReels = AccessibilityWindowSnapshot(
            packageName = AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM,
            nodes = listOf(
                AccessibilityNodeSnapshot(viewIdResourceName = "com.instagram.android:id/clips_viewer_view_pager2"),
                AccessibilityNodeSnapshot(contentDescription = "Like"),
                AccessibilityNodeSnapshot(contentDescription = "Comment"),
            ),
        )
        assertEquals(DetectedSurface.INSTAGRAM_REELS, AccessibilitySurfaceDetector.classifySurface(igReels))
        assertTrue(DetectedSurface.INSTAGRAM_REELS.countsTowardLock)

        val igStories = AccessibilityWindowSnapshot(
            packageName = AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM,
            nodes = listOf(
                AccessibilityNodeSnapshot(viewIdResourceName = "com.instagram.android:id/reel_viewer_root"),
                AccessibilityNodeSnapshot(contentDescription = "alex's story"),
                AccessibilityNodeSnapshot(text = "Send message"),
            ),
        )
        assertEquals(DetectedSurface.INSTAGRAM_STORIES, AccessibilitySurfaceDetector.classifySurface(igStories))
        assertTrue(DetectedSurface.INSTAGRAM_STORIES.countsTowardLock)
    }

    @Test
    fun youTubeShortsAndCommentsDoNotFalseTriggerOnHomeOrWatchTeaser() {
        val ytHome = AccessibilityWindowSnapshot(
            packageName = AccessibilitySurfaceDetector.PACKAGE_YOUTUBE,
            nodes = listOf(
                AccessibilityNodeSnapshot(text = "Home", isSelected = true),
                AccessibilityNodeSnapshot(text = "Shorts", isSelected = false),
                AccessibilityNodeSnapshot(text = "Subscriptions", isSelected = false),
                AccessibilityNodeSnapshot(contentDescription = "Shorts shelf"),
            ),
        )
        assertNull(AccessibilitySurfaceDetector.classifySurface(ytHome))

        val ytRegularWatch = AccessibilityWindowSnapshot(
            packageName = AccessibilitySurfaceDetector.PACKAGE_YOUTUBE,
            nodes = listOf(
                AccessibilityNodeSnapshot(viewIdResourceName = "com.google.android.youtube:id/watch_player"),
                AccessibilityNodeSnapshot(contentDescription = "Like this video"),
                AccessibilityNodeSnapshot(contentDescription = "Dislike this video"),
                AccessibilityNodeSnapshot(text = "Comments 420"),
                AccessibilityNodeSnapshot(text = "Add a comment..."),
            ),
        )
        assertNull(AccessibilitySurfaceDetector.classifySurface(ytRegularWatch))

        val ytShorts = AccessibilityWindowSnapshot(
            packageName = AccessibilitySurfaceDetector.PACKAGE_YOUTUBE,
            nodes = listOf(
                AccessibilityNodeSnapshot(viewIdResourceName = "com.google.android.youtube:id/reel_recycler"),
                AccessibilityNodeSnapshot(contentDescription = "Like"),
                AccessibilityNodeSnapshot(contentDescription = "Remix"),
            ),
        )
        assertEquals(DetectedSurface.YOUTUBE_SHORTS, AccessibilitySurfaceDetector.classifySurface(ytShorts))
        assertTrue(DetectedSurface.YOUTUBE_SHORTS.countsTowardLock)

        val ytCommentsPanel = AccessibilityWindowSnapshot(
            packageName = AccessibilitySurfaceDetector.PACKAGE_YOUTUBE,
            nodes = listOf(
                AccessibilityNodeSnapshot(viewIdResourceName = "com.google.android.youtube:id/engagement_panel_content"),
                AccessibilityNodeSnapshot(text = "Comments"),
                AccessibilityNodeSnapshot(text = "Top"),
                AccessibilityNodeSnapshot(text = "Newest"),
                AccessibilityNodeSnapshot(contentDescription = "Close"),
            ),
        )
        assertEquals(DetectedSurface.YOUTUBE_COMMENTS, AccessibilitySurfaceDetector.classifySurface(ytCommentsPanel))
        assertFalse(DetectedSurface.YOUTUBE_COMMENTS.countsTowardLock)
    }

    @Test
    fun facebookClassifiesShortUnderThreeMinFullVideosAndStoriesWithoutFeedFalsePositives() {
        val fbFeed = AccessibilityWindowSnapshot(
            packageName = AccessibilitySurfaceDetector.PACKAGE_FACEBOOK,
            nodes = listOf(
                AccessibilityNodeSnapshot(text = "What's on your mind?"),
                AccessibilityNodeSnapshot(text = "Create story"),
                AccessibilityNodeSnapshot(text = "Reels"),
                AccessibilityNodeSnapshot(contentDescription = "Home", isSelected = true),
            ),
        )
        assertNull(AccessibilitySurfaceDetector.classifySurface(fbFeed))

        val fbShortVideo = AccessibilityWindowSnapshot(
            packageName = AccessibilitySurfaceDetector.PACKAGE_FACEBOOK,
            nodes = listOf(
                AccessibilityNodeSnapshot(viewIdResourceName = "com.facebook.katana:id/video_player_container"),
                AccessibilityNodeSnapshot(text = "0:25 / 2:59"),
                AccessibilityNodeSnapshot(contentDescription = "Pause video"),
            ),
        )
        assertEquals(DetectedSurface.FACEBOOK_SHORT_VIDEO, AccessibilitySurfaceDetector.classifySurface(fbShortVideo))

        val fbFullVideoAtThreeMinutes = AccessibilityWindowSnapshot(
            packageName = AccessibilitySurfaceDetector.PACKAGE_FACEBOOK,
            nodes = listOf(
                AccessibilityNodeSnapshot(viewIdResourceName = "com.facebook.katana:id/fullscreen_video_player"),
                AccessibilityNodeSnapshot(text = "0:15 / 3:00"),
                AccessibilityNodeSnapshot(contentDescription = "Pause video"),
            ),
        )
        assertEquals(DetectedSurface.FACEBOOK_FULL_VIDEO, AccessibilitySurfaceDetector.classifySurface(fbFullVideoAtThreeMinutes))

        val fbStories = AccessibilityWindowSnapshot(
            packageName = AccessibilitySurfaceDetector.PACKAGE_FACEBOOK,
            nodes = listOf(
                AccessibilityNodeSnapshot(viewIdResourceName = "com.facebook.katana:id/story_viewer_root"),
                AccessibilityNodeSnapshot(text = "Reply to Alex"),
                AccessibilityNodeSnapshot(contentDescription = "alex's story"),
            ),
        )
        assertEquals(DetectedSurface.FACEBOOK_STORIES, AccessibilitySurfaceDetector.classifySurface(fbStories))
    }

    @Test
    fun facebookLiteUsesDedicatedWebViewAndIndependentToggleRulesAndDoesNotDetectStories() {
        val fblFeed = AccessibilityWindowSnapshot(
            packageName = AccessibilitySurfaceDetector.PACKAGE_FACEBOOK_LITE,
            className = "com.facebook.lite.MainActivity",
            nodes = listOf(
                AccessibilityNodeSnapshot(text = "What's on your mind?"),
                AccessibilityNodeSnapshot(text = "Reels"),
            ),
        )
        assertNull(AccessibilitySurfaceDetector.classifySurface(fblFeed))

        val fblShortWebViewVideo = AccessibilityWindowSnapshot(
            packageName = AccessibilitySurfaceDetector.PACKAGE_FACEBOOK_LITE,
            className = "com.facebook.lite.MainActivity",
            nodes = listOf(
                AccessibilityNodeSnapshot(className = "android.webkit.WebView"),
                AccessibilityNodeSnapshot(text = "Watch"),
                AccessibilityNodeSnapshot(text = "Pause"),
                AccessibilityNodeSnapshot(text = "1:45"),
            ),
        )
        assertEquals(
            DetectedSurface.FACEBOOK_LITE_SHORT_VIDEO,
            AccessibilitySurfaceDetector.classifySurface(fblShortWebViewVideo),
        )

        val fblFullWebViewVideo = AccessibilityWindowSnapshot(
            packageName = AccessibilitySurfaceDetector.PACKAGE_FACEBOOK_LITE,
            className = "com.facebook.lite.MainActivity",
            nodes = listOf(
                AccessibilityNodeSnapshot(className = "android.webkit.WebView"),
                AccessibilityNodeSnapshot(text = "Watch"),
                AccessibilityNodeSnapshot(text = "Pause"),
                AccessibilityNodeSnapshot(text = "6:40"),
            ),
        )
        assertEquals(
            DetectedSurface.FACEBOOK_LITE_FULL_VIDEO,
            AccessibilitySurfaceDetector.classifySurface(fblFullWebViewVideo),
        )

        // Independent from main Facebook toggle (`fb_short = false` leaves `fbl_short = true` intact)
        val toggles = ReelsShortsToggles(fb_short = false, fbl_short = true)
        val liteOutcome = AccessibilitySurfaceDetector.inspectWithGuard(
            snapshot = fblShortWebViewVideo,
            protectionEnabled = true,
            env = operationalEnv(),
            toggles = toggles,
        )
        assertEquals(
            AccessibilityInspectionOutcome.Detected(
                SurfaceDetectionResult(
                    surface = DetectedSurface.FACEBOOK_LITE_SHORT_VIDEO,
                    blockEnabled = true,
                    reason = "fbl_video_under_3m_105s",
                ),
            ),
            liteOutcome,
        )

        // Facebook Lite Stories toggle is not approved yet (`fbl_stories` must not exist silently)
        val fblStoryScreen = AccessibilityWindowSnapshot(
            packageName = AccessibilitySurfaceDetector.PACKAGE_FACEBOOK_LITE,
            nodes = listOf(
                AccessibilityNodeSnapshot(text = "Reply to Alex"),
                AccessibilityNodeSnapshot(contentDescription = "alex's story"),
            ),
        )
        assertNull(AccessibilitySurfaceDetector.classifySurface(fblStoryScreen))
    }

    @Test
    fun tikTokIsClassifiedAsFullAppBlockAcrossKnownPackages() {
        for (pkg in AccessibilitySurfaceDetector.TIKTOK_PACKAGES) {
            val snapshot = AccessibilityWindowSnapshot(
                packageName = pkg,
                className = "com.ss.android.ugc.aweme.splash.SplashActivity",
            )
            assertEquals(DetectedSurface.TIKTOK_FULL, AccessibilitySurfaceDetector.classifySurface(snapshot))
        }
    }

    @Test
    fun inspectWithGuardRespectsFailSafeAndToggleConfiguration() {
        val shorts = AccessibilityWindowSnapshot(
            packageName = AccessibilitySurfaceDetector.PACKAGE_YOUTUBE,
            nodes = listOf(AccessibilityNodeSnapshot(viewIdResourceName = "com.google.android.youtube:id/reel_recycler")),
        )
        val defaultToggles = ReelsShortsConfigParser.parseToggles(null)

        val revokedOutcome = AccessibilitySurfaceDetector.inspectWithGuard(
            snapshot = shorts,
            protectionEnabled = true,
            env = operationalEnv(accessibilityGranted = false, accessibilityRunning = false),
            toggles = defaultToggles,
        )
        assertEquals(
            AccessibilityInspectionOutcome.Ignored(BlockingNoOpReason.ACCESSIBILITY_REVOKED),
            revokedOutcome,
        )

        val stoppedOutcome = AccessibilitySurfaceDetector.inspectWithGuard(
            snapshot = shorts,
            protectionEnabled = true,
            env = operationalEnv(accessibilityGranted = true, accessibilityRunning = false),
            toggles = defaultToggles,
        )
        assertEquals(
            AccessibilityInspectionOutcome.Ignored(BlockingNoOpReason.ACCESSIBILITY_STOPPED),
            stoppedOutcome,
        )

        val systemExemptOutcome = AccessibilitySurfaceDetector.inspectWithGuard(
            snapshot = shorts,
            protectionEnabled = true,
            env = operationalEnv(),
            toggles = defaultToggles,
            systemExemptPackages = setOf(AccessibilitySurfaceDetector.PACKAGE_YOUTUBE),
        )
        assertEquals(
            AccessibilityInspectionOutcome.Ignored(BlockingNoOpReason.SYSTEM_APP_EXEMPT),
            systemExemptOutcome,
        )

        val commentsSnapshot = AccessibilityWindowSnapshot(
            packageName = AccessibilitySurfaceDetector.PACKAGE_YOUTUBE,
            nodes = listOf(
                AccessibilityNodeSnapshot(viewIdResourceName = "com.google.android.youtube:id/engagement_panel_content"),
                AccessibilityNodeSnapshot(text = "Comments"),
                AccessibilityNodeSnapshot(text = "Top"),
                AccessibilityNodeSnapshot(text = "Newest"),
            ),
        )
        val commentsOffByDefault = AccessibilitySurfaceDetector.inspectWithGuard(
            snapshot = commentsSnapshot,
            protectionEnabled = true,
            env = operationalEnv(),
            toggles = defaultToggles,
        )
        assertTrue(commentsOffByDefault is AccessibilityInspectionOutcome.Detected)
        val detected = (commentsOffByDefault as AccessibilityInspectionOutcome.Detected).result
        assertEquals(DetectedSurface.YOUTUBE_COMMENTS, detected.surface)
        assertFalse(detected.blockEnabled)
    }

    @Test
    fun malformedReelsShortsJsonFallsBackToPrototypeDefaults() {
        val parsed = ReelsShortsConfigParser.parseToggles("{not-valid-json")
        assertEquals(PrototypeDefaults.defaultReelsShortsToggles(), parsed)
    }
}
