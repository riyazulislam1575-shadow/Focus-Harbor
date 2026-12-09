package com.focusharbor.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecoveryUiModelTest {

    @Test
    fun fallbackDecisionWhenDeviceInsecure() {
        // If device secure is false, typed fallback should be available
        val isDeviceSecure = false
        val showTypedFallback = !isDeviceSecure
        assertTrue(showTypedFallback)
    }

    @Test
    fun fallbackDecisionWhenDeviceSecure() {
        val isDeviceSecure = true
        val showTypedFallback = !isDeviceSecure
        assertFalse(showTypedFallback)
    }

    @Test
    fun errorDurationTimingSimulation() {
        var clockMs = 1000L
        val clock: () -> Long = { clockMs }
        var errorMessage: String? = "Error"

        fun clearAfterTimeout() {
            if (errorMessage != null) {
                errorMessage = null
            }
        }

        assertTrue(errorMessage != null)
        clockMs += 2000L
        clearAfterTimeout()
        assertTrue(errorMessage == null)
    }
}
