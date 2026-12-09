package com.focusharbor.data.repository

import com.focusharbor.service.accessibility.AccessibilitySurfaceDetector

/**
 * Agent-chosen package mapping for Focus Profile templates (`06_Plan.md` Task 2.6, `core.js` L59–62).
 * Prototype uses abstract IDs (`instagram`, `facebook`, `browser`, ...); this table resolves them
 * to real Android package names filtered strictly to installed non-system packages.
 */
object ProfileTemplates {

    const val TEMPLATE_STUDENT = "student"
    const val TEMPLATE_PRODUCTIVITY = "productivity"
    const val TEMPLATE_NIGHT = "night"
    const val TEMPLATE_CUSTOM = "custom"

    const val PACKAGE_INSTAGRAM = AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM
    const val PACKAGE_FACEBOOK = AccessibilitySurfaceDetector.PACKAGE_FACEBOOK
    const val PACKAGE_FACEBOOK_LITE = AccessibilitySurfaceDetector.PACKAGE_FACEBOOK_LITE
    const val PACKAGE_X = "com.twitter.android"
    const val PACKAGE_REDDIT = "com.reddit.frontpage"
    const val PACKAGE_LINKEDIN = "com.linkedin.android"
    const val PACKAGE_SNAPCHAT = "com.snapchat.android"

    const val PACKAGE_YOUTUBE = AccessibilitySurfaceDetector.PACKAGE_YOUTUBE
    const val PACKAGE_LUDO_KING = "com.ludo.king"
    const val PACKAGE_WHATSAPP = "com.whatsapp"

    val SOCIAL_PACKAGES: List<String> = listOf(
        PACKAGE_INSTAGRAM,
        PACKAGE_FACEBOOK,
        PACKAGE_FACEBOOK_LITE,
        PACKAGE_X,
        PACKAGE_REDDIT,
        PACKAGE_LINKEDIN,
        PACKAGE_SNAPCHAT,
    )

    val VIDEO_PACKAGES: List<String> = buildList {
        add(PACKAGE_YOUTUBE)
        addAll(AccessibilitySurfaceDetector.TIKTOK_PACKAGES)
    }

    val GAME_PACKAGES: List<String> = listOf(
        PACKAGE_LUDO_KING,
    )

    val MESSAGING_PACKAGES: List<String> = listOf(
        PACKAGE_WHATSAPP,
    )

    fun packagesForTemplate(
        template: String,
        installedPackages: Set<String>,
        browserPackages: Set<String> = emptySet(),
        systemPackages: Set<String> = emptySet(),
        ownPackageName: String = "",
    ): List<String> {
        val staticCandidates = when (template) {
            TEMPLATE_STUDENT -> SOCIAL_PACKAGES + VIDEO_PACKAGES + GAME_PACKAGES
            TEMPLATE_PRODUCTIVITY -> SOCIAL_PACKAGES + VIDEO_PACKAGES
            TEMPLATE_NIGHT -> SOCIAL_PACKAGES + VIDEO_PACKAGES + GAME_PACKAGES + MESSAGING_PACKAGES
            TEMPLATE_CUSTOM -> emptyList()
            else -> emptyList()
        }

        val resolvedStatic = staticCandidates.filter { pkg ->
            pkg in installedPackages &&
                pkg !in systemPackages &&
                (ownPackageName.isBlank() || pkg != ownPackageName)
        }

        val resolvedBrowsers = if (template == TEMPLATE_NIGHT) {
            browserPackages.filter { pkg ->
                pkg.isNotBlank() &&
                    pkg !in systemPackages &&
                    (ownPackageName.isBlank() || pkg != ownPackageName)
            }
        } else {
            emptyList()
        }

        return (resolvedStatic + resolvedBrowsers).distinct()
    }
}
