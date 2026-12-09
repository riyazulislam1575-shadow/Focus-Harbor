package com.focusharbor.data.repository

import java.time.DayOfWeek

/**
 * Canonical UI week order (`D-125`): the week starts on Saturday and ends on Friday,
 * while persisted `activeDays` values remain prototype day indices (`0 = Sunday .. 6 = Saturday`).
 */
object WeekOrder {
    val FIRST_DAY: DayOfWeek = DayOfWeek.SATURDAY
    val PROTOTYPE_DAY_ORDER: List<Int> = listOf(6, 0, 1, 2, 3, 4, 5)
}
