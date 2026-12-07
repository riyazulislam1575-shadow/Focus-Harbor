package com.focusharbor.platform

import com.focusharbor.ui.home.formatTrendPillLabel
import com.focusharbor.ui.setup.SetupFlowRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageAccessTest {

    @Test
    fun usageAccessIsNeverPartOfSetupGateOrTamperDetection() {
        val allRequiredPassWithoutUsage = ProtectionEnvironmentStatus(
            privateDnsActive = true,
            privateDnsHostname = "family.adguard-dns.com",
            hasActiveNetwork = true,
            displayOverOtherAppsGranted = true,
            accessibilityGranted = true,
            accessibilityRunning = true,
            ignoringBatteryOptimizations = false,
            usageAccessGranted = false,
        )

        assertTrue(allRequiredPassWithoutUsage.allVerificationChecksPass)
        assertNull(ProtectionMonitor.detectTamperCause(allRequiredPassWithoutUsage))
        assertNull(SetupFlowRules.firstFailingVerificationStep(allRequiredPassWithoutUsage))
        assertTrue(
            SetupFlowRules.canAdvanceFromStep(
                step = SetupFlowRules.STEP_VERIFICATION,
                environment = allRequiredPassWithoutUsage,
                batteryAck = true,
            ),
        )
        assertTrue(
            SetupFlowRules.canAdvanceFromStep(
                step = SetupFlowRules.STEP_ENABLE,
                environment = allRequiredPassWithoutUsage,
                batteryAck = true,
            ),
        )
    }

    @Test
    fun heroSummaryShowsZeroAndNoFakeTrendsWhenUsageAccessIsNotGranted() {
        val summary = UsageStatsReader.computeHeroUsageSummary(
            usageAccessGranted = false,
            todaySeconds = 4_200L,
            yesterdaySeconds = 3_600L,
            timeSavedTodaySeconds = 900L,
            hasAnyRecordedUsage = true,
        )

        assertFalse(summary.usageAccessGranted)
        assertEquals(0L, summary.todayScreenTimeSeconds)
        assertEquals(0L, summary.yesterdayScreenTimeSeconds)
        assertEquals(900L, summary.timeSavedTodaySeconds)
        assertFalse(summary.isFirstRun)
        assertNull(summary.trendPercent)
    }

    @Test
    fun heroSummaryDistinguishesFirstRunNoYesterdayAndTrendsWhenGranted() {
        val firstRun = UsageStatsReader.computeHeroUsageSummary(
            usageAccessGranted = true,
            todaySeconds = 0L,
            yesterdaySeconds = 0L,
            timeSavedTodaySeconds = 0L,
            hasAnyRecordedUsage = false,
        )
        assertTrue(firstRun.isFirstRun)
        assertNull(firstRun.trendPercent)

        val noYesterday = UsageStatsReader.computeHeroUsageSummary(
            usageAccessGranted = true,
            todaySeconds = 1_800L,
            yesterdaySeconds = 0L,
            timeSavedTodaySeconds = 0L,
            hasAnyRecordedUsage = true,
        )
        assertFalse(noYesterday.isFirstRun)
        assertNull(noYesterday.trendPercent)

        val downDay = UsageStatsReader.computeHeroUsageSummary(
            usageAccessGranted = true,
            todaySeconds = 5_400L,
            yesterdaySeconds = 7_200L,
            timeSavedTodaySeconds = 600L,
            hasAnyRecordedUsage = true,
        )
        assertEquals(25, downDay.trendPercent)

        val upDay = UsageStatsReader.computeHeroUsageSummary(
            usageAccessGranted = true,
            todaySeconds = 5_400L,
            yesterdaySeconds = 3_600L,
            timeSavedTodaySeconds = 0L,
            hasAnyRecordedUsage = true,
        )
        assertEquals(-50, upDay.trendPercent)
    }

    @Test
    fun foregroundAccumulatorExcludesSelfPackageAndPairsIntervalsCleanly() {
        val windowStart = 1_000_000L
        val windowEnd = 1_500_000L
        val events = listOf(
            // Own package must always be excluded
            RawUsageEvent("com.focusharbor", 1_010_000L, isForegroundResumed = true, isForegroundPaused = false),
            RawUsageEvent("com.focusharbor", 1_110_000L, isForegroundResumed = false, isForegroundPaused = true),
            // Unmatched stray pause ignored
            RawUsageEvent("com.example.video", 1_020_000L, isForegroundResumed = false, isForegroundPaused = true),
            // 90s session
            RawUsageEvent("com.example.video", 1_100_000L, isForegroundResumed = true, isForegroundPaused = false),
            RawUsageEvent("com.example.video", 1_190_000L, isForegroundResumed = false, isForegroundPaused = true),
            // Still-open 100s session closed at windowEnd
            RawUsageEvent("com.example.reader", 1_400_000L, isForegroundResumed = true, isForegroundPaused = false),
        )

        val byPkg = UsageStatsReader.accumulateForegroundSecondsByPackage(
            events = events,
            windowStartMillis = windowStart,
            windowEndMillis = windowEnd,
            excludedPackageName = "com.focusharbor",
        )

        assertEquals(null, byPkg["com.focusharbor"])
        assertEquals(90L, byPkg["com.example.video"])
        assertEquals(100L, byPkg["com.example.reader"])
    }

    @Test
    fun formatHoursMinutesMatchesPrototypeFmtHmRules() {
        assertEquals("0m", UsageStatsReader.formatHoursMinutes(0L))
        assertEquals("1m", UsageStatsReader.formatHoursMinutes(60L))
        assertEquals("1h 50m", UsageStatsReader.formatHoursMinutes(6_600L))
        assertEquals("2h", UsageStatsReader.formatHoursMinutes(7_200L))
        assertEquals("1h", UsageStatsReader.formatHoursMinutes(3_590L))
    }

    @Test
    fun formatTrendPillLabelAlwaysIncludesPercentSign() {
        assertEquals("61%", formatTrendPillLabel(61))
        assertEquals("12%", formatTrendPillLabel(-12))
        assertEquals("0%", formatTrendPillLabel(0))
    }
}
