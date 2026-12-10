package com.focusharbor.security

/**
 * Pure policy rules for Self-Lock PIN recovery (`02_AppFlow.md` §16b):
 * - Device with no usable device credential or biometric -> typed RECOVERY fallback (intent confirmation only)
 * - Device with usable credentials -> real device auth, no typed fallback
 * - Device authentication error displays for exactly 2 seconds
 */
object RecoveryPolicy {
    const val ERROR_DISPLAY_DURATION_MS = 2000L

    fun shouldShowTypedFallback(isDeviceSecure: Boolean): Boolean = !isDeviceSecure

    fun isErrorExpired(errorTimestampMs: Long, nowMs: Long): Boolean =
        (nowMs - errorTimestampMs) >= ERROR_DISPLAY_DURATION_MS
}
