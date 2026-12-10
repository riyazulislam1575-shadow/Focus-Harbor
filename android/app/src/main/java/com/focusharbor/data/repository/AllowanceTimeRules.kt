package com.focusharbor.data.repository

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

/** Pure time and metering rules for Pause & Emergency Allowance. */
object AllowanceTimeRules {
    private val resetFormatter = DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT)

    data class MeteringWindow(
        val ownerId: Long,
        val startedElapsedRealtimeMs: Long,
        val startElapsedRealtimeMs: Long,
        val endElapsedRealtimeMs: Long,
    )

    fun normaliseResetTime(raw: String?): String = runCatching {
        LocalTime.parse(raw?.trim().orEmpty(), resetFormatter).format(resetFormatter)
    }.getOrDefault("00:00")

    fun parseResetTime(raw: String?): LocalTime = runCatching {
        LocalTime.parse(raw?.trim().orEmpty(), resetFormatter)
    }.getOrDefault(LocalTime.MIDNIGHT)

    /** First local reset boundary strictly after [anchorAtEpochMs]. */
    fun nextResetAt(
        anchorAtEpochMs: Long,
        resetTime: String,
        zoneId: ZoneId,
    ): Long {
        val time = parseResetTime(resetTime)
        var date = Instant.ofEpochMilli(anchorAtEpochMs).atZone(zoneId).toLocalDate()
        var candidate = resetOn(date, time, zoneId)
        if (candidate <= anchorAtEpochMs) {
            date = date.plusDays(1)
            candidate = resetOn(date, time, zoneId)
        }
        return candidate
    }

    /** Most recent local reset boundary at or before [nowEpochMs]. */
    fun latestResetAtOrBefore(
        nowEpochMs: Long,
        resetTime: String,
        zoneId: ZoneId,
    ): Long {
        val time = parseResetTime(resetTime)
        var date = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId).toLocalDate()
        var candidate = resetOn(date, time, zoneId)
        if (candidate > nowEpochMs) {
            date = date.minusDays(1)
            candidate = resetOn(date, time, zoneId)
        }
        return candidate
    }

    /**
     * A refill requires both clocks to reach the scheduled boundary when they share a boot.
     * The monotonic deadline prevents a manual wall-clock jump forward from creating an early refill.
     */
    fun isResetDue(
        nowWallTimeMs: Long,
        nowElapsedRealtimeMs: Long,
        currentBootCount: Int,
        scheduledBoundaryWallTimeMs: Long,
        scheduleAnchorWallTimeMs: Long,
        scheduleAnchorElapsedRealtimeMs: Long,
        scheduleAnchorBootCount: Int,
    ): Boolean {
        if (nowWallTimeMs < scheduledBoundaryWallTimeMs) return false
        if (scheduleAnchorBootCount == currentBootCount) {
            val expectedElapsedDeadline = scheduleAnchorElapsedRealtimeMs +
                (scheduledBoundaryWallTimeMs - scheduleAnchorWallTimeMs).coerceAtLeast(0L)
            return nowElapsedRealtimeMs >= expectedElapsedDeadline
        }
        return true
    }

    /**
     * Splits elapsed time into non-overlapping pool charges. When two pool actions overlap, the
     * earliest-started action owns the overlapping seconds; their union is charged only once.
     */
    fun allocateMeteredMilliseconds(windows: List<MeteringWindow>): Map<Long, Long> {
        if (windows.isEmpty()) return emptyMap()
        val boundaries = windows
            .flatMap { listOf(it.startElapsedRealtimeMs, it.endElapsedRealtimeMs) }
            .distinct()
            .sorted()
        if (boundaries.size < 2) return emptyMap()

        val allocated = mutableMapOf<Long, Long>()
        for (index in 0 until boundaries.lastIndex) {
            val start = boundaries[index]
            val end = boundaries[index + 1]
            if (end <= start) continue
            val owner = windows
                .asSequence()
                .filter { it.startElapsedRealtimeMs <= start && it.endElapsedRealtimeMs >= end }
                .minWithOrNull(
                    compareBy<MeteringWindow> { it.startedElapsedRealtimeMs }
                        .thenBy { it.ownerId },
                ) ?: continue
            allocated[owner.ownerId] = (allocated[owner.ownerId] ?: 0L) + (end - start)
        }
        return allocated
    }

    fun unionDurationMs(windows: List<MeteringWindow>): Long =
        allocateMeteredMilliseconds(windows).values.sum()

    private fun resetOn(date: LocalDate, time: LocalTime, zoneId: ZoneId): Long =
        LocalDateTime.of(date, time).atZone(zoneId).toInstant().toEpochMilli()
}
