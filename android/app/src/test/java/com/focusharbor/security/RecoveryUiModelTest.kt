package com.focusharbor.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecoveryUiModelTest {

    @Test
    fun fallbackDecisionWhenDeviceInsecure() {
        val showTypedFallback = RecoveryPolicy.shouldShowTypedFallback(isDeviceSecure = false)
        assertTrue(showTypedFallback)
    }

    @Test
    fun fallbackDecisionWhenDeviceSecure() {
        val showTypedFallback = RecoveryPolicy.shouldShowTypedFallback(isDeviceSecure = true)
        assertFalse(showTypedFallback)
    }

    @Test
    fun errorDurationTimingWithInjectedClock() {
        var clockMs = 10_000L
        val clock: () -> Long = { clockMs }
        val errorTimestamp = clock()

        assertFalse(RecoveryPolicy.isErrorExpired(errorTimestamp, clock()))

        // 1 second later: still visible
        clockMs += 1_000L
        assertFalse(RecoveryPolicy.isErrorExpired(errorTimestamp, clock()))

        // Exactly 2 seconds later: expired
        clockMs = errorTimestamp + 2_000L
        assertTrue(RecoveryPolicy.isErrorExpired(errorTimestamp, clock()))
        assertEquals(2000L, RecoveryPolicy.ERROR_DISPLAY_DURATION_MS)
    }
}
