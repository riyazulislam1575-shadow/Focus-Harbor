package com.focusharbor.ui.focusprofile

import com.focusharbor.data.db.entity.ScheduleEntity
import com.focusharbor.data.repository.ScheduleRepository
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusProfileUiModelTest {

    @Test
    fun formatDaysSummaryCollapsesRunsWithHyphensAndNeverUsesEnOrEmDash() {
        assertEquals("Sat-Wed", FocusProfileUiBuilder.formatDaysSummary(listOf(6, 0, 1, 2, 3)))
        assertEquals("Mon-Fri", FocusProfileUiBuilder.formatDaysSummary(listOf(1, 2, 3, 4, 5)))
        assertEquals("Fri-Tue", FocusProfileUiBuilder.formatDaysSummary(listOf(5, 6, 0, 1, 2)))
        assertEquals("Fri-Sat", FocusProfileUiBuilder.formatDaysSummary(listOf(5, 6)))
        assertEquals("Sat-Sun", FocusProfileUiBuilder.formatDaysSummary(listOf(6, 0)))
        assertEquals("Every day", FocusProfileUiBuilder.formatDaysSummary(listOf(0, 1, 2, 3, 4, 5, 6)))
        assertEquals("Sun", FocusProfileUiBuilder.formatDaysSummary(listOf(0)))
        assertEquals("", FocusProfileUiBuilder.formatDaysSummary(emptyList()))

        val samples = listOf(
            FocusProfileUiBuilder.formatDaysSummary(listOf(6, 0, 1, 2, 3)),
            FocusProfileUiBuilder.formatDaysSummary(listOf(1, 2, 3, 4, 5)),
            FocusProfileUiBuilder.formatDaysSummary(listOf(5, 6, 0, 1, 2)),
            FocusProfileUiBuilder.formatDaysSummary(listOf(5, 6)),
            FocusProfileUiBuilder.formatDaysSummary(listOf(6, 0)),
        )
        samples.forEach { summary ->
            assertFalse("No en dash allowed in $summary", summary.contains('\u2013'))
            assertFalse("No em dash allowed in $summary", summary.contains('\u2014'))
        }
    }

    @Test
    fun formatTimeDisplayRespects12HourAnd24HourPreferences() {
        assertEquals("9:00 PM", FocusProfileUiBuilder.formatTimeDisplay("21:00", is24Hour = false))
        assertEquals("11:30 PM", FocusProfileUiBuilder.formatTimeDisplay("23:30", is24Hour = false))
        assertEquals("12:00 AM", FocusProfileUiBuilder.formatTimeDisplay("00:00", is24Hour = false))
        assertEquals("12:15 PM", FocusProfileUiBuilder.formatTimeDisplay("12:15", is24Hour = false))

        assertEquals("21:00", FocusProfileUiBuilder.formatTimeDisplay("21:00", is24Hour = true))
        assertEquals("06:00", FocusProfileUiBuilder.formatTimeDisplay("06:00", is24Hour = true))
    }

    @Test
    fun formatDateDisplayMatchesEnglishAndBengaliConventions() {
        val enMonthShorts = FocusProfileUiBuilder.DEFAULT_EN_MONTH_SHORTS
        assertEquals(
            "Dec 20, 2027",
            FocusProfileUiBuilder.formatDateDisplay("2027-12-20", enMonthShorts, isBengali = false),
        )
        val bnMonthShorts = listOf(
            "জানু", "ফেব্রু", "মার্চ", "এপ্রি", "মে", "জুন",
            "জুলা", "আগ", "সেপ্টে", "অক্টো", "নভে", "ডিসে",
        )
        assertEquals(
            "20 ডিসে 2027",
            FocusProfileUiBuilder.formatDateDisplay("2027-12-20", bnMonthShorts, isBengali = true),
        )
    }

    @Test
    fun buildCardListComputesNowNextDimmedBuiltInAndTemporaryStates() {
        val student = ScheduleEntity(
            id = ScheduleRepository.ID_STUDENT,
            name = "Student Focus",
            fixed = true,
            type = ScheduleRepository.TYPE_REGULAR,
            startTime = "21:00",
            endTime = "23:00",
            activeDays = "[6,0,1,2,3]",
            apps = """["com.instagram.android"]""",
            silenceNotifications = true,
            honesty = false,
            isActive = true,
        )
        val productivity = ScheduleEntity(
            id = ScheduleRepository.ID_PRODUCTIVITY,
            name = "Productivity",
            fixed = true,
            type = ScheduleRepository.TYPE_REGULAR,
            startTime = "09:00",
            endTime = "17:00",
            activeDays = "[1,2,3,4,5]",
            apps = """["com.google.android.youtube","com.reddit.frontpage"]""",
            isActive = false,
        )
        val customTemp = ScheduleEntity(
            id = "pf-user-12345678",
            name = "Mock Exam",
            fixed = false,
            type = ScheduleRepository.TYPE_TEMPORARY,
            startTime = "22:00",
            endTime = "23:30",
            activeDays = "[]",
            date = "2026-12-09",
            apps = """["com.whatsapp"]""",
            silenceNotifications = false,
            honesty = true,
            isActive = true,
        )

        // Wednesday 2026-12-09 at 21:30 -> Student Focus is NOW; customTemp starts at 22:00 -> NEXT; Productivity is off -> dimmed + NONE
        val now = LocalDateTime.of(2026, 12, 9, 21, 30)
        val cards = FocusProfileUiBuilder.buildCardList(
            schedules = listOf(customTemp, productivity, student),
            now = now,
            is24Hour = false,
        )

        assertEquals(listOf(ScheduleRepository.ID_STUDENT, ScheduleRepository.ID_PRODUCTIVITY, "pf-user-12345678"), cards.map { it.id })

        val studentCard = cards[0]
        assertTrue(studentCard.isBuiltIn)
        assertFalse(studentCard.isDimmed)
        assertEquals("Sat-Wed • 9:00 PM - 11:00 PM", studentCard.compactSubtitle)
        assertEquals(ProfileBadgeKind.NOW, studentCard.badgeKind)
        assertTrue(studentCard.silenceNotifications)
        assertEquals(1, studentCard.blockedAppsCount)

        val prodCard = cards[1]
        assertTrue(prodCard.isBuiltIn)
        assertTrue(prodCard.isDimmed)
        assertEquals("Mon-Fri • 9:00 AM - 5:00 PM", prodCard.compactSubtitle)
        assertEquals(ProfileBadgeKind.NONE, prodCard.badgeKind)
        assertEquals(2, prodCard.blockedAppsCount)

        val tempCard = cards[2]
        assertFalse(tempCard.isBuiltIn)
        assertTrue(tempCard.isTemporary)
        assertTrue(tempCard.honestyReminder)
        assertEquals("Dec 9, 2026 • 10:00 PM - 11:30 PM", tempCard.compactSubtitle)
        assertEquals(ProfileBadgeKind.NEXT, tempCard.badgeKind)
        assertEquals("Today 10:00 PM", tempCard.nextWhenLabel)
    }

    @Test
    fun validateDraftEnforcesNameRegularDaysAndNonPastTemporaryDate() {
        val today = LocalDate.of(2026, 12, 9)

        assertEquals(
            ProfileValidationError.EMPTY_NAME,
            FocusProfileUiBuilder.validateDraft(
                name = "   ",
                type = ScheduleRepository.TYPE_REGULAR,
                activeDays = listOf(1, 2),
                dateIso = null,
                minAllowedDate = today,
            ),
        )

        assertEquals(
            ProfileValidationError.NO_ACTIVE_DAYS,
            FocusProfileUiBuilder.validateDraft(
                name = "Evening Study",
                type = ScheduleRepository.TYPE_REGULAR,
                activeDays = emptyList(),
                dateIso = null,
                minAllowedDate = today,
            ),
        )

        assertEquals(
            ProfileValidationError.PAST_OR_MISSING_DATE,
            FocusProfileUiBuilder.validateDraft(
                name = "Exam Day",
                type = ScheduleRepository.TYPE_TEMPORARY,
                activeDays = emptyList(),
                dateIso = "2026-12-08",
                minAllowedDate = today,
            ),
        )

        assertNull(
            FocusProfileUiBuilder.validateDraft(
                name = "Exam Day",
                type = ScheduleRepository.TYPE_TEMPORARY,
                activeDays = emptyList(),
                dateIso = "2026-12-09",
                minAllowedDate = today,
            ),
        )

        assertNull(
            FocusProfileUiBuilder.validateDraft(
                name = "Study Window",
                type = ScheduleRepository.TYPE_REGULAR,
                activeDays = listOf(6, 0),
                dateIso = null,
                minAllowedDate = today,
            ),
        )
    }
}
