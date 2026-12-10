package com.focusharbor.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecoveryUiModelTest {

    @Test
    fun authStrategyResolvesAccordingToD126Matrix() {
        assertEquals(
            RecoveryAuthStrategy.DEVICE_CREDENTIAL_AND_BIOMETRIC,
            RecoveryPolicy.resolveAuthStrategy(isDeviceSecure = true, hasSupportedBiometric = true),
        )
        assertEquals(
            RecoveryAuthStrategy.DEVICE_CREDENTIAL_AND_BIOMETRIC,
            RecoveryPolicy.resolveAuthStrategy(isDeviceSecure = true, hasSupportedBiometric = false),
        )
        assertEquals(
            RecoveryAuthStrategy.BIOMETRIC_ONLY,
            RecoveryPolicy.resolveAuthStrategy(isDeviceSecure = false, hasSupportedBiometric = true),
        )
        assertEquals(
            RecoveryAuthStrategy.TYPED_RECOVERY,
            RecoveryPolicy.resolveAuthStrategy(isDeviceSecure = false, hasSupportedBiometric = false),
        )
    }

    @Test
    fun typedFallbackOnlyShownWhenBothDeviceCredentialAndBiometricAreUnavailable() {
        assertTrue(
            RecoveryPolicy.shouldShowTypedFallback(
                isDeviceSecure = false,
                hasSupportedBiometric = false,
            ),
        )
        assertFalse(
            RecoveryPolicy.shouldShowTypedFallback(
                isDeviceSecure = false,
                hasSupportedBiometric = true,
            ),
        )
        assertFalse(
            RecoveryPolicy.shouldShowTypedFallback(
                isDeviceSecure = true,
                hasSupportedBiometric = false,
            ),
        )
        assertFalse(
            RecoveryPolicy.shouldShowTypedFallback(
                isDeviceSecure = true,
                hasSupportedBiometric = true,
            ),
        )
    }

    @Test
    fun legacyDefaultParameterStillAssumesNoBiometricFallback() {
        assertTrue(RecoveryPolicy.shouldShowTypedFallback(isDeviceSecure = false))
        assertFalse(RecoveryPolicy.shouldShowTypedFallback(isDeviceSecure = true))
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
