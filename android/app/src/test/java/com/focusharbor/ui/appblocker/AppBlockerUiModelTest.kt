package com.focusharbor.ui.appblocker

import com.focusharbor.data.db.entity.TrackedAppEntity
import com.focusharbor.data.repository.AppBlockRulesRepository
import org.junit.Assert.assertEquals
import org.junit.Test

class AppBlockerUiModelTest {

    @Test
    fun headerStatusFollowsSpecificationRules() {
        val noRules = emptyList<TrackedAppEntity>()
        val limitedRule = listOf(
            TrackedAppEntity(
                packageName = "com.example.app",
                displayName = "Example",
                blockMode = AppBlockRulesRepository.BLOCK_MODE_TIME_LIMIT,
                dailyLimitMinutes = 30,
            ),
        )

        // OFF when no app has full_block or time_limit
        assertEquals(
            AppBlockerHeaderStatus.OFF,
            AppBlockerUiBuilder.determineHeaderStatus(
                accessibilityOperational = true,
                protectionEnabled = true,
                rules = noRules,
            ),
        )

        // PERMISSION_REQUIRED when rules exist but accessibility is dead/revoked
        assertEquals(
            AppBlockerHeaderStatus.PERMISSION_REQUIRED,
            AppBlockerUiBuilder.determineHeaderStatus(
                accessibilityOperational = false,
                protectionEnabled = true,
                rules = limitedRule,
            ),
        )

        // ACTIVE when rules exist, accessibility is running, and protection is enabled
        assertEquals(
            AppBlockerHeaderStatus.ACTIVE,
            AppBlockerUiBuilder.determineHeaderStatus(
                accessibilityOperational = true,
                protectionEnabled = true,
                rules = limitedRule,
            ),
        )

        // INACTIVE when rules exist, accessibility is running, but protection is OFF
        assertEquals(
            AppBlockerHeaderStatus.INACTIVE,
            AppBlockerUiBuilder.determineHeaderStatus(
                accessibilityOperational = true,
                protectionEnabled = false,
                rules = limitedRule,
            ),
        )
    }

    @Test
    fun systemAppLazyKeysRemainUniqueWhenMultipleSlotsResolveToTheSamePackage() {
        val sharedDefaultPackage = "com.example.default-app"
        val systemApps = listOf(
            SystemAppItemUi(
                slot = "phone",
                packageName = sharedDefaultPackage,
                displayName = "Phone",
                fallbackAbbr = "PH",
            ),
            SystemAppItemUi(
                slot = "contacts",
                packageName = sharedDefaultPackage,
                displayName = "Contacts",
                fallbackAbbr = "CT",
            ),
        )

        assertEquals(
            listOf("sys-phone", "sys-contacts"),
            systemApps.map { AppBlockerUiBuilder.systemAppLazyKey(it) },
        )
    }

    @Test
    fun configuredAppsShowsFullBlocksAndDailyLimitsButExcludesWhitelistAndNoRule() {
        val rules = listOf(
            TrackedAppEntity(
                packageName = "com.youtube.app",
                displayName = "YouTube",
                blockMode = AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK,
            ),
            TrackedAppEntity(
                packageName = "com.instagram.android",
                displayName = "Instagram",
                blockMode = AppBlockRulesRepository.BLOCK_MODE_TIME_LIMIT,
                dailyLimitMinutes = 60,
            ),
            TrackedAppEntity(
                packageName = "com.google.android.gm",
                displayName = "Gmail",
                blockMode = AppBlockRulesRepository.BLOCK_MODE_WHITELIST,
            ),
            TrackedAppEntity(
                packageName = "com.example.notes",
                displayName = "Notes",
                blockMode = AppBlockRulesRepository.BLOCK_MODE_NONE,
            ),
        )

        val configured = AppBlockerUiBuilder.buildConfiguredApps(
            rules = rules,
            usageMinutesByPackage = mapOf("com.instagram.android" to 15),
        )

        assertEquals(
            listOf("com.instagram.android", "com.youtube.app"),
            configured.map { it.packageName },
        )
        assertEquals(15, configured.first().usedMinutesToday)
        assertEquals(60, configured.first().dailyLimitMinutes)
        assertEquals(25, configured.first().progressPercent)

        val searched = AppBlockerUiBuilder.buildConfiguredApps(
            rules = rules,
            usageMinutesByPackage = emptyMap(),
            searchQuery = "YOU",
        )
        assertEquals(listOf("com.youtube.app"), searched.map { it.packageName })
    }

    @Test
    fun timeFormattingHandlesHoursAndMinutes() {
        assertEquals("0m", AppBlockerUiBuilder.formatUsedTime(0))
        assertEquals("45m", AppBlockerUiBuilder.formatUsedTime(45))
        assertEquals("1h 15m", AppBlockerUiBuilder.formatUsedTime(75))
        assertEquals("3h 0m", AppBlockerUiBuilder.formatUsedTime(180))
    }
}
