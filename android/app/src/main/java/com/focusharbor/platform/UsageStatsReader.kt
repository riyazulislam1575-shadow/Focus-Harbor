package com.focusharbor.platform

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

data class HomeUsageSummary(
    val usageAccessGranted: Boolean,
    val todayScreenTimeSeconds: Long,
    val yesterdayScreenTimeSeconds: Long,
    val timeSavedTodaySeconds: Long,
    val isFirstRun: Boolean,
    val trendPercent: Int?,
)

data class AppUsageSummaryItem(
    val packageName: String,
    val appLabel: String,
    val foregroundSeconds: Long,
)

data class DailyUsageBreakdown(
    val usageAccessGranted: Boolean,
    val todayTotalSeconds: Long,
    val yesterdayTotalSeconds: Long,
    val topApps: List<AppUsageSummaryItem>,
)

data class RawUsageEvent(
    val packageName: String,
    val timestampMillis: Long,
    val isForegroundResumed: Boolean,
    val isForegroundPaused: Boolean,
)

/**
 * Reads genuine on-device screen time from Android's `UsageStatsManager` (`02_AppFlow.md` §2b, §2h, §13).
 * When Usage Access (`PACKAGE_USAGE_STATS`) is not granted, never fabricates stats and returns a clean
 * ungranted summary so Home and Reports show the lazy inline prompt.
 */
object UsageStatsReader {

    fun readTodayAndYesterdayUsage(
        context: Context,
        timeSavedTodaySeconds: Long = 0L,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Pair<HomeUsageSummary, DailyUsageBreakdown> {
        val granted = ProtectionStatusChecker.isUsageAccessGranted(context)
        if (!granted) {
            return Pair(
                computeHeroUsageSummary(
                    usageAccessGranted = false,
                    todaySeconds = 0L,
                    yesterdaySeconds = 0L,
                    timeSavedTodaySeconds = timeSavedTodaySeconds,
                    hasAnyRecordedUsage = false,
                ),
                DailyUsageBreakdown(
                    usageAccessGranted = false,
                    todayTotalSeconds = 0L,
                    yesterdayTotalSeconds = 0L,
                    topApps = emptyList(),
                ),
            )
        }

        val todayDate = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val todayStartMillis = todayDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val yesterdayStartMillis = todayDate.minusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()

        val events = queryRawEvents(
            context = context,
            beginMillis = yesterdayStartMillis,
            endMillis = nowMillis,
        )

        val yesterdayByPackage = accumulateForegroundSecondsByPackage(
            events = events,
            windowStartMillis = yesterdayStartMillis,
            windowEndMillis = todayStartMillis,
            excludedPackageName = context.packageName,
        )
        val todayByPackage = accumulateForegroundSecondsByPackage(
            events = events,
            windowStartMillis = todayStartMillis,
            windowEndMillis = nowMillis,
            excludedPackageName = context.packageName,
        )

        val todayTotalSeconds = todayByPackage.values.sum()
        val yesterdayTotalSeconds = yesterdayByPackage.values.sum()
        val hasAnyUsage = todayByPackage.isNotEmpty() || yesterdayByPackage.isNotEmpty()

        val packageManager = context.packageManager
        val topApps = todayByPackage.entries
            .sortedByDescending { it.value }
            .take(10)
            .map { (pkg, seconds) ->
                val label = runCatching {
                    val info = packageManager.getApplicationInfo(pkg, 0)
                    packageManager.getApplicationLabel(info).toString()
                }.getOrElse { pkg }
                AppUsageSummaryItem(
                    packageName = pkg,
                    appLabel = label,
                    foregroundSeconds = seconds,
                )
            }

        val heroSummary = computeHeroUsageSummary(
            usageAccessGranted = true,
            todaySeconds = todayTotalSeconds,
            yesterdaySeconds = yesterdayTotalSeconds,
            timeSavedTodaySeconds = timeSavedTodaySeconds,
            hasAnyRecordedUsage = hasAnyUsage,
        )
        val breakdown = DailyUsageBreakdown(
            usageAccessGranted = true,
            todayTotalSeconds = todayTotalSeconds,
            yesterdayTotalSeconds = yesterdayTotalSeconds,
            topApps = topApps,
        )
        return Pair(heroSummary, breakdown)
    }

    /**
     * Pure calculation matching `prototype/parts/views1.js` L77 & L93:
     * - `isFirstRun` only while granted and zero usage has been seen yet across today/yesterday
     * - `trendPercent = round((1 - today / yesterday) * 100)` when `yesterday > 0`
     *   (>= 0 means less screen time than yesterday -> green down-arrow pill; < 0 -> red up-arrow pill)
     */
    fun computeHeroUsageSummary(
        usageAccessGranted: Boolean,
        todaySeconds: Long,
        yesterdaySeconds: Long,
        timeSavedTodaySeconds: Long,
        hasAnyRecordedUsage: Boolean,
    ): HomeUsageSummary {
        val safeSaved = timeSavedTodaySeconds.coerceAtLeast(0L)
        if (!usageAccessGranted) {
            return HomeUsageSummary(
                usageAccessGranted = false,
                todayScreenTimeSeconds = 0L,
                yesterdayScreenTimeSeconds = 0L,
                timeSavedTodaySeconds = safeSaved,
                isFirstRun = false,
                trendPercent = null,
            )
        }

        val safeToday = todaySeconds.coerceAtLeast(0L)
        val safeYesterday = yesterdaySeconds.coerceAtLeast(0L)
        val firstRun = !hasAnyRecordedUsage && safeToday == 0L && safeYesterday == 0L
        val trend = if (!firstRun && safeYesterday > 0L) {
            Math.round((1.0 - safeToday.toDouble() / safeYesterday.toDouble()) * 100.0).toInt()
        } else {
            null
        }

        return HomeUsageSummary(
            usageAccessGranted = true,
            todayScreenTimeSeconds = safeToday,
            yesterdayScreenTimeSeconds = safeYesterday,
            timeSavedTodaySeconds = safeSaved,
            isFirstRun = firstRun,
            trendPercent = trend,
        )
    }

    /**
     * Accumulates foreground seconds per package inside `[windowStartMillis, windowEndMillis]`.
     * Excludes Focus Harbor itself (`excludedPackageName`) and unclosed noise before the first resume.
     */
    fun accumulateForegroundSecondsByPackage(
        events: List<RawUsageEvent>,
        windowStartMillis: Long,
        windowEndMillis: Long,
        excludedPackageName: String,
    ): Map<String, Long> {
        if (windowEndMillis <= windowStartMillis) return emptyMap()

        val millisByPackage = LinkedHashMap<String, Long>()
        val openStartByPackage = LinkedHashMap<String, Long>()

        val sorted = events.sortedBy { it.timestampMillis }
        for (event in sorted) {
            if (event.timestampMillis < windowStartMillis || event.timestampMillis > windowEndMillis) {
                continue
            }
            val pkg = event.packageName
            if (pkg.isBlank() || pkg == excludedPackageName) continue

            if (event.isForegroundResumed) {
                openStartByPackage.putIfAbsent(pkg, event.timestampMillis)
            } else if (event.isForegroundPaused) {
                val start = openStartByPackage.remove(pkg) ?: continue
                val delta = (event.timestampMillis - start).coerceAtLeast(0L)
                if (delta > 0L) {
                    millisByPackage[pkg] = (millisByPackage[pkg] ?: 0L) + delta
                }
            }
        }

        for ((pkg, start) in openStartByPackage) {
            val delta = (windowEndMillis - start).coerceAtLeast(0L)
            if (delta > 0L) {
                millisByPackage[pkg] = (millisByPackage[pkg] ?: 0L) + delta
            }
        }

        return millisByPackage
            .mapValues { (_, millis) -> millis / 1000L }
            .filterValues { it > 0L }
    }

    /**
     * Exact equivalent of `fmtHM(sec)` in `prototype/parts/core.js` L21.
     */
    fun formatHoursMinutes(totalSeconds: Long): String {
        val clamped = totalSeconds.coerceAtLeast(0L)
        var hours = clamped / 3600L
        var minutes = ((clamped % 3600L).toDouble() / 60.0).roundToInt()
        if (minutes >= 60) {
            hours += 1L
            minutes -= 60
        }
        return when {
            hours > 0L && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0L -> "${hours}h"
            else -> "${minutes}m"
        }
    }

    private fun queryRawEvents(
        context: Context,
        beginMillis: Long,
        endMillis: Long,
    ): List<RawUsageEvent> = runCatching {
        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return@runCatching emptyList()
        val usageEvents = usageStatsManager.queryEvents(beginMillis, endMillis)
            ?: return@runCatching emptyList()

        val result = ArrayList<RawUsageEvent>()
        val event = UsageEvents.Event()
        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            val isResumed = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            val isPaused = event.eventType == UsageEvents.Event.ACTIVITY_PAUSED ||
                event.eventType == UsageEvents.Event.ACTIVITY_STOPPED
            if (isResumed || isPaused) {
                result.add(
                    RawUsageEvent(
                        packageName = event.packageName.orEmpty(),
                        timestampMillis = event.timeStamp,
                        isForegroundResumed = isResumed,
                        isForegroundPaused = isPaused,
                    ),
                )
            }
        }
        result
    }.getOrDefault(emptyList())
}
