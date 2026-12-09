package com.focusharbor.ui.focusprofile

import com.focusharbor.data.db.entity.ScheduleEntity
import com.focusharbor.data.repository.ScheduleRepository
import com.focusharbor.data.repository.WeekOrder
import com.focusharbor.service.accessibility.ActiveProfilePolicy
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale

enum class ProfileBadgeKind {
    NONE,
    NOW,
    NEXT,
}

enum class ProfileValidationError {
    EMPTY_NAME,
    NO_ACTIVE_DAYS,
    PAST_OR_MISSING_DATE,
}

data class FocusProfileCardUi(
    val id: String,
    val name: String,
    val isBuiltIn: Boolean,
    val isEnabled: Boolean,
    val isDimmed: Boolean,
    val isTemporary: Boolean,
    val compactSubtitle: String,
    val blockedAppsCount: Int,
    val silenceNotifications: Boolean,
    val honestyReminder: Boolean,
    val badgeKind: ProfileBadgeKind,
    val nextWhenLabel: String?,
)

/**
 * Pure JVM-testable UI helpers for the Focus Profile list & edit sheet (`02_AppFlow.md` §7,
 * `03_UI_Spec.md` §7.3, `views2.js` L304-320, `views1.js` L201-209 & L554-557).
 * Uses ASCII hyphen `-` for ranges (never em dash or en dash per D-123).
 */
object FocusProfileUiBuilder {

    val DEFAULT_EN_MONTH_SHORTS: List<String> = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
    )

    val DEFAULT_EN_DAY_SHORTS: List<String> = listOf(
        "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat",
    )

    val DEFAULT_EN_DAY_LETTERS: List<String> = listOf(
        "S", "M", "T", "W", "T", "F", "S",
    )

    fun formatTimeDisplay(
        hhmm: String,
        is24Hour: Boolean,
        amLabel: String = "AM",
        pmLabel: String = "PM",
    ): String {
        val totalMinutes = ActiveProfilePolicy.parseMinutes(hhmm) ?: return hhmm
        val hour24 = (totalMinutes / 60) % 24
        val minute = totalMinutes % 60
        if (is24Hour) {
            return String.format(Locale.US, "%02d:%02d", hour24, minute)
        }
        val h12 = if (hour24 % 12 == 0) 12 else hour24 % 12
        val suffix = if (hour24 >= 12) pmLabel else amLabel
        return String.format(Locale.US, "%d:%02d %s", h12, minute, suffix)
    }

    /**
     * Collapses active prototype day indices (`0 = Sun .. 6 = Sat`) ordered Saturday-to-Friday
     * (`D-125`: `[6, 0, 1, 2, 3, 4, 5]`) into ranges such as `"Sat-Wed"`, `"Fri-Tue"`, or
     * `"Every day"`, with ASCII hyphen `-` (D-123).
     */
    fun formatDaysSummary(
        days: Collection<Int>,
        dayShortNames: List<String> = DEFAULT_EN_DAY_SHORTS,
        everyDayLabel: String = "Every day",
    ): String {
        val orderedPositions = days
            .filter { it in 0..6 }
            .distinct()
            .map { WeekOrder.PROTOTYPE_DAY_ORDER.indexOf(it) }
            .sorted()
        if (orderedPositions.isEmpty()) return ""
        if (orderedPositions.size == 7) return everyDayLabel

        val runs = mutableListOf<IntArray>()
        for (pos in orderedPositions) {
            val last = runs.lastOrNull()
            if (last != null && pos == last[1] + 1) {
                last[1] = pos
            } else {
                runs += intArrayOf(pos, pos)
            }
        }
        if (runs.size > 1 && runs.first()[0] == 0 && runs.last()[1] == 6) {
            runs.first()[0] = runs.last()[0]
            runs.removeAt(runs.lastIndex)
        }

        return runs.joinToString(", ") { run ->
            val startDay = WeekOrder.PROTOTYPE_DAY_ORDER[run[0]]
            val startName = dayShortNames.getOrElse(startDay) { DEFAULT_EN_DAY_SHORTS[startDay] }
            if (run[0] == run[1]) {
                startName
            } else {
                val endDay = WeekOrder.PROTOTYPE_DAY_ORDER[run[1]]
                val endName = dayShortNames.getOrElse(endDay) { DEFAULT_EN_DAY_SHORTS[endDay] }
                "$startName-$endName"
            }
        }
    }

    fun formatDateDisplay(
        dateIso: String?,
        monthShortNames: List<String> = DEFAULT_EN_MONTH_SHORTS,
        isBengali: Boolean = false,
    ): String {
        if (dateIso.isNullOrBlank()) return ""
        val parsed = runCatching { LocalDate.parse(dateIso.trim()) }.getOrNull() ?: return dateIso
        val monthName = monthShortNames.getOrElse(parsed.monthValue - 1) {
            DEFAULT_EN_MONTH_SHORTS[parsed.monthValue - 1]
        }
        return if (isBengali) {
            "${parsed.dayOfMonth} $monthName ${parsed.year}"
        } else {
            "$monthName ${parsed.dayOfMonth}, ${parsed.year}"
        }
    }

    fun findNextUpcomingSchedule(
        schedules: List<ScheduleEntity>,
        now: LocalDateTime,
        is24Hour: Boolean,
        todayLabel: String = "Today",
        tomorrowLabel: String = "Tomorrow",
        dayShortNames: List<String> = DEFAULT_EN_DAY_SHORTS,
        amLabel: String = "AM",
        pmLabel: String = "PM",
    ): Pair<String, String>? {
        val currentMinutes = now.hour * 60 + now.minute
        val today = now.toLocalDate()
        val todayKey = today.toString()

        var bestId: String? = null
        var bestWhen: String? = null
        var bestDeltaMinutes = Int.MAX_VALUE

        for (sc in ScheduleRepository.sortProfiles(schedules)) {
            if (!sc.isActive) continue
            if (ActiveProfilePolicy.isActiveNow(sc, now)) continue
            val startMinutes = ActiveProfilePolicy.parseMinutes(sc.startTime) ?: continue
            val formattedStart = formatTimeDisplay(sc.startTime, is24Hour, amLabel, pmLabel)

            if (sc.type == ScheduleRepository.TYPE_TEMPORARY) {
                if (sc.date == todayKey && startMinutes > currentMinutes) {
                    val delta = startMinutes - currentMinutes
                    if (delta < bestDeltaMinutes) {
                        bestDeltaMinutes = delta
                        bestId = sc.id
                        bestWhen = "$todayLabel $formattedStart"
                    }
                }
                continue
            }

            val activeDays = ScheduleRepository.decodeActiveDays(sc.activeDays).toSet()
            if (activeDays.isEmpty()) continue
            for (dayOffset in 0..6) {
                val targetDate = today.plusDays(dayOffset.toLong())
                val protoDay = ActiveProfilePolicy.prototypeDayIndex(targetDate.dayOfWeek)
                if (protoDay !in activeDays) continue

                val delta = dayOffset * 1440 + startMinutes - currentMinutes
                if (delta > 0 && delta < bestDeltaMinutes) {
                    bestDeltaMinutes = delta
                    bestId = sc.id
                    bestWhen = when (dayOffset) {
                        0 -> "$todayLabel $formattedStart"
                        1 -> "$tomorrowLabel $formattedStart"
                        else -> {
                            val dayName = dayShortNames.getOrElse(protoDay) { DEFAULT_EN_DAY_SHORTS[protoDay] }
                            "$dayName $formattedStart"
                        }
                    }
                }
                if (delta > 0) break
            }
        }

        return if (bestId != null && bestWhen != null) bestId to bestWhen else null
    }

    fun buildCardList(
        schedules: List<ScheduleEntity>,
        now: LocalDateTime,
        is24Hour: Boolean,
        monthShortNames: List<String> = DEFAULT_EN_MONTH_SHORTS,
        dayShortNames: List<String> = DEFAULT_EN_DAY_SHORTS,
        everyDayLabel: String = "Every day",
        todayLabel: String = "Today",
        tomorrowLabel: String = "Tomorrow",
        amLabel: String = "AM",
        pmLabel: String = "PM",
        isBengali: Boolean = false,
    ): List<FocusProfileCardUi> {
        val sorted = ScheduleRepository.sortProfiles(schedules)
        val nextPair = findNextUpcomingSchedule(
            schedules = sorted,
            now = now,
            is24Hour = is24Hour,
            todayLabel = todayLabel,
            tomorrowLabel = tomorrowLabel,
            dayShortNames = dayShortNames,
            amLabel = amLabel,
            pmLabel = pmLabel,
        )

        return sorted.map { sc ->
            val isTemp = sc.type == ScheduleRepository.TYPE_TEMPORARY
            val whenPart = if (isTemp) {
                formatDateDisplay(sc.date, monthShortNames, isBengali)
            } else {
                formatDaysSummary(
                    days = ScheduleRepository.decodeActiveDays(sc.activeDays),
                    dayShortNames = dayShortNames,
                    everyDayLabel = everyDayLabel,
                )
            }
            val startFmt = formatTimeDisplay(sc.startTime, is24Hour, amLabel, pmLabel)
            val endFmt = formatTimeDisplay(sc.endTime, is24Hour, amLabel, pmLabel)
            val timeRange = "$startFmt - $endFmt"
            val compactSubtitle = if (whenPart.isNotEmpty()) "$whenPart • $timeRange" else timeRange

            val isRunning = ActiveProfilePolicy.isActiveNow(sc, now)
            val badgeKind = when {
                isRunning -> ProfileBadgeKind.NOW
                nextPair?.first == sc.id -> ProfileBadgeKind.NEXT
                else -> ProfileBadgeKind.NONE
            }

            FocusProfileCardUi(
                id = sc.id,
                name = sc.name,
                isBuiltIn = sc.fixed || ScheduleRepository.isBuiltInId(sc.id),
                isEnabled = sc.isActive,
                isDimmed = !sc.isActive,
                isTemporary = isTemp,
                compactSubtitle = compactSubtitle,
                blockedAppsCount = ScheduleRepository.decodeApps(sc.apps).size,
                silenceNotifications = sc.silenceNotifications,
                honestyReminder = sc.honesty,
                badgeKind = badgeKind,
                nextWhenLabel = if (badgeKind == ProfileBadgeKind.NEXT) nextPair?.second else null,
            )
        }
    }

    fun validateDraft(
        name: String,
        type: String,
        activeDays: Collection<Int>,
        dateIso: String?,
        minAllowedDate: LocalDate = LocalDate.now(),
    ): ProfileValidationError? {
        if (name.trim().isEmpty()) {
            return ProfileValidationError.EMPTY_NAME
        }
        if (type == ScheduleRepository.TYPE_TEMPORARY) {
            val parsed = dateIso?.trim()?.takeIf { it.isNotEmpty() }?.let {
                runCatching { LocalDate.parse(it) }.getOrNull()
            }
            if (parsed == null || parsed.isBefore(minAllowedDate)) {
                return ProfileValidationError.PAST_OR_MISSING_DATE
            }
        } else if (activeDays.none { it in 0..6 }) {
            return ProfileValidationError.NO_ACTIVE_DAYS
        }
        return null
    }
}
