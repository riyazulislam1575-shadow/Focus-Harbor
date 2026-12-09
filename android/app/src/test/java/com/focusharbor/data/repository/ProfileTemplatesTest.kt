package com.focusharbor.data.repository

import com.focusharbor.service.accessibility.AccessibilitySurfaceDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileTemplatesTest {

    @Test
    fun templatesResolveOnlyInstalledNonSystemPackages() {
        val installed = setOf(
            ProfileTemplates.PACKAGE_INSTAGRAM,
            ProfileTemplates.PACKAGE_YOUTUBE,
            "com.zhiliaoapp.musically",
            ProfileTemplates.PACKAGE_LUDO_KING,
            ProfileTemplates.PACKAGE_WHATSAPP,
            "com.android.dialer",
            "com.android.chrome",
        )
        val browsers = setOf("com.android.chrome", "org.mozilla.firefox")
        val systemPkgs = setOf("com.android.dialer", "com.android.chrome")

        val student = ProfileTemplates.packagesForTemplate(
            template = ProfileTemplates.TEMPLATE_STUDENT,
            installedPackages = installed,
            browserPackages = browsers,
            systemPackages = systemPkgs,
        )
        assertEquals(
            setOf(
                ProfileTemplates.PACKAGE_INSTAGRAM,
                ProfileTemplates.PACKAGE_YOUTUBE,
                "com.zhiliaoapp.musically",
                ProfileTemplates.PACKAGE_LUDO_KING,
            ),
            student.toSet(),
        )
        assertFalse(ProfileTemplates.PACKAGE_WHATSAPP in student)
        assertFalse(ProfileTemplates.PACKAGE_FACEBOOK in student)

        val productivity = ProfileTemplates.packagesForTemplate(
            template = ProfileTemplates.TEMPLATE_PRODUCTIVITY,
            installedPackages = installed,
            browserPackages = browsers,
            systemPackages = systemPkgs,
        )
        assertEquals(
            setOf(
                ProfileTemplates.PACKAGE_INSTAGRAM,
                ProfileTemplates.PACKAGE_YOUTUBE,
                "com.zhiliaoapp.musically",
            ),
            productivity.toSet(),
        )
        assertFalse(ProfileTemplates.PACKAGE_LUDO_KING in productivity)

        val night = ProfileTemplates.packagesForTemplate(
            template = ProfileTemplates.TEMPLATE_NIGHT,
            installedPackages = installed,
            browserPackages = browsers,
            systemPackages = systemPkgs,
        )
        assertTrue(ProfileTemplates.PACKAGE_WHATSAPP in night)
        assertTrue("org.mozilla.firefox" in night)
        // System apps are never included even if present in browserPackages or installedPackages
        assertFalse("com.android.chrome" in night)
        assertFalse("com.android.dialer" in night)

        val custom = ProfileTemplates.packagesForTemplate(
            template = ProfileTemplates.TEMPLATE_CUSTOM,
            installedPackages = installed,
            browserPackages = browsers,
            systemPackages = systemPkgs,
        )
        assertTrue(custom.isEmpty())
    }

    @Test
    fun videoIncludesAllTikTokPackagesWhenInstalled() {
        val installed = AccessibilitySurfaceDetector.TIKTOK_PACKAGES + ProfileTemplates.PACKAGE_YOUTUBE
        val productivity = ProfileTemplates.packagesForTemplate(
            template = ProfileTemplates.TEMPLATE_PRODUCTIVITY,
            installedPackages = installed,
        )
        assertEquals(installed, productivity.toSet())
    }
}
