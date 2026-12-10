package com.focusharbor.security

/**
 * Resolution strategy for Self-Lock PIN recovery (`02_AppFlow.md` §16b, D-126):
 * - Phone has a secure lock screen (`isDeviceSecure == true`): use `DEVICE_CREDENTIAL | BIOMETRIC_STRONG`
 *   (no negative button).
 * - Phone has no lock screen credential, but has enrolled/supported biometric (`BIOMETRIC_STRONG | BIOMETRIC_WEAK`):
 *   use `BIOMETRIC_STRONG | BIOMETRIC_WEAK` with an explicit cancel negative button.
 * - Neither screen lock nor biometric is usable (`!isDeviceSecure && !hasSupportedBiometric`):
 *   show typed `RECOVERY` confirmation fallback (intent confirmation only, not identity).
 */
enum class RecoveryAuthStrategy {
    DEVICE_CREDENTIAL_AND_BIOMETRIC,
    BIOMETRIC_ONLY,
    TYPED_RECOVERY,
}

/**
 * Pure policy rules for Self-Lock PIN recovery (`02_AppFlow.md` §16b, D-126):
 * - Typed `RECOVERY` fallback is ONLY shown when BOTH device credential AND biometric are unavailable
 * - Device authentication error displays for 2 seconds (`ERROR_DISPLAY_DURATION_MS`)
 */
object RecoveryPolicy {
    const val ERROR_DISPLAY_DURATION_MS = 2000L

    fun resolveAuthStrategy(
        isDeviceSecure: Boolean,
        hasSupportedBiometric: Boolean,
    ): RecoveryAuthStrategy = when {
        isDeviceSecure -> RecoveryAuthStrategy.DEVICE_CREDENTIAL_AND_BIOMETRIC
        hasSupportedBiometric -> RecoveryAuthStrategy.BIOMETRIC_ONLY
        else -> RecoveryAuthStrategy.TYPED_RECOVERY
    }

    fun shouldShowTypedFallback(
        isDeviceSecure: Boolean,
        hasSupportedBiometric: Boolean = false,
    ): Boolean = !isDeviceSecure && !hasSupportedBiometric

    fun isErrorExpired(errorTimestampMs: Long, nowMs: Long): Boolean =
        (nowMs - errorTimestampMs) >= ERROR_DISPLAY_DURATION_MS
}
