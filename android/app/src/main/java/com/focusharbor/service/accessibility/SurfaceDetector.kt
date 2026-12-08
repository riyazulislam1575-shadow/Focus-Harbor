package com.focusharbor.service.accessibility

import com.focusharbor.data.repository.PrototypeDefaults
import com.focusharbor.data.repository.ReelsShortsToggles
import com.focusharbor.platform.AccessibilityBlockingGuard
import com.focusharbor.platform.BlockingGateDecision
import com.focusharbor.platform.BlockingNoOpReason
import com.focusharbor.platform.ProtectionEnvironmentStatus

enum class AppPlatform(val appId: String) {
    FACEBOOK("facebook"),
    FACEBOOK_LITE("fblite"),
    INSTAGRAM("instagram"),
    YOUTUBE("youtube"),
    TIKTOK("tiktok"),
}

enum class DetectedSurface(
    val platform: AppPlatform,
    val shortFormSubType: String,
    val countsTowardLock: Boolean = true,
) {
    FACEBOOK_SHORT_VIDEO(AppPlatform.FACEBOOK, "facebook_shorts", countsTowardLock = true),
    FACEBOOK_FULL_VIDEO(AppPlatform.FACEBOOK, "facebook_full", countsTowardLock = true),
    FACEBOOK_STORIES(AppPlatform.FACEBOOK, "facebook_stories", countsTowardLock = true),
    FACEBOOK_LITE_SHORT_VIDEO(AppPlatform.FACEBOOK_LITE, "facebook_lite_shorts", countsTowardLock = true),
    FACEBOOK_LITE_FULL_VIDEO(AppPlatform.FACEBOOK_LITE, "facebook_lite_full", countsTowardLock = true),
    INSTAGRAM_REELS(AppPlatform.INSTAGRAM, "instagram_reels", countsTowardLock = true),
    INSTAGRAM_STORIES(AppPlatform.INSTAGRAM, "instagram_stories", countsTowardLock = true),
    YOUTUBE_SHORTS(AppPlatform.YOUTUBE, "youtube_shorts", countsTowardLock = true),
    YOUTUBE_COMMENTS(AppPlatform.YOUTUBE, "youtube_comments", countsTowardLock = false),
    TIKTOK_FULL(AppPlatform.TIKTOK, "tiktok_full", countsTowardLock = true),
}

data class AccessibilityNodeSnapshot(
    val viewIdResourceName: String? = null,
    val className: String? = null,
    val text: String? = null,
    val contentDescription: String? = null,
    val isSelected: Boolean = false,
    val isVisibleToUser: Boolean = true,
)

data class AccessibilityWindowSnapshot(
    val packageName: String,
    val className: String? = null,
    val eventType: Int = 0,
    val nodes: List<AccessibilityNodeSnapshot> = emptyList(),
)

data class SurfaceDetectionResult(
    val surface: DetectedSurface,
    val blockEnabled: Boolean,
    val reason: String,
)

sealed interface AccessibilityInspectionOutcome {
    data class Ignored(val gateReason: BlockingNoOpReason) : AccessibilityInspectionOutcome
    data object NoMatch : AccessibilityInspectionOutcome
    data class Detected(val result: SurfaceDetectionResult) : AccessibilityInspectionOutcome
}

object DurationParser {
    const val SHORT_VIDEO_MAX_EXCLUSIVE_SECONDS = 180

    private val progressTotalRegex = Regex("""(?:\d{1,2}:)?\d{1,2}:\d{2}\s*/\s*((?:\d{1,2}:)?\d{1,2}:\d{2})""")
    private val standaloneDurationRegex = Regex("""-?((?:\d{1,2}:)?\d{1,2}:\d{2})""")
    private val amPmRegex = Regex("""\b(?:am|pm)\b""", RegexOption.IGNORE_CASE)

    fun parseDurationSeconds(rawText: String?): Int? {
        if (rawText.isNullOrBlank()) return null
        val trimmed = rawText.trim()
        if (amPmRegex.containsMatchIn(trimmed)) return null

        val progressMatch = progressTotalRegex.find(trimmed)
        if (progressMatch != null) {
            return parseHms(progressMatch.groupValues[1])
        }

        val standaloneMatch = standaloneDurationRegex.find(trimmed) ?: return null
        return parseHms(standaloneMatch.groupValues[1])
    }

    fun maxDurationSeconds(nodes: List<AccessibilityNodeSnapshot>): Int? {
        var maxSeconds: Int? = null
        for (node in nodes) {
            if (!node.isVisibleToUser) continue
            val textSeconds = parseDurationSeconds(node.text)
            if (textSeconds != null && (maxSeconds == null || textSeconds > maxSeconds)) {
                maxSeconds = textSeconds
            }
            val descSeconds = parseDurationSeconds(node.contentDescription)
            if (descSeconds != null && (maxSeconds == null || descSeconds > maxSeconds)) {
                maxSeconds = descSeconds
            }
        }
        return maxSeconds
    }

    private fun parseHms(hms: String): Int? {
        val parts = hms.split(':')
        if (parts.size !in 2..3) return null
        val nums = parts.map { it.toIntOrNull() ?: return null }
        val seconds = nums.last()
        val minutes = nums[nums.lastIndex - 1]
        if (seconds !in 0..59) return null
        if (parts.size == 2) {
            return minutes * 60 + seconds
        }
        val hours = nums[0]
        if (minutes !in 0..59) return null
        return hours * 3600 + minutes * 60 + seconds
    }
}

object ReelsShortsConfigParser {
    fun parseToggles(rawJson: String?): ReelsShortsToggles {
        if (rawJson.isNullOrBlank()) return PrototypeDefaults.defaultReelsShortsToggles()
        return runCatching {
            PrototypeDefaults.json.decodeFromString<ReelsShortsToggles>(rawJson)
        }.getOrDefault(PrototypeDefaults.defaultReelsShortsToggles())
    }

    fun isSurfaceEnabled(surface: DetectedSurface, toggles: ReelsShortsToggles): Boolean = when (surface) {
        DetectedSurface.FACEBOOK_SHORT_VIDEO -> toggles.fb_short
        DetectedSurface.FACEBOOK_FULL_VIDEO -> toggles.fb_full
        DetectedSurface.FACEBOOK_STORIES -> toggles.fb_stories
        DetectedSurface.FACEBOOK_LITE_SHORT_VIDEO -> toggles.fbl_short
        DetectedSurface.FACEBOOK_LITE_FULL_VIDEO -> toggles.fbl_full
        DetectedSurface.INSTAGRAM_REELS -> toggles.ig_reels
        DetectedSurface.INSTAGRAM_STORIES -> toggles.ig_stories
        DetectedSurface.YOUTUBE_SHORTS -> toggles.yt_shorts
        DetectedSurface.YOUTUBE_COMMENTS -> toggles.yt_comments
        DetectedSurface.TIKTOK_FULL -> toggles.tiktok_full
    }
}

/**
 * Pure classification rules for Task 2.1 (`02_AppFlow.md` §4, `04_TRD.md` §5, `07_BugFixes.md` §5–§7).
 * Separated from Android `AccessibilityNodeInfo` / `Log` APIs so every rule runs under JVM unit tests.
 */
object AccessibilitySurfaceDetector {

    const val PACKAGE_FACEBOOK = "com.facebook.katana"
    const val PACKAGE_FACEBOOK_LITE = "com.facebook.lite"
    const val PACKAGE_INSTAGRAM = "com.instagram.android"
    const val PACKAGE_YOUTUBE = "com.google.android.youtube"

    val TIKTOK_PACKAGES: Set<String> = setOf(
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.zhiliaoapp.musically.go",
    )

    val CANDIDATE_PACKAGES: Set<String> = buildSet {
        add(PACKAGE_FACEBOOK)
        add(PACKAGE_FACEBOOK_LITE)
        add(PACKAGE_INSTAGRAM)
        add(PACKAGE_YOUTUBE)
        addAll(TIKTOK_PACKAGES)
    }

    fun isCandidatePackage(packageName: String?): Boolean =
        !packageName.isNullOrBlank() && packageName in CANDIDATE_PACKAGES

    fun inspectWithGuard(
        snapshot: AccessibilityWindowSnapshot,
        protectionEnabled: Boolean,
        env: ProtectionEnvironmentStatus,
        toggles: ReelsShortsToggles,
        isPaused: Boolean = false,
        systemExemptPackages: Set<String> = emptySet(),
    ): AccessibilityInspectionOutcome {
        val gate = AccessibilityBlockingGuard.evaluateBlockingGate(
            protectionEnabled = protectionEnabled,
            env = env,
            isPaused = isPaused,
            packageName = snapshot.packageName,
            systemExemptPackages = systemExemptPackages,
        )
        if (gate is BlockingGateDecision.NoOp) {
            return AccessibilityInspectionOutcome.Ignored(gate.reason)
        }

        val matches = classifyAllSurfacesWithReasons(snapshot)
        if (matches.isEmpty()) {
            return AccessibilityInspectionOutcome.NoMatch
        }

        val chosen = matches.firstOrNull { (surface, _) ->
            ReelsShortsConfigParser.isSurfaceEnabled(surface, toggles)
        } ?: matches.first()

        return AccessibilityInspectionOutcome.Detected(
            SurfaceDetectionResult(
                surface = chosen.first,
                blockEnabled = ReelsShortsConfigParser.isSurfaceEnabled(chosen.first, toggles),
                reason = chosen.second,
            ),
        )
    }

    fun classifySurface(snapshot: AccessibilityWindowSnapshot): DetectedSurface? =
        classifyAllSurfacesWithReasons(snapshot).firstOrNull()?.first

    fun classifyAllSurfaces(snapshot: AccessibilityWindowSnapshot): Set<DetectedSurface> =
        classifyAllSurfacesWithReasons(snapshot).mapTo(LinkedHashSet()) { it.first }

    private fun classifyAllSurfacesWithReasons(
        snapshot: AccessibilityWindowSnapshot,
    ): List<Pair<DetectedSurface, String>> = when (snapshot.packageName) {
        in TIKTOK_PACKAGES -> listOf(DetectedSurface.TIKTOK_FULL to "tiktok_package")
        PACKAGE_YOUTUBE -> classifyYouTube(snapshot)
        PACKAGE_INSTAGRAM -> classifyInstagram(snapshot)
        PACKAGE_FACEBOOK -> classifyFacebook(snapshot)
        PACKAGE_FACEBOOK_LITE -> classifyFacebookLite(snapshot)
        else -> emptyList()
    }

    private fun classifyYouTube(snapshot: AccessibilityWindowSnapshot): List<Pair<DetectedSurface, String>> {
        val nodes = visibleNodes(snapshot)
        val results = mutableListOf<Pair<DetectedSurface, String>>()

        val hasReelActivityOrId =
            snapshot.className.containsIgnoreCase("ReelWatch") ||
                hasViewIdContaining(nodes, ":id/reel_") ||
                hasViewIdContaining(nodes, ":id/shorts_player")

        val hasSelectedShortsTab = nodes.any { node ->
            node.isSelected &&
                (equalsAnyLabel(node, "Shorts", "শর্টস"))
        }

        val hasShortsRemixRail =
            hasExactOrPrefixLabel(nodes, "Remix") &&
                (hasExactOrPrefixLabel(nodes, "Like", "লাইক") || hasExactOrPrefixLabel(nodes, "Dislike"))

        if (hasReelActivityOrId) {
            results += DetectedSurface.YOUTUBE_SHORTS to "yt_reel_view_or_class"
        } else if (hasSelectedShortsTab) {
            results += DetectedSurface.YOUTUBE_SHORTS to "yt_shorts_tab_selected"
        } else if (hasShortsRemixRail) {
            results += DetectedSurface.YOUTUBE_SHORTS to "yt_shorts_remix_rail"
        }

        val hasCommentsId =
            (hasViewIdContaining(nodes, "engagement_panel") ||
                hasViewIdContaining(nodes, "comment_section") ||
                hasViewIdContaining(nodes, "comment_composer_box") ||
                hasViewIdContaining(nodes, "comments_header")) &&
                (hasExactOrPrefixLabel(nodes, "Comments", "মন্তব্য") ||
                    hasExactOrPrefixLabel(nodes, "Top") ||
                    hasExactOrPrefixLabel(nodes, "Newest") ||
                    hasExactOrPrefixLabel(nodes, "Close", "বন্ধ করুন"))

        val hasExpandedCommentsHeader =
            hasExactLabel(nodes, "Comments", "মন্তব্য") &&
                (
                    (hasExactLabel(nodes, "Top") && hasExactLabel(nodes, "Newest")) ||
                        hasExactOrPrefixLabel(nodes, "Close comments") ||
                        hasExactOrPrefixLabel(nodes, "Sort comments") ||
                        (hasExactLabel(nodes, "Close", "বন্ধ করুন") &&
                            hasSubstringLabel(nodes, "Add a comment"))
                    )

        if (hasCommentsId || hasExpandedCommentsHeader) {
            results += DetectedSurface.YOUTUBE_COMMENTS to "yt_comments_panel"
        }

        return results
    }

    private fun classifyInstagram(snapshot: AccessibilityWindowSnapshot): List<Pair<DetectedSurface, String>> {
        val nodes = visibleNodes(snapshot)
        val results = mutableListOf<Pair<DetectedSurface, String>>()

        // In Instagram Android internals, Stories uses `ReelViewer*` / `id/reel_viewer_*`
        // while Reels uses `ClipsViewer*` / `id/clips_viewer_*`.
        val hasIgBottomBar = hasExactLabel(nodes, "Home") &&
            (hasExactLabel(nodes, "Search") || hasExactLabel(nodes, "Profile"))

        val isStoryByIdOrClass =
            snapshot.className.containsIgnoreCase("ReelViewer") ||
                snapshot.className.containsIgnoreCase("StoryViewer") ||
                hasViewIdContaining(nodes, ":id/reel_viewer_")

        val isStoryByOverlay = !hasIgBottomBar &&
            (hasSubstringLabel(nodes, "Send message") || hasSubstringLabel(nodes, "Send a message")) &&
            (hasSubstringLabel(nodes, "'s story") ||
                hasExactLabel(nodes, "Your story") ||
                hasExactLabel(nodes, "Story") ||
                hasExactLabel(nodes, "More options"))

        if (isStoryByIdOrClass || isStoryByOverlay) {
            results += DetectedSurface.INSTAGRAM_STORIES to "ig_story_viewer"
        }

        val isReelsByIdOrClass =
            snapshot.className.containsIgnoreCase("ClipsViewer") ||
                hasViewIdContaining(nodes, ":id/clips_viewer") ||
                hasViewIdContaining(nodes, ":id/clips_video") ||
                hasViewIdContaining(nodes, ":id/clips_ufi") ||
                hasViewIdContaining(nodes, ":id/clips_author")

        val isReelsTabSelected = nodes.any { node ->
            node.isSelected && equalsAnyLabel(node, "Reels", "রিলস")
        }

        val isReelsByViewerLabels = !isStoryByIdOrClass &&
            hasExactLabel(nodes, "Reels", "রিলস") &&
            (hasSubstringLabel(nodes, "Original audio") ||
                hasSubstringLabel(nodes, "Use template") ||
                hasExactLabel(nodes, "Remix")) &&
            (hasExactOrPrefixLabel(nodes, "Like") || hasExactOrPrefixLabel(nodes, "Comment"))

        if (isReelsByIdOrClass) {
            results += DetectedSurface.INSTAGRAM_REELS to "ig_clips_view_or_class"
        } else if (isReelsTabSelected) {
            results += DetectedSurface.INSTAGRAM_REELS to "ig_reels_tab_selected"
        } else if (isReelsByViewerLabels) {
            results += DetectedSurface.INSTAGRAM_REELS to "ig_reels_player_labels"
        }

        return results
    }

    private fun classifyFacebook(snapshot: AccessibilityWindowSnapshot): List<Pair<DetectedSurface, String>> {
        val nodes = visibleNodes(snapshot)
        val hasFeedComposer = hasSubstringLabel(nodes, "What's on your mind") ||
            hasSubstringLabel(nodes, "আপনার মনে কী আছে")

        val isStoryByIdOrClass =
            snapshot.className.containsIgnoreCase("StoryViewer") ||
                snapshot.className.containsIgnoreCase("FbStoryViewer") ||
                hasViewIdContaining(nodes, ":id/story_viewer") ||
                hasViewIdContaining(nodes, ":id/stories_viewer") ||
                hasViewIdContaining(nodes, ":id/story_reply")

        val isStoryByOverlay = !hasFeedComposer &&
            (hasSubstringLabel(nodes, "Reply to ") || hasSubstringLabel(nodes, "Send message")) &&
            (hasSubstringLabel(nodes, "'s story") ||
                hasExactLabel(nodes, "Your story") ||
                hasSubstringLabel(nodes, "Story"))

        if (isStoryByIdOrClass || isStoryByOverlay) {
            return listOf(DetectedSurface.FACEBOOK_STORIES to "fb_story_viewer")
        }

        val isReelsByIdOrClass =
            snapshot.className.containsIgnoreCase("ReelsViewer") ||
                snapshot.className.containsIgnoreCase("FbShorts") ||
                snapshot.className.containsIgnoreCase("ShortFormVideo") ||
                hasViewIdContaining(nodes, ":id/reels_viewer") ||
                hasViewIdContaining(nodes, ":id/fb_shorts_") ||
                hasViewIdContaining(nodes, ":id/short_form_video")

        val isReelsTabSelected = nodes.any { node ->
            node.isSelected && equalsAnyLabel(node, "Reels", "রিলস")
        }

        val isReelsByPlayerLabels = !hasFeedComposer &&
            hasExactLabel(nodes, "Reels", "রিলস") &&
            hasExactOrPrefixLabel(nodes, "Like", "লাইক") &&
            hasExactOrPrefixLabel(nodes, "Comment", "মন্তব্য") &&
            hasExactOrPrefixLabel(nodes, "Share", "শেয়ার")

        val isVideoByIdOrClass =
            snapshot.className.containsIgnoreCase("FullscreenVideoPlayer") ||
                snapshot.className.containsIgnoreCase("WatchTopic") ||
                snapshot.className.containsIgnoreCase("VideoPlayer") ||
                hasViewIdContaining(nodes, ":id/video_player") ||
                hasViewIdContaining(nodes, ":id/watch_player") ||
                hasViewIdContaining(nodes, ":id/fullscreen_video")

        val isWatchTabSelected = nodes.any { node ->
            node.isSelected && equalsAnyLabel(node, "Video", "Watch", "ভিডিও")
        }

        val durationSeconds = DurationParser.maxDurationSeconds(nodes)
        val isVideoByPlayerControls = !hasFeedComposer &&
            (hasExactOrPrefixLabel(nodes, "Play video", "Pause video", "Play", "Pause") ||
                hasExactOrPrefixLabel(nodes, "Mute", "Unmute")) &&
            (durationSeconds != null || hasExactLabel(nodes, "Enter fullscreen", "Exit fullscreen", "Settings"))

        if (isReelsByIdOrClass || isReelsTabSelected || isReelsByPlayerLabels) {
            return if (durationSeconds != null && durationSeconds >= DurationParser.SHORT_VIDEO_MAX_EXCLUSIVE_SECONDS) {
                listOf(DetectedSurface.FACEBOOK_FULL_VIDEO to "fb_reels_duration_${durationSeconds}s")
            } else {
                listOf(DetectedSurface.FACEBOOK_SHORT_VIDEO to "fb_reels_viewer")
            }
        }

        if (isVideoByIdOrClass || isWatchTabSelected || isVideoByPlayerControls) {
            return if (durationSeconds != null && durationSeconds < DurationParser.SHORT_VIDEO_MAX_EXCLUSIVE_SECONDS) {
                listOf(DetectedSurface.FACEBOOK_SHORT_VIDEO to "fb_video_under_3m_${durationSeconds}s")
            } else {
                listOf(DetectedSurface.FACEBOOK_FULL_VIDEO to "fb_full_video")
            }
        }

        return emptyList()
    }

    /**
     * Separate detection rules for Facebook Lite (`com.facebook.lite`, `07_BugFixes.md` §5).
     * Lite uses thin wrappers / WebView nodes without main-app resource IDs, so matching relies on
     * Lite's layout signals rather than `com.facebook.katana` IDs. `fbl_stories` stays omitted until approved.
     */
    private fun classifyFacebookLite(snapshot: AccessibilityWindowSnapshot): List<Pair<DetectedSurface, String>> {
        val nodes = visibleNodes(snapshot)
        val hasLiteFeedComposer = hasSubstringLabel(nodes, "What's on your mind") ||
            hasSubstringLabel(nodes, "Create a post") ||
            hasSubstringLabel(nodes, "আপনার মনে কী আছে")

        if (hasLiteFeedComposer) {
            return emptyList()
        }

        val hasWebView = snapshot.className.containsIgnoreCase("WebView") ||
            nodes.any { it.className.containsIgnoreCase("WebView") }
        val durationSeconds = DurationParser.maxDurationSeconds(nodes)

        val isLiteReels = snapshot.className.containsIgnoreCase("Reels") ||
            snapshot.className.containsIgnoreCase("ShortVideo") ||
            nodes.any { it.isSelected && equalsAnyLabel(it, "Reels", "রিলস") } ||
            (hasExactLabel(nodes, "Reels", "রিলস") &&
                (hasExactOrPrefixLabel(nodes, "Like", "লাইক") ||
                    hasExactOrPrefixLabel(nodes, "Comment", "মন্তব্য") ||
                    hasExactOrPrefixLabel(nodes, "Share", "শেয়ার") ||
                    hasExactOrPrefixLabel(nodes, "Mute", "Unmute", "Pause", "Play")))

        if (isLiteReels) {
            return if (durationSeconds != null && durationSeconds >= DurationParser.SHORT_VIDEO_MAX_EXCLUSIVE_SECONDS) {
                listOf(DetectedSurface.FACEBOOK_LITE_FULL_VIDEO to "fbl_reels_duration_${durationSeconds}s")
            } else {
                listOf(DetectedSurface.FACEBOOK_LITE_SHORT_VIDEO to "fbl_reels_viewer")
            }
        }

        val isLiteVideoPlayer =
            snapshot.className.containsIgnoreCase("VideoPlayer") ||
                nodes.any { it.isSelected && equalsAnyLabel(it, "Video", "Watch", "ভিডিও") } ||
                ((hasWebView || hasExactOrPrefixLabel(nodes, "Watch", "Video", "ভিডিও")) &&
                    (hasExactOrPrefixLabel(nodes, "Play", "Pause", "Play video", "Pause video", "Mute", "Unmute")) &&
                    (durationSeconds != null || hasExactOrPrefixLabel(nodes, "Full screen", "Fullscreen", "Back")))

        if (isLiteVideoPlayer) {
            return if (durationSeconds != null && durationSeconds < DurationParser.SHORT_VIDEO_MAX_EXCLUSIVE_SECONDS) {
                listOf(DetectedSurface.FACEBOOK_LITE_SHORT_VIDEO to "fbl_video_under_3m_${durationSeconds}s")
            } else {
                listOf(DetectedSurface.FACEBOOK_LITE_FULL_VIDEO to "fbl_full_video")
            }
        }

        return emptyList()
    }

    private fun visibleNodes(snapshot: AccessibilityWindowSnapshot): List<AccessibilityNodeSnapshot> =
        snapshot.nodes.filter { it.isVisibleToUser }

    private fun hasViewIdContaining(nodes: List<AccessibilityNodeSnapshot>, fragment: String): Boolean =
        nodes.any { it.viewIdResourceName?.contains(fragment, ignoreCase = true) == true }

    private fun equalsAnyLabel(node: AccessibilityNodeSnapshot, vararg labels: String): Boolean {
        val text = node.text?.trim()
        val desc = node.contentDescription?.trim()
        return labels.any { target ->
            (text != null && text.equals(target, ignoreCase = true)) ||
                (desc != null && desc.equals(target, ignoreCase = true))
        }
    }

    private fun hasExactLabel(nodes: List<AccessibilityNodeSnapshot>, vararg labels: String): Boolean =
        nodes.any { equalsAnyLabel(it, *labels) }

    private fun hasExactOrPrefixLabel(nodes: List<AccessibilityNodeSnapshot>, vararg prefixes: String): Boolean =
        nodes.any { node ->
            val text = node.text?.trim()
            val desc = node.contentDescription?.trim()
            prefixes.any { prefix ->
                (text != null && text.startsWith(prefix, ignoreCase = true)) ||
                    (desc != null && desc.startsWith(prefix, ignoreCase = true))
            }
        }

    private fun hasSubstringLabel(nodes: List<AccessibilityNodeSnapshot>, substring: String): Boolean =
        nodes.any { node ->
            node.text?.contains(substring, ignoreCase = true) == true ||
                node.contentDescription?.contains(substring, ignoreCase = true) == true
        }

    private fun String?.containsIgnoreCase(other: String): Boolean =
        this != null && this.contains(other, ignoreCase = true)
}
