package com.focusharbor.data.repository

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AllowanceTimeRulesTest {

    @Test
    fun normalisesAndParsesOnlyStrict24HourTimes() {
        assertEquals("00:00", AllowanceTimeRules.normaliseResetTime(null))
        assertEquals("09:07", AllowanceTimeRules.normaliseResetTime(" 09:07 "))
        assertEquals("00:00", AllowanceTimeRules.normaliseResetTime("24:00"))
        assertEquals("00:00", AllowanceTimeRules.normaliseResetTime("9:07"))
    }

    @Test
    fun resetBoundaryIsStrictlyAfterAnchorAndUsesLocalZone() {
        val zone = ZoneId.of("Asia/Dhaka")
        val anchor = Instant.parse("2026-12-01T03:00:00Z").toEpochMilli()
        val next = AllowanceTimeRules.nextResetAt(anchor, "09:00", zone)
        assertEquals(Instant.parse("2026-12-02T03:00:00Z").toEpochMilli(), next)
        assertEquals(
            Instant.parse("2026-12-01T03:00:00Z").toEpochMilli(),
            AllowanceTimeRules.latestResetAtOrBefore(anchor, "09:00", zone),
        )
    }

    @Test
    fun refillRequiresWallAndMonotonicClocksToReachTheSameBoundary() {
        val anchorWall = 1_000_000L
        val anchorElapsed = 80_000L
        val boundaryWall = anchorWall + 24 * 60 * 60 * 1_000L
        val expectedElapsed = anchorElapsed + 24 * 60 * 60 * 1_000L

        assertFalse(
            AllowanceTimeRules.isResetDue(
                nowWallTimeMs = boundaryWall + 10_000L,
                nowElapsedRealtimeMs = expectedElapsed - 1L,
                currentBootCount = 7,
                scheduledBoundaryWallTimeMs = boundaryWall,
                scheduleAnchorWallTimeMs = anchorWall,
                scheduleAnchorElapsedRealtimeMs = anchorElapsed,
                scheduleAnchorBootCount = 7,
            ),
        )
        assertFalse(
            AllowanceTimeRules.isResetDue(
                nowWallTimeMs = boundaryWall - 1L,
                nowElapsedRealtimeMs = expectedElapsed + 10_000L,
                currentBootCount = 7,
                scheduledBoundaryWallTimeMs = boundaryWall,
                scheduleAnchorWallTimeMs = anchorWall,
                scheduleAnchorElapsedRealtimeMs = anchorElapsed,
                scheduleAnchorBootCount = 7,
            ),
        )
        assertTrue(
            AllowanceTimeRules.isResetDue(
                nowWallTimeMs = boundaryWall,
                nowElapsedRealtimeMs = expectedElapsed,
                currentBootCount = 7,
                scheduledBoundaryWallTimeMs = boundaryWall,
                scheduleAnchorWallTimeMs = anchorWall,
                scheduleAnchorElapsedRealtimeMs = anchorElapsed,
                scheduleAnchorBootCount = 7,
            ),
        )
    }

    @Test
    fun resetAfterRebootUsesTheWallBoundaryWithoutReusingOldElapsedClock() {
        val due = AllowanceTimeRules.isResetDue(
            nowWallTimeMs = 2_000L,
            nowElapsedRealtimeMs = 100L,
            currentBootCount = 8,
            scheduledBoundaryWallTimeMs = 1_900L,
            scheduleAnchorWallTimeMs = 1_000L,
            scheduleAnchorElapsedRealtimeMs = 500L,
            scheduleAnchorBootCount = 7,
        )
        assertTrue(due)
    }

    @Test
    fun overlappingSharedActionsAreChargedByTheirUnionOnly() {
        val allocation = AllowanceTimeRules.allocateMeteredMilliseconds(
            listOf(
                AllowanceTimeRules.MeteringWindow(
                    ownerId = 1L,
                    startedElapsedRealtimeMs = 1_000L,
                    startElapsedRealtimeMs = 1_000L,
                    endElapsedRealtimeMs = 10_000L,
                ),
                AllowanceTimeRules.MeteringWindow(
                    ownerId = 2L,
                    startedElapsedRealtimeMs = 5_000L,
                    startElapsedRealtimeMs = 5_000L,
                    endElapsedRealtimeMs = 15_000L,
                ),
            ),
        )

        assertEquals(14_000L, allocation.values.sum())
        assertEquals(9_000L, allocation[1L])
        assertEquals(5_000L, allocation[2L])
        assertEquals(14_000L, AllowanceTimeRules.unionDurationMs(allocation.keys.map { id ->
            val start = if (id == 1L) 1_000L else 5_000L
            val end = if (id == 1L) 10_000L else 15_000L
            AllowanceTimeRules.MeteringWindow(id, start, start, end)
        }))
    }

    @Test
    fun disjointMeteringWindowsDoNotDropElapsedTime() {
        val windows = listOf(
            AllowanceTimeRules.MeteringWindow(1L, 1_000L, 1_000L, 2_000L),
            AllowanceTimeRules.MeteringWindow(2L, 3_000L, 3_000L, 5_000L),
        )
        assertEquals(3_000L, AllowanceTimeRules.unionDurationMs(windows))
    }
}
