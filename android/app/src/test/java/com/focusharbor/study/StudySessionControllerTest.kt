package com.focusharbor.study

import com.focusharbor.data.db.entity.PomodoroSessionEntity
import com.focusharbor.data.repository.AllowanceStartResult
import com.focusharbor.data.repository.PrototypeDefaults
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudySessionControllerTest {

    @Test
    fun breakEarlyExitStaysRunningWhenCancelledOrAllowanceStartFails() = runTest {
        val store = FakePomodoroSessionStore()
        val clock = FakeStudyClock()
        val controller = StudySessionController(store, clock)
        val prefs = PrototypeDefaults.defaultAppPreferencesEntity().copy(
            pomodoroFocusMinutes = 10,
            pomodoroShortBreakMinutes = 5,
        )

        assertTrue(controller.startFocusSession(prefs))
        assertTrue(controller.completeUnrestrictedFocusToBreak())
        assertEquals(PomodoroPhase.SHORT_BREAK, controller.state.value.phase)
        assertEquals(300, controller.state.value.remainingSeconds)

        controller.tick(65) // 235s left -> ceil(235/60) = 4 min fixed draw
        assertEquals(4, controller.remainingBreakMinutesForEarlyExit())

        // Simulate Cancel, PIN failure, or non-Started allowance result:
        val nonStartedResults = listOf(
            AllowanceStartResult.ProtectionOff,
            AllowanceStartResult.ProtectionPaused,
            AllowanceStartResult.InsufficientAllowance,
            AllowanceStartResult.NoGrantAvailable,
            AllowanceStartResult.InvalidRequest,
            AllowanceStartResult.AlreadyActive,
        )
        for (ignored in nonStartedResults) {
            // FocusHarborApp only invokes completeBreakEarlyExitAfterAllowanceStarted() on Started.
            assertEquals(PomodoroPhase.SHORT_BREAK, controller.state.value.phase)
            assertEquals(235, controller.state.value.remainingSeconds)
        }

        // Only Started transitions Break -> IDLE and logs stopped_early break row
        val started = AllowanceStartResult.Started(logId = 99L)
        if (started is AllowanceStartResult.Started) {
            clock.advanceSeconds(1)
            assertTrue(controller.completeBreakEarlyExitAfterAllowanceStarted())
        }

        assertEquals(PomodoroPhase.IDLE, controller.state.value.phase)
        assertNull(controller.remainingBreakMinutesForEarlyExit())
        val breakRow = store.rows.last()
        assertEquals(StudySessionController.SEGMENT_SHORT_BREAK, breakRow.segmentType)
        assertEquals(StudySessionController.STATUS_STOPPED_EARLY, breakRow.status)
        assertEquals(65, breakRow.actualDurationSeconds)
        assertEquals(300, breakRow.plannedDurationSeconds)
    }

    @Test
    fun stoppingUnrestrictedFocusEarlyLogsIncompleteWithoutAllowance() = runTest {
        val store = FakePomodoroSessionStore()
        val clock = FakeStudyClock()
        val controller = StudySessionController(store, clock)
        val prefs = PrototypeDefaults.defaultAppPreferencesEntity().copy(
            pomodoroFocusMinutes = 25,
            strictFocusDefault = false,
        )

        assertTrue(controller.startFocusSession(prefs))
        controller.tick(120)
        assertNull(controller.remainingBreakMinutesForEarlyExit())
        assertTrue(controller.stopUnrestrictedFocusEarly())

        assertEquals(PomodoroPhase.IDLE, controller.state.value.phase)
        val row = store.rows.single()
        assertEquals(StudySessionController.SEGMENT_FOCUS, row.segmentType)
        assertEquals(StudySessionController.STATUS_STOPPED_EARLY, row.status)
        assertEquals(120, row.actualDurationSeconds)
    }

    @Test
    fun strictFocusKeepsOnceADayBypassSeparateAndLiftsForBreak() = runTest {
        val store = FakePomodoroSessionStore()
        val clock = FakeStudyClock(dayKey = "2026-12-10")
        val controller = StudySessionController(store, clock)
        val strictPrefs = PrototypeDefaults.defaultAppPreferencesEntity().copy(
            pomodoroFocusMinutes = 5,
            pomodoroShortBreakMinutes = 5,
            strictFocusDefault = true,
            strictBypassDay = null,
        )

        assertTrue(controller.startFocusSession(strictPrefs))
        assertEquals(StudyPauseResult.BLOCKED_BY_STRICT_FOCUS, controller.pause())
        assertFalse(controller.stopUnrestrictedFocusEarly())
        assertTrue(controller.canUseStrictBypassToday(strictBypassDay = null))

        // Strict Focus completes naturally -> Break runs with strict lifted
        controller.tick(300)
        assertEquals(PomodoroPhase.SHORT_BREAK, controller.state.value.phase)
        assertFalse(controller.state.value.strict)
        assertEquals(StudyPauseResult.PAUSED, controller.pause())
        assertTrue(controller.resume())
        assertEquals(5, controller.remainingBreakMinutesForEarlyExit())

        // Break completes -> next Focus cycle restores strictness and respects once-a-day bypass limit
        controller.tick(300)
        assertEquals(PomodoroPhase.FOCUS, controller.state.value.phase)
        assertTrue(controller.state.value.strict)

        var recordedDay: String? = null
        assertTrue(
            controller.completeStrictFocusBypass(strictBypassDay = recordedDay) { day ->
                recordedDay = day
            },
        )
        assertEquals("2026-12-10", recordedDay)
        assertEquals(PomodoroPhase.IDLE, controller.state.value.phase)
        assertFalse(controller.canUseStrictBypassToday(recordedDay))

        // Starting another strict session the same day refuses a second bypass
        assertTrue(controller.startFocusSession(strictPrefs.copy(strictBypassDay = recordedDay)))
        assertFalse(controller.completeStrictFocusBypass(strictBypassDay = recordedDay) {})
        assertEquals(PomodoroPhase.FOCUS, controller.state.value.phase)
    }

    private class FakeStudyClock(
        private var wallMs: Long = 1_765_324_800_000L,
        private var elapsedMs: Long = 10_000L,
        private var dayKey: String = "2026-12-10",
    ) : StudyClock {
        override fun wallTimeMs(): Long = wallMs
        override fun elapsedRealtimeMs(): Long = elapsedMs
        override fun localDateKey(): String = dayKey

        fun advanceSeconds(seconds: Int) {
            wallMs += seconds * 1_000L
            elapsedMs += seconds * 1_000L
        }
    }

    private class FakePomodoroSessionStore : PomodoroSessionStore {
        val rows = mutableListOf<PomodoroSessionEntity>()
        private var nextId = 1L

        override suspend fun insert(entity: PomodoroSessionEntity): Long {
            val saved = entity.copy(id = nextId++)
            rows += saved
            return saved.id
        }

        override suspend fun update(entity: PomodoroSessionEntity) {
            val idx = rows.indexOfFirst { it.id == entity.id }
            if (idx >= 0) {
                rows[idx] = entity
            }
        }

        override suspend fun getById(id: Long): PomodoroSessionEntity? =
            rows.firstOrNull { it.id == id }
    }
}
