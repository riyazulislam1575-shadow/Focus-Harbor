package com.focusharbor.ui.reels

import android.content.pm.PackageManager
import androidx.annotation.StringRes
import com.focusharbor.R
import com.focusharbor.data.repository.ReelsShortsToggles
import com.focusharbor.service.accessibility.AccessibilitySurfaceDetector
import com.focusharbor.service.accessibility.ReelsShortsConfigParser

/**
 * Fixed platform group order for the Reels & Shorts screen (`02_AppFlow.md` §4,
 * `03_UI_Spec.md` §7.12, `views2.js` L243):
 * Facebook -> Facebook Lite -> Instagram -> YouTube -> TikTok.
 */
enum class ReelsGroupId(
    val brandName: String,
    val avatarAbbr: String,
    val avatarColorArgb: Long,
    val packages: Set<String>,
    val hasSeparateAppLabel: Boolean = false,
) {
    FACEBOOK(
        brandName = "Facebook",
        avatarAbbr = "FB",
        avatarColorArgb = 0xFF426F8AL,
        packages = setOf(AccessibilitySurfaceDetector.PACKAGE_FACEBOOK),
    ),
    FACEBOOK_LITE(
        brandName = "Facebook Lite",
        avatarAbbr = "FL",
        avatarColorArgb = 0xFF8DB9D2L,
        packages = setOf(AccessibilitySurfaceDetector.PACKAGE_FACEBOOK_LITE),
        hasSeparateAppLabel = true,
    ),
    INSTAGRAM(
        brandName = "Instagram",
        avatarAbbr = "IG",
        avatarColorArgb = 0xFFB54743L,
        packages = setOf(AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM),
    ),
    YOUTUBE(
        brandName = "YouTube",
        avatarAbbr = "YT",
        avatarColorArgb = 0xFFB54743L,
        packages = setOf(AccessibilitySurfaceDetector.PACKAGE_YOUTUBE),
    ),
    TIKTOK(
        brandName = "TikTok",
        avatarAbbr = "TT",
        avatarColorArgb = 0xFF344139L,
        packages = AccessibilitySurfaceDetector.TIKTOK_PACKAGES,
    ),
}

enum class ReelsSurfaceRowKey(
    val key: String,
    val group: ReelsGroupId,
    val title: String,
    val titleSuffix: String? = null,
    @param:StringRes val descriptionRes: Int,
    val isMandatory: Boolean,
) {
    FB_SHORT(
        key = "fb_short",
        group = ReelsGroupId.FACEBOOK,
        title = "Reels & short videos",
        titleSuffix = "(< 3 min)",
        descriptionRes = R.string.reels_desc_fb_short,
        isMandatory = true,
    ),
    FB_FULL(
        key = "fb_full",
        group = ReelsGroupId.FACEBOOK,
        title = "Full-length videos",
        descriptionRes = R.string.reels_desc_optional,
        isMandatory = false,
    ),
    FB_STORIES(
        key = "fb_stories",
        group = ReelsGroupId.FACEBOOK,
        title = "Facebook Stories",
        descriptionRes = R.string.reels_desc_stories,
        isMandatory = false,
    ),
    FBL_SHORT(
        key = "fbl_short",
        group = ReelsGroupId.FACEBOOK_LITE,
        title = "Reels & short videos",
        titleSuffix = "(< 3 min)",
        descriptionRes = R.string.reels_desc_fbl_short,
        isMandatory = true,
    ),
    FBL_FULL(
        key = "fbl_full",
        group = ReelsGroupId.FACEBOOK_LITE,
        title = "Full-length videos",
        descriptionRes = R.string.reels_desc_optional,
        isMandatory = false,
    ),
    IG_REELS(
        key = "ig_reels",
        group = ReelsGroupId.INSTAGRAM,
        title = "Instagram Reels",
        descriptionRes = R.string.reels_desc_ig_reels,
        isMandatory = true,
    ),
    IG_STORIES(
        key = "ig_stories",
        group = ReelsGroupId.INSTAGRAM,
        title = "Instagram Stories",
        descriptionRes = R.string.reels_desc_stories,
        isMandatory = false,
    ),
    YT_SHORTS(
        key = "yt_shorts",
        group = ReelsGroupId.YOUTUBE,
        title = "YouTube Shorts",
        descriptionRes = R.string.reels_desc_yt_shorts,
        isMandatory = true,
    ),
    YT_COMMENTS(
        key = "yt_comments",
        group = ReelsGroupId.YOUTUBE,
        title = "Comments off",
        descriptionRes = R.string.reels_desc_yt_comments,
        isMandatory = false,
    ),
    TIKTOK_FULL(
        key = "tiktok_full",
        group = ReelsGroupId.TIKTOK,
        title = "TikTok (full app block)",
        descriptionRes = R.string.reels_desc_tiktok_full,
        isMandatory = false,
    ),
}

data class ReelsSurfaceRowUi(
    val rowKey: ReelsSurfaceRowKey,
    val isMandatory: Boolean,
    val enabled: Boolean,
)

data class ReelsGroupUi(
    val group: ReelsGroupId,
    val rows: List<ReelsSurfaceRowUi>,
)

/**
 * Pure JVM-testable builder for the Reels & Shorts settings screen (`02_AppFlow.md` §4,
 * `03_UI_Spec.md` §7.12, `05_Schema.md` §2.1).
 */
object ReelsShortsUiBuilder {

    fun buildGroupsFromJson(
        reelsShortsTogglesJson: String?,
        installedPackages: Set<String>,
    ): List<ReelsGroupUi> {
        val toggles = ReelsShortsConfigParser.parseToggles(reelsShortsTogglesJson)
        return buildGroups(toggles = toggles, installedPackages = installedPackages)
    }

    fun buildGroups(
        toggles: ReelsShortsToggles,
        installedPackages: Set<String>,
    ): List<ReelsGroupUi> {
        return ReelsGroupId.entries
            .filter { group -> group.packages.any { pkg -> pkg in installedPackages } }
            .map { group ->
                val rows = ReelsSurfaceRowKey.entries
                    .filter { it.group == group }
                    .map { rowKey ->
                        ReelsSurfaceRowUi(
                            rowKey = rowKey,
                            isMandatory = rowKey.isMandatory,
                            enabled = if (rowKey.isMandatory) {
                                true
                            } else {
                                isEnabledInToggles(toggles, rowKey)
                            },
                        )
                    }
                ReelsGroupUi(group = group, rows = rows)
            }
    }

    fun resolveInstalledPackageName(
        group: ReelsGroupId,
        installedPackages: Set<String>,
    ): String? = group.packages.firstOrNull { it in installedPackages }

    fun withOptionalToggle(
        toggles: ReelsShortsToggles,
        rowKey: ReelsSurfaceRowKey,
        enabled: Boolean,
    ): ReelsShortsToggles {
        if (rowKey.isMandatory) return toggles
        return when (rowKey) {
            ReelsSurfaceRowKey.FB_FULL -> toggles.copy(fb_full = enabled)
            ReelsSurfaceRowKey.FB_STORIES -> toggles.copy(fb_stories = enabled)
            ReelsSurfaceRowKey.FBL_FULL -> toggles.copy(fbl_full = enabled)
            ReelsSurfaceRowKey.IG_STORIES -> toggles.copy(ig_stories = enabled)
            ReelsSurfaceRowKey.YT_COMMENTS -> toggles.copy(yt_comments = enabled)
            ReelsSurfaceRowKey.TIKTOK_FULL -> toggles.copy(tiktok_full = enabled)
            ReelsSurfaceRowKey.FB_SHORT,
            ReelsSurfaceRowKey.FBL_SHORT,
            ReelsSurfaceRowKey.IG_REELS,
            ReelsSurfaceRowKey.YT_SHORTS -> toggles
        }
    }

    private fun isEnabledInToggles(
        toggles: ReelsShortsToggles,
        rowKey: ReelsSurfaceRowKey,
    ): Boolean = when (rowKey) {
        ReelsSurfaceRowKey.FB_SHORT -> toggles.fb_short
        ReelsSurfaceRowKey.FB_FULL -> toggles.fb_full
        ReelsSurfaceRowKey.FB_STORIES -> toggles.fb_stories
        ReelsSurfaceRowKey.FBL_SHORT -> toggles.fbl_short
        ReelsSurfaceRowKey.FBL_FULL -> toggles.fbl_full
        ReelsSurfaceRowKey.IG_REELS -> toggles.ig_reels
        ReelsSurfaceRowKey.IG_STORIES -> toggles.ig_stories
        ReelsSurfaceRowKey.YT_SHORTS -> toggles.yt_shorts
        ReelsSurfaceRowKey.YT_COMMENTS -> toggles.yt_comments
        ReelsSurfaceRowKey.TIKTOK_FULL -> toggles.tiktok_full
    }
}

object InstalledPackageChecker {
    val ALL_REELS_PACKAGES: Set<String> = ReelsGroupId.entries
        .flatMapTo(mutableSetOf()) { it.packages }

    fun queryInstalledReelsPackages(packageManager: PackageManager): Set<String> {
        val installed = mutableSetOf<String>()
        for (pkg in ALL_REELS_PACKAGES) {
            val found = runCatching {
                packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
                true
            }.getOrDefault(false)
            if (found) {
                installed.add(pkg)
            }
        }
        return installed
    }
}
