package com.focusharbor.service.accessibility

import com.focusharbor.data.db.entity.TrackedAppEntity
import com.focusharbor.data.repository.AppBlockRulesRepository
import org.junit.Assert.assertEquals
import org.junit.Test

class AppBlockPolicyTest {

    @Test
    fun nullRuleOrNoneOrWhitelistReturnsNoneEvenWhenUsageHigh() {
        assertEquals(
            AppBlockDecision.None,
            AppBlockPolicy.evaluate(rule = null, usedMinutesToday = 120),
        )
        assertEquals(
            AppBlockDecision.None,
            AppBlockPolicy.evaluate(
                rule = TrackedAppEntity(
                    packageName = "com.example.app",
                    displayName = "Example",
                    blockMode = AppBlockRulesRepository.BLOCK_MODE_NONE,
                ),
                usedMinutesToday = 180,
            ),
        )
        assertEquals(
            AppBlockDecision.None,
            AppBlockPolicy.evaluate(
                rule = TrackedAppEntity(
                    packageName = "com.google.android.gm",
                    displayName = "Gmail",
                    blockMode = AppBlockRulesRepository.BLOCK_MODE_WHITELIST,
                ),
                usedMinutesToday = 240,
            ),
        )
    }

    @Test
    fun systemCategoryNeverBlocksOrWarns() {
        val systemRule = TrackedAppEntity(
            packageName = "com.android.dialer",
            displayName = "Phone",
            blockMode = AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK,
            category = AppBlockRulesRepository.CATEGORY_SYSTEM,
        )
        assertEquals(
            AppBlockDecision.None,
            AppBlockPolicy.evaluate(rule = systemRule, usedMinutesToday = 60),
        )
    }

    @Test
    fun fullBlockReturnsBlockedUnlessTempUnlocked() {
        val fullBlockRule = TrackedAppEntity(
            packageName = "com.instagram.android",
            displayName = "Instagram",
            blockMode = AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK,
        )
        assertEquals(
            AppBlockDecision.Blocked(AppBlockReason.FULL_BLOCK),
            AppBlockPolicy.evaluate(rule = fullBlockRule, usedMinutesToday = 0, tempUnlocked = false),
        )
        assertEquals(
            AppBlockDecision.None,
            AppBlockPolicy.evaluate(rule = fullBlockRule, usedMinutesToday = 45, tempUnlocked = true),
        )
    }

    @Test
    fun appBlockerTemporaryUnlockDoesNotLiftAnActiveFocusProfileBlock() {
        val rule = TrackedAppEntity(
            packageName = "com.instagram.android",
            displayName = "Instagram",
            blockMode = AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK,
        )

        val perAppDecision = AppBlockPolicy.evaluate(
            rule = rule,
            usedMinutesToday = 0,
            tempUnlocked = true,
        )

        assertEquals(AppBlockDecision.None, perAppDecision)
        assertEquals(
            AppBlockDecision.Blocked(AppBlockReason.FOCUS_PROFILE),
            AppBlockPolicy.applyFocusProfileBlock(
                appBlockDecision = perAppDecision,
                focusProfileBlocksPackage = true,
            ),
        )
    }

    @Test
    fun timeLimitBoundariesEvaluateNoneWarningAndBlocked() {
        val limitRule = TrackedAppEntity(
            packageName = "com.google.android.youtube",
            displayName = "YouTube",
            blockMode = AppBlockRulesRepository.BLOCK_MODE_TIME_LIMIT,
            dailyLimitMinutes = 30,
        )

        // 24m used -> 6m remaining (> 5m warning window) -> None
        assertEquals(
            AppBlockDecision.None,
            AppBlockPolicy.evaluate(rule = limitRule, usedMinutesToday = 24),
        )
        // 25m used -> 5m remaining -> Warning(5)
        assertEquals(
            AppBlockDecision.Warning(remainingMinutes = 5),
            AppBlockPolicy.evaluate(rule = limitRule, usedMinutesToday = 25),
        )
        // 29m used -> 1m remaining -> Warning(1)
        assertEquals(
            AppBlockDecision.Warning(remainingMinutes = 1),
            AppBlockPolicy.evaluate(rule = limitRule, usedMinutesToday = 29),
        )
        // 30m used -> 0m remaining -> Blocked(LIMIT_REACHED)
        assertEquals(
            AppBlockDecision.Blocked(AppBlockReason.LIMIT_REACHED),
            AppBlockPolicy.evaluate(rule = limitRule, usedMinutesToday = 30),
        )
        // Over limit -> Blocked(LIMIT_REACHED)
        assertEquals(
            AppBlockDecision.Blocked(AppBlockReason.LIMIT_REACHED),
            AppBlockPolicy.evaluate(rule = limitRule, usedMinutesToday = 75),
        )
        // Temp unlocked bypasses both Warning and Blocked
        assertEquals(
            AppBlockDecision.None,
            AppBlockPolicy.evaluate(rule = limitRule, usedMinutesToday = 45, tempUnlocked = true),
        )
    }
}
