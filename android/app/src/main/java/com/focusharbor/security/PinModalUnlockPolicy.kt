package com.focusharbor.security

/**
 * Pure policy governing which unlock UI opens first in [com.focusharbor.ui.security.PinModal]
 * (`02_AppFlow.md` §16a, D-127):
 * - Default is `"pin"` (keypad opens immediately, optional biometric button remains available).
 * - When `"biometric"` is selected AND biometric unlock is enabled AND hardware biometric is usable
 *   AND the PIN is not locked out, `PinModal` auto-launches Android's generic system `BiometricPrompt`
 *   once on modal open, falling back to the PIN keypad on cancel, failure, error, or unavailability.
 * - Never triggers Recovery, never mutates retry counts on biometric cancel/error, and never applies to
 *   Set New PIN or Recovery (`RecoveryPolicy` controls Recovery).
 */
enum class PinModalInitialMode {
    KEYPAD_FIRST,
    BIOMETRIC_PROMPT_FIRST,
}

object PinModalUnlockPolicy {
    const val METHOD_PIN = "pin"
    const val METHOD_BIOMETRIC = "biometric"

    fun normalizeFirstMethod(raw: String?): String = when (raw?.trim()?.lowercase()) {
        METHOD_BIOMETRIC -> METHOD_BIOMETRIC
        else -> METHOD_PIN
    }

    fun canLaunchBiometric(
        biometricEnabled: Boolean,
        canUseBiometricHardware: Boolean,
        isLockedOut: Boolean,
    ): Boolean = biometricEnabled && canUseBiometricHardware && !isLockedOut

    fun shouldAutoLaunchBiometric(
        firstMethod: String?,
        biometricEnabled: Boolean,
        canUseBiometricHardware: Boolean,
        isLockedOut: Boolean,
    ): Boolean =
        normalizeFirstMethod(firstMethod) == METHOD_BIOMETRIC &&
            canLaunchBiometric(
                biometricEnabled = biometricEnabled,
                canUseBiometricHardware = canUseBiometricHardware,
                isLockedOut = isLockedOut,
            )

    fun resolveInitialMode(
        firstMethod: String?,
        biometricEnabled: Boolean,
        canUseBiometricHardware: Boolean,
        isLockedOut: Boolean,
    ): PinModalInitialMode = if (
        shouldAutoLaunchBiometric(
            firstMethod = firstMethod,
            biometricEnabled = biometricEnabled,
            canUseBiometricHardware = canUseBiometricHardware,
            isLockedOut = isLockedOut,
        )
    ) {
        PinModalInitialMode.BIOMETRIC_PROMPT_FIRST
    } else {
        PinModalInitialMode.KEYPAD_FIRST
    }
}
