package com.focusharbor.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinUnlockMethodPolicyTest {

    @Test
    fun defaultsAndUnknownValuesNormalizeToPin() {
        assertEquals(PinModalUnlockPolicy.METHOD_PIN, PinModalUnlockPolicy.normalizeFirstMethod(null))
        assertEquals(PinModalUnlockPolicy.METHOD_PIN, PinModalUnlockPolicy.normalizeFirstMethod(""))
        assertEquals(PinModalUnlockPolicy.METHOD_PIN, PinModalUnlockPolicy.normalizeFirstMethod("unknown"))
        assertEquals(PinModalUnlockPolicy.METHOD_PIN, PinModalUnlockPolicy.normalizeFirstMethod("pin"))
        assertEquals(PinModalUnlockPolicy.METHOD_BIOMETRIC, PinModalUnlockPolicy.normalizeFirstMethod("biometric"))
        assertEquals(PinModalUnlockPolicy.METHOD_BIOMETRIC, PinModalUnlockPolicy.normalizeFirstMethod(" Biometric "))
    }

    @Test
    fun pinFirstModeOpensKeypadImmediatelyAndDoesNotAutoLaunchBiometric() {
        assertFalse(
            PinModalUnlockPolicy.shouldAutoLaunchBiometric(
                firstMethod = "pin",
                biometricEnabled = true,
                canUseBiometricHardware = true,
                isLockedOut = false,
            ),
        )
        assertEquals(
            PinModalInitialMode.KEYPAD_FIRST,
            PinModalUnlockPolicy.resolveInitialMode(
                firstMethod = "pin",
                biometricEnabled = true,
                canUseBiometricHardware = true,
                isLockedOut = false,
            ),
        )
    }

    @Test
    fun biometricFirstAutoLaunchesOnlyWhenEnabledAvailableAndNotLockedOut() {
        assertTrue(
            PinModalUnlockPolicy.shouldAutoLaunchBiometric(
                firstMethod = "biometric",
                biometricEnabled = true,
                canUseBiometricHardware = true,
                isLockedOut = false,
            ),
        )
        assertEquals(
            PinModalInitialMode.BIOMETRIC_PROMPT_FIRST,
            PinModalUnlockPolicy.resolveInitialMode(
                firstMethod = "biometric",
                biometricEnabled = true,
                canUseBiometricHardware = true,
                isLockedOut = false,
            ),
        )

        // Biometric toggle off -> falls back cleanly to keypad
        assertEquals(
            PinModalInitialMode.KEYPAD_FIRST,
            PinModalUnlockPolicy.resolveInitialMode(
                firstMethod = "biometric",
                biometricEnabled = false,
                canUseBiometricHardware = true,
                isLockedOut = false,
            ),
        )

        // Hardware/enrollment unavailable -> falls back cleanly to keypad
        assertEquals(
            PinModalInitialMode.KEYPAD_FIRST,
            PinModalUnlockPolicy.resolveInitialMode(
                firstMethod = "biometric",
                biometricEnabled = true,
                canUseBiometricHardware = false,
                isLockedOut = false,
            ),
        )

        // Locked out -> stays on keypad with lockout countdown, never auto-launches
        assertEquals(
            PinModalInitialMode.KEYPAD_FIRST,
            PinModalUnlockPolicy.resolveInitialMode(
                firstMethod = "biometric",
                biometricEnabled = true,
                canUseBiometricHardware = true,
                isLockedOut = true,
            ),
        )
    }
}
