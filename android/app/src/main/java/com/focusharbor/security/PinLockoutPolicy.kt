package com.focusharbor.security

data class PinLockoutUpdate(
    val retryCount: Int,
    val lockoutUntilMs: Long?,
)

/**
 * Pure Self-Lock PIN lockout policy (`02_AppFlow.md` §16a, `06_Plan.md` Task 2.8a):
 * - Attempts 1–2 wrong: no lockout (`lockoutUntilMs = null`)
 * - Attempts 3–8 wrong: 15 s lockout (`nowMs + 15_000L`)
 * - Attempt 9+ wrong: 15 s lockout + Recovery offered (`isRecoveryOffered(count) == true`)
 * - Correct attempt or saved Recovery PIN: `retryCount = 0`, `lockoutUntilMs = null`
 * - Moving the system clock backwards never extends a lockout past 15 s, and past timestamps clamp at 0 ms.
 */
object PinLockoutPolicy {
    const val FIRST_LOCKOUT_ATTEMPT = 3
    const val RECOVERY_ATTEMPT_THRESHOLD = 9
    const val LOCKOUT_DURATION_MS = 15_000L

    fun onWrongAttempt(currentCount: Int, nowMs: Long): PinLockoutUpdate {
        val newCount = currentCount.coerceAtLeast(0) + 1
        val lockoutUntil = if (newCount >= FIRST_LOCKOUT_ATTEMPT) {
            nowMs + LOCKOUT_DURATION_MS
        } else {
            null
        }
        return PinLockoutUpdate(
            retryCount = newCount,
            lockoutUntilMs = lockoutUntil,
        )
    }

    fun onCorrectAttempt(): PinLockoutUpdate = PinLockoutUpdate(
        retryCount = 0,
        lockoutUntilMs = null,
    )

    fun onBootReset(): PinLockoutUpdate = PinLockoutUpdate(
        retryCount = 0,
        lockoutUntilMs = null,
    )

    fun remainingLockoutMs(lockoutUntilMs: Long?, nowMs: Long): Long {
        if (lockoutUntilMs == null) return 0L
        return (lockoutUntilMs - nowMs).coerceIn(0L, LOCKOUT_DURATION_MS)
    }

    fun remainingLockoutSeconds(lockoutUntilMs: Long?, nowMs: Long): Int {
        val remainingMs = remainingLockoutMs(lockoutUntilMs, nowMs)
        if (remainingMs <= 0L) return 0
        return ((remainingMs + 999L) / 1000L).toInt()
    }

    fun isLockedOut(lockoutUntilMs: Long?, nowMs: Long): Boolean =
        remainingLockoutMs(lockoutUntilMs, nowMs) > 0L

    fun isRecoveryOffered(retryCount: Int): Boolean =
        retryCount >= RECOVERY_ATTEMPT_THRESHOLD
}
