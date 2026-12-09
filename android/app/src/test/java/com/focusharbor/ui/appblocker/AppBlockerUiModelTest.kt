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
    fun timeFormattingHandlesHoursAndMinutes() {
        assertEquals("0m", AppBlockerUiBuilder.formatUsedTime(0))
        assertEquals("45m", AppBlockerUiBuilder.formatUsedTime(45))
        assertEquals("1h 15m", AppBlockerUiBuilder.formatUsedTime(75))
        assertEquals("3h 0m", AppBlockerUiBuilder.formatUsedTime(180))
    }
}
