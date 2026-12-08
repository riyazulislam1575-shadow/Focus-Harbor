package com.focusharbor.platform

import android.app.usage.UsageStatsManager
import android.content.Context
import java.time.Instant
import java.time.ZoneId

/**
 * Abstraction over today's on-device app foreground usage since local midnight (`02_AppFlow.md` §6).
 */
interface DailyUsageMeter {
    fun usedMinutesToday(packageName: String, nowMillis: Long = System.currentTimeMillis()): Int

    fun usedMinutesByPackageToday(nowMillis: Long = System.currentTimeMillis()): Map<String, Int>
}

/**
 * Queries Android's `UsageStatsManager` (`totalTimeVisible`) for `[local midnight, now]`.
 * Intended to be called on foreground transitions and screen opens rather than a background polling timer,
 * so counts survive process death from the OS usage database itself.
 */
class UsageStatsMeter(
    private val context: Context,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) : DailyUsageMeter {

    override fun usedMinutesToday(packageName: String, nowMillis: Long): Int {
        if (packageName.isBlank()) return 0
        return usedMinutesByPackageToday(nowMillis)[packageName] ?: 0
    }

    override fun usedMinutesByPackageToday(nowMillis: Long): Map<String, Int> {
        if (!ProtectionStatusChecker.isUsageAccessGranted(context)) {
            return emptyMap()
        }
        val midnightMillis = localMidnightMillis(nowMillis = nowMillis, zoneId = zoneId)
        if (nowMillis <= midnightMillis) return emptyMap()

        return runCatching {
            val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return@runCatching emptyMap()
            val stats = manager.queryAndAggregateUsageStats(midnightMillis, nowMillis)
                ?: return@runCatching emptyMap()
            stats.mapValues { (_, usageStats) ->
                (usageStats.totalTimeVisible.coerceAtLeast(0L) / 60_000L).toInt()
            }
        }.getOrDefault(emptyMap())
    }

    companion object {
        fun localMidnightMillis(
            nowMillis: Long,
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): Long {
            val localDate = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
            return localDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        }
    }
}
