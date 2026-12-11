package com.focusharbor.service.accessibility

import com.focusharbor.data.db.entity.ScheduleEntity
import com.focusharbor.data.repository.ProfileTemplates
import com.focusharbor.data.repository.ScheduleRepository
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActiveProfilePolicyTest {

    private fun regularSchedule(
        id: String = "s1",
        start: String,
        end: String,
        days: List<Int>,
        apps: List<String> = listOf("com.instagram.android"),
        enabled: Boolean = true,
    ) = ScheduleEntity(
        id = id,
        name = id,
        fixed = false,
        type = ScheduleRepository.TYPE_REGULAR,
        startTime = start,
        endTime = end,
        activeDays = ScheduleRepository.encodeActiveDays(days),
        date = null,
        template = ProfileTemplates.TEMPLATE_CUSTOM,
        apps = ScheduleRepository.encodeApps(apps),
        silenceNotifications = false,
        honesty = false,
        isActive = enabled,
    )

    private fun temporarySchedule(
        id: String = "tmp1",
        start: String,
        end: String,
        date: String,
        apps: List<String> = listOf("com.instagram.android"),
        enabled: Boolean = true,
    ) = ScheduleEntity(
        id = id,
        name = id,
        fixed = false,
        type = ScheduleRepository.TYPE_TEMPORARY,
        startTime = start,
        endTime = end,
        activeDays = "[]",
        date = date,
        template = ProfileTemplates.TEMPLATE_CUSTOM,
        apps = ScheduleRepository.encodeApps(apps),
        silenceNotifications = false,
        honesty = false,
        isActive = enabled,
    )

    @Test
    fun everyDayWindowAndSpecificDaysEvaluateCorrectly() {
        // Every day 09:00-17:00
        val everyDay = regularSchedule(start = "09:00", end = "17:00", days = listOf(0, 1, 2, 3, 4, 5, 6))
        // 2026-12-09 is Wednesday (proto day 3)
        assertTrue(ActiveProfilePolicy.isActiveNow(everyDay, LocalDateTime.of(2026, 12, 9, 9, 0)))
        assertTrue(ActiveProfilePolicy.isActiveNow(everyDay, LocalDateTime.of(2026, 12, 9, 16, 59)))
        assertFalse(ActiveProfilePolicy.isActiveNow(everyDay, LocalDateTime.of(2026, 12, 9, 17, 0)))
        assertFalse(ActiveProfilePolicy.isActiveNow(everyDay, LocalDateTime.of(2026, 12, 9, 8, 59)))

        // Switched off profile never blocks
        assertFalse(
            ActiveProfilePolicy.isActiveNow(
                everyDay.copy(isActive = false),
                LocalDateTime.of(2026, 12, 9, 12, 0),
            ),
        )

        // Specific days: Sat-Wed = [6, 0, 1, 2, 3]
        val satWed = regularSchedule(start = "21:00", end = "23:00", days = listOf(6, 0, 1, 2, 3))
        // Wednesday (2026-12-09) 21:30 -> active
        assertTrue(ActiveProfilePolicy.isActiveNow(satWed, LocalDateTime.of(2026, 12, 9, 21, 30)))
        // Thursday (2026-12-10) 21:30 -> inactive
        assertFalse(ActiveProfilePolicy.isActiveNow(satWed, LocalDateTime.of(2026, 12, 10, 21, 30)))
        // Saturday (2026-12-12) 21:00 -> active
        assertTrue(ActiveProfilePolicy.isActiveNow(satWed, LocalDateTime.of(2026, 12, 12, 21, 0)))
    }

    @Test
    fun overnightWindowCrossesMidnightOnBothSides() {
        val nightDetox = regularSchedule(
            id = ScheduleRepository.ID_NIGHT,
            start = "23:30",
            end = "06:00",
            days = listOf(0, 1, 2, 3, 4, 5, 6),
        )
        // Before midnight after 23:30
        assertTrue(ActiveProfilePolicy.isActiveNow(nightDetox, LocalDateTime.of(2026, 12, 9, 23, 30)))
        assertTrue(ActiveProfilePolicy.isActiveNow(nightDetox, LocalDateTime.of(2026, 12, 9, 23, 59)))
        // After midnight before 06:00
        assertTrue(ActiveProfilePolicy.isActiveNow(nightDetox, LocalDateTime.of(2026, 12, 10, 0, 0)))
        assertTrue(ActiveProfilePolicy.isActiveNow(nightDetox, LocalDateTime.of(2026, 12, 10, 5, 59)))
        // Outside window
        assertFalse(ActiveProfilePolicy.isActiveNow(nightDetox, LocalDateTime.of(2026, 12, 10, 6, 0)))
        assertFalse(ActiveProfilePolicy.isActiveNow(nightDetox, LocalDateTime.of(2026, 12, 9, 23, 29)))
    }

    @Test
    fun temporaryProfileAppliesOnTargetDateAndNotOtherDays() {
        val temp = temporarySchedule(start = "14:00", end = "18:00", date = "2026-12-15")
        assertTrue(ActiveProfilePolicy.isActiveNow(temp, LocalDateTime.of(2026, 12, 15, 15, 0)))
        assertFalse(ActiveProfilePolicy.isActiveNow(temp, LocalDateTime.of(2026, 12, 14, 15, 0)))
        assertFalse(ActiveProfilePolicy.isActiveNow(temp, LocalDateTime.of(2026, 12, 16, 15, 0)))
    }

    @Test
    fun overlappingUnionWhitelistAndSystemAppRules() {
        val profileA = regularSchedule(
            id = "pA",
            start = "09:00",
            end = "17:00",
            days = listOf(3),
            apps = listOf("com.instagram.android", "com.google.android.gm", "com.android.dialer"),
        )
        val profileB = regularSchedule(
            id = "pB",
            start = "10:00",
            end = "12:00",
            days = listOf(3),
            apps = listOf("com.reddit.frontpage", "com.android.contacts"),
        )
        val now = LocalDateTime.of(2026, 12, 9, 10, 30)
        val active = ActiveProfilePolicy.activeSchedules(listOf(profileA, profileB), now)
        assertEquals(2, active.size)

        val union = ActiveProfilePolicy.blockedPackageUnion(
            activeSchedules = active,
            whitelistedPackages = setOf("com.google.android.gm"),
            systemPackages = setOf("com.android.dialer", "com.android.contacts"),
        )

        // Most restrictive rule wins: both profiles' apps are blocked;
        // whitelist removes only Gmail; system apps are never blocked.
        assertEquals(setOf("com.instagram.android", "com.reddit.frontpage"), union)
    }

    @Test
    fun temporaryBypassSuppressesOnlyThatProfileInsideItsActiveWindow() {
        val profileA = regularSchedule(
            id = "profile-a",
            start = "09:00",
            end = "17:00",
            days = listOf(3),
            apps = listOf("com.instagram.android"),
        )
        val profileB = regularSchedule(
            id = "profile-b",
            start = "10:00",
            end = "12:00",
            days = listOf(3),
            apps = listOf("com.instagram.android", "com.reddit.frontpage"),
        )
        val inWindow = LocalDateTime.of(2026, 12, 9, 10, 30)
        val bypassed = ActiveProfilePolicy.activeSchedules(
            schedules = listOf(profileA, profileB),
            dateTime = inWindow,
            bypassedProfileIds = setOf("profile-a"),
        )

        // The second overlapping profile still blocks the same app: bypass is per-profile, not global.
        assertEquals(listOf("profile-b"), bypassed.map { it.id })
        assertEquals(
            setOf("com.instagram.android", "com.reddit.frontpage"),
            ActiveProfilePolicy.blockedPackageUnion(bypassed, whitelistedPackages = emptySet()),
        )

        // Outside the profile's scheduled window, the bypass cannot make an inactive profile active.
        assertTrue(
            ActiveProfilePolicy.activeSchedules(
                schedules = listOf(profileA, profileB),
                dateTime = LocalDateTime.of(2026, 12, 9, 17, 0),
                bypassedProfileIds = setOf("profile-a"),
            ).isEmpty(),
        )
    }

    @Test
    fun nextBoundaryComputesEarliestUpcomingTransition() {
        val now = LocalDateTime.of(2026, 12, 9, 22, 0) // Wednesday 22:00
        assertNull(ActiveProfilePolicy.nextBoundary(now, emptyList()))

        val disabled = regularSchedule(id = "off", start = "22:30", end = "23:00", days = listOf(3), enabled = false)
        assertNull(ActiveProfilePolicy.nextBoundary(now, listOf(disabled)))

        val night = regularSchedule(id = "night", start = "23:30", end = "06:00", days = listOf(0, 1, 2, 3, 4, 5, 6))
        val student = regularSchedule(id = "student", start = "21:00", end = "23:00", days = listOf(3))

        // Student ends at 23:00 today before Night starts at 23:30
        assertEquals(
            LocalDateTime.of(2026, 12, 9, 23, 0),
            ActiveProfilePolicy.nextBoundary(now, listOf(night, student)),
        )

        // After 23:45 on Wednesday, Night ends at 06:00 on Thursday
        assertEquals(
            LocalDateTime.of(2026, 12, 10, 6, 0),
            ActiveProfilePolicy.nextBoundary(LocalDateTime.of(2026, 12, 9, 23, 45), listOf(night)),
        )

        // Monday-only overnight profile (22:00-02:00, days = [1]) transitions off at Tuesday 00:00
        val monOvernight = regularSchedule(id = "monNight", start = "22:00", end = "02:00", days = listOf(1))
        assertEquals(
            LocalDateTime.of(2026, 12, 8, 0, 0),
            ActiveProfilePolicy.nextBoundary(LocalDateTime.of(2026, 12, 7, 23, 0), listOf(monOvernight)),
        )
    }

    @Test
    fun findBlockingScheduleRespectsSortOrderBypassWhitelistAndSystemApps() {
        val inWindow = LocalDateTime.of(2026, 12, 9, 10, 30)
        val nightBuiltIn = regularSchedule(
            id = ScheduleRepository.ID_NIGHT,
            start = "09:00",
            end = "17:00",
            days = listOf(3),
            apps = listOf("com.instagram.android", "com.android.dialer"),
        )
        val userWork = regularSchedule(
            id = "custom-work",
            start = "10:00",
            end = "12:00",
            days = listOf(3),
            apps = listOf("com.instagram.android"),
        )

        // Built-ins sort deterministically ahead of user profiles in ScheduleRepository.sortProfiles
        val primary = ActiveProfilePolicy.findBlockingSchedule(
            packageName = "com.instagram.android",
            schedules = listOf(userWork, nightBuiltIn),
            dateTime = inWindow,
            whitelistedPackages = emptySet(),
            systemPackages = setOf("com.android.dialer"),
        )
        assertEquals(ScheduleRepository.ID_NIGHT, primary?.id)

        // Bypassing the first active profile still returns the overlapping second blocking profile
        val fallbackAfterBypass = ActiveProfilePolicy.findBlockingSchedule(
            packageName = "com.instagram.android",
            schedules = listOf(userWork, nightBuiltIn),
            dateTime = inWindow,
            whitelistedPackages = emptySet(),
            systemPackages = setOf("com.android.dialer"),
            bypassedProfileIds = setOf(ScheduleRepository.ID_NIGHT),
        )
        assertEquals("custom-work", fallbackAfterBypass?.id)

        // Globally whitelisted or standing system-exempt packages are never blocked
        assertNull(
            ActiveProfilePolicy.findBlockingSchedule(
                packageName = "com.instagram.android",
                schedules = listOf(userWork, nightBuiltIn),
                dateTime = inWindow,
                whitelistedPackages = setOf("com.instagram.android"),
                systemPackages = setOf("com.android.dialer"),
            ),
        )
        assertNull(
            ActiveProfilePolicy.findBlockingSchedule(
                packageName = "com.android.dialer",
                schedules = listOf(userWork, nightBuiltIn),
                dateTime = inWindow,
                whitelistedPackages = emptySet(),
                systemPackages = setOf("com.android.dialer"),
            ),
        )
    }
}
