package com.focusharbor.service.accessibility

import com.focusharbor.data.db.entity.ScheduleEntity
import com.focusharbor.data.repository.ScheduleRepository
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Pure JVM-testable Focus Profile schedule evaluation (`02_AppFlow.md` §7, `views1.js` L45–60 & L201–209):
 * - Evaluates regular weekly windows (including overnight windows where `end < start`) and temporary dates.
 * - Implements "Most Restrictive Rule Wins": union of blocked apps across all active profiles,
 *   minus globally whitelisted apps and system apps.
 * - Computes the next schedule boundary for exact coroutine re-evaluation without polling.
 */
object ActiveProfilePolicy {

    fun parseMinutes(hhmm: String): Int? {
        val parts = hhmm.trim().split(':')
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
    }

    fun parseLocalTime(hhmm: String): LocalTime? {
        val minutes = parseMinutes(hhmm) ?: return null
        return LocalTime.of(minutes / 60, minutes % 60)
    }

    /** Prototype day-of-week index: `0 = Sunday .. 6 = Saturday`. */
    fun prototypeDayIndex(dayOfWeek: DayOfWeek): Int = dayOfWeek.value % 7

    fun isActiveNow(
        schedule: ScheduleEntity,
        dateTime: LocalDateTime,
    ): Boolean {
        if (!schedule.isActive) return false
        val startMin = parseMinutes(schedule.startTime) ?: return false
        val endMin = parseMinutes(schedule.endTime) ?: return false
        val currentMin = dateTime.hour * 60 + dateTime.minute

        val inWindow = if (startMin <= endMin) {
            currentMin in startMin until endMin
        } else {
            currentMin >= startMin || currentMin < endMin
        }
        if (!inWindow) return false

        return if (schedule.type == ScheduleRepository.TYPE_TEMPORARY) {
            val todayKey = dateTime.toLocalDate().toString()
            val yesterdayKey = dateTime.toLocalDate().minusDays(1).toString()
            schedule.date == todayKey ||
                (startMin > endMin && currentMin < endMin && schedule.date == yesterdayKey)
        } else {
            val todayProtoDay = prototypeDayIndex(dateTime.dayOfWeek)
            todayProtoDay in ScheduleRepository.decodeActiveDays(schedule.activeDays)
        }
    }

    fun activeSchedules(
        schedules: List<ScheduleEntity>,
        dateTime: LocalDateTime,
        bypassedProfileIds: Set<String> = emptySet(),
    ): List<ScheduleEntity> =
        schedules.filter { schedule ->
            schedule.id !in bypassedProfileIds && isActiveNow(schedule, dateTime)
        }

    /**
     * "Most Restrictive Rule Wins" (`02_AppFlow.md` §7):
     * Union of `apps` across all currently active profiles, excluding globally whitelisted
     * packages and never-blocked system packages.
     */
    fun blockedPackageUnion(
        activeSchedules: List<ScheduleEntity>,
        whitelistedPackages: Set<String>,
        systemPackages: Set<String> = emptySet(),
    ): Set<String> {
        if (activeSchedules.isEmpty()) return emptySet()
        val union = linkedSetOf<String>()
        for (schedule in activeSchedules) {
            for (pkg in ScheduleRepository.decodeApps(schedule.apps)) {
                if (pkg !in whitelistedPackages && pkg !in systemPackages) {
                    union.add(pkg)
                }
            }
        }
        return union
    }

    fun findBlockingSchedule(
        packageName: String,
        schedules: List<ScheduleEntity>,
        dateTime: LocalDateTime,
        whitelistedPackages: Set<String>,
        systemPackages: Set<String> = emptySet(),
        bypassedProfileIds: Set<String> = emptySet(),
    ): ScheduleEntity? {
        if (packageName.isBlank() || packageName in systemPackages || packageName in whitelistedPackages) {
            return null
        }
        val active = ScheduleRepository.sortProfiles(
            activeSchedules(schedules, dateTime, bypassedProfileIds),
        )
        return active.firstOrNull { schedule ->
            packageName in ScheduleRepository.decodeApps(schedule.apps)
        }
    }

    fun isPackageBlockedByProfiles(
        packageName: String,
        schedules: List<ScheduleEntity>,
        dateTime: LocalDateTime,
        whitelistedPackages: Set<String>,
        systemPackages: Set<String> = emptySet(),
        bypassedProfileIds: Set<String> = emptySet(),
    ): Boolean = findBlockingSchedule(
        packageName = packageName,
        schedules = schedules,
        dateTime = dateTime,
        whitelistedPackages = whitelistedPackages,
        systemPackages = systemPackages,
        bypassedProfileIds = bypassedProfileIds,
    ) != null

    fun nextBoundary(
        dateTime: LocalDateTime,
        schedules: List<ScheduleEntity>,
    ): LocalDateTime? {
        var earliest: LocalDateTime? = null

        fun consider(candidate: LocalDateTime) {
            if (candidate.isAfter(dateTime)) {
                if (earliest == null || candidate.isBefore(earliest)) {
                    earliest = candidate
                }
            }
        }

        val today = dateTime.toLocalDate()
        for (schedule in schedules) {
            if (!schedule.isActive) continue
            val startTime = parseLocalTime(schedule.startTime) ?: continue
            val endTime = parseLocalTime(schedule.endTime) ?: continue
            val crossesMidnight = startTime.isAfter(endTime)

            if (schedule.type == ScheduleRepository.TYPE_TEMPORARY) {
                val targetDate = schedule.date?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    ?: continue
                consider(targetDate.atTime(startTime))
                if (crossesMidnight) {
                    consider(targetDate.plusDays(1).atTime(endTime))
                } else {
                    consider(targetDate.atTime(endTime))
                }
            } else {
                val activeDays = ScheduleRepository.decodeActiveDays(schedule.activeDays).toSet()
                if (activeDays.isEmpty()) continue
                for (offset in 0L..7L) {
                    val date = today.plusDays(offset)
                    if (prototypeDayIndex(date.dayOfWeek) !in activeDays) continue
                    consider(date.atTime(startTime))
                    if (crossesMidnight) {
                        val nextDayActive = prototypeDayIndex(date.plusDays(1).dayOfWeek) in activeDays
                        if (nextDayActive) consider(date.plusDays(1).atTime(endTime))
                        else consider(date.plusDays(1).atStartOfDay())
                    } else {
                        consider(date.atTime(endTime))
                    }
                }
            }
        }
        return earliest
    }
}
