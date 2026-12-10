package com.focusharbor.security

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class PinLockoutPolicyTest {

    @Test
    fun attemptsOneAndTwoHaveNoLockout() {
        val now = 1_000_000L
        val first = PinLockoutPolicy.onWrongAttempt(currentCount = 0, nowMs = now)
        assertEquals(1, first.retryCount)
        assertNull(first.lockoutUntilMs)
        assertFalse(PinLockoutPolicy.isLockedOut(first.lockoutUntilMs, now))
        assertFalse(PinLockoutPolicy.isRecoveryOffered(first.retryCount))

        val second = PinLockoutPolicy.onWrongAttempt(currentCount = first.retryCount, nowMs = now + 500L)
        assertEquals(2, second.retryCount)
        assertNull(second.lockoutUntilMs)
        assertFalse(PinLockoutPolicy.isLockedOut(second.lockoutUntilMs, now + 500L))
        assertFalse(PinLockoutPolicy.isRecoveryOffered(second.retryCount))
    }

    @Test
    fun attemptsThreeThroughEightTriggerFifteenSecondLockoutWithoutRecovery() {
        var now = 2_000_000L
        var count = 2
        for (expectedAttempt in 3..8) {
            val update = PinLockoutPolicy.onWrongAttempt(currentCount = count, nowMs = now)
            assertEquals(expectedAttempt, update.retryCount)
            assertEquals(now + 15_000L, update.lockoutUntilMs)
            assertTrue(PinLockoutPolicy.isLockedOut(update.lockoutUntilMs, now))
            assertEquals(15_000L, PinLockoutPolicy.remainingLockoutMs(update.lockoutUntilMs, now))
            assertEquals(15, PinLockoutPolicy.remainingLockoutSeconds(update.lockoutUntilMs, now))
            assertFalse(PinLockoutPolicy.isRecoveryOffered(update.retryCount))
            count = update.retryCount
            now += 20_000L
        }
    }

    @Test
    fun ninthWrongAttemptOffersRecoveryAndAppliesLockout() {
        val now = 5_000_000L
        val ninth = PinLockoutPolicy.onWrongAttempt(currentCount = 8, nowMs = now)
        assertEquals(9, ninth.retryCount)
        assertTrue(PinLockoutPolicy.isRecoveryOffered(ninth.retryCount))
        assertEquals(now + 15_000L, ninth.lockoutUntilMs)
        assertTrue(PinLockoutPolicy.isLockedOut(ninth.lockoutUntilMs, now))

        // Once the lockout ends, entry and Recovery become enabled while count remains 9
        val afterExpiry = now + 15_000L
        assertFalse(PinLockoutPolicy.isLockedOut(ninth.lockoutUntilMs, afterExpiry))
        assertEquals(0L, PinLockoutPolicy.remainingLockoutMs(ninth.lockoutUntilMs, afterExpiry))
        assertTrue(PinLockoutPolicy.isRecoveryOffered(ninth.retryCount))
    }

    @Test
    fun correctAttemptResetsCounterAndLockout() {
        val reset = PinLockoutPolicy.onCorrectAttempt()
        assertEquals(0, reset.retryCount)
        assertNull(reset.lockoutUntilMs)
        assertFalse(PinLockoutPolicy.isLockedOut(reset.lockoutUntilMs, 10_000L))
        assertFalse(PinLockoutPolicy.isRecoveryOffered(reset.retryCount))
    }

    @Test
    fun bootResetClearsCounterAndLockout() {
        val wrong = PinLockoutPolicy.onWrongAttempt(currentCount = 5, nowMs = 1_000_000L)
        assertTrue(wrong.retryCount > 0)
        assertTrue(wrong.lockoutUntilMs != null)

        val reset = PinLockoutPolicy.onBootReset()
        assertEquals(0, reset.retryCount)
        assertNull(reset.lockoutUntilMs)
        assertFalse(PinLockoutPolicy.isLockedOut(reset.lockoutUntilMs, 1_000_000L))
        assertFalse(PinLockoutPolicy.isRecoveryOffered(reset.retryCount))
    }

    @Test
    fun clockChangesNeverYieldNegativeOrExtendedLockout() {
        val start = 1_000_000L
        val lockoutUntil = start + 15_000L

        // Past expiry clamps at 0
        assertEquals(0L, PinLockoutPolicy.remainingLockoutMs(lockoutUntil, start + 15_000L))
        assertEquals(0L, PinLockoutPolicy.remainingLockoutMs(lockoutUntil, start + 60_000L))
        assertFalse(PinLockoutPolicy.isLockedOut(lockoutUntil, start + 60_000L))

        // Clock moved backwards earlier than lockout start never extends beyond 15_000 ms
        val movedBackMs = PinLockoutPolicy.remainingLockoutMs(lockoutUntil, start - 3_600_000L)
        assertEquals(15_000L, movedBackMs)

        // Clock moved backwards relative to an expired lockout (0ms stored -> null) stays 0
        assertEquals(0L, PinLockoutPolicy.remainingLockoutMs(null, start - 3_600_000L))
    }

    @Test
    fun pinVerifierRefusesEntryDuringLockoutWithoutTouchingCounterAndResetsOnSuccess() = runTest {
        val storage = InMemoryHashStorage()
        val hasher = TestJvmSaltedHasher()
        val manager = PinManager(storage = storage, hasher = hasher)
        manager.setPin("24680")

        val lockStore = InMemoryLockStateStore()
        var now = 10_000L
        val verifier = PinVerifier(
            pinManager = manager,
            lockStateStore = lockStore,
            clockMs = { now },
        )

        assertFalse(verifier.verifyOrThrow("11111"))
        assertEquals(1, lockStore.state.retryCount)
        assertNull(lockStore.state.lockoutUntilMs)

        assertFalse(verifier.verifyOrThrow("11111"))
        assertEquals(2, lockStore.state.retryCount)
        assertNull(lockStore.state.lockoutUntilMs)

        assertFalse(verifier.verifyOrThrow("11111"))
        assertEquals(3, lockStore.state.retryCount)
        assertEquals(now + 15_000L, lockStore.state.lockoutUntilMs)

        // Attempt during lockout must refuse even the correct PIN and not increment counter
        now += 5_000L
        try {
            verifier.verifyOrThrow("24680")
            fail("Expected PinLockedOutException while locked out")
        } catch (ex: PinLockedOutException) {
            assertEquals(10_000L, ex.remainingMs)
            assertEquals(3, ex.retryCount)
        }
        assertEquals(3, lockStore.state.retryCount)

        // Biometric is also refused during lockout
        try {
            verifier.recordBiometricSuccessOrThrow()
            fail("Expected PinLockedOutException for biometric during lockout")
        } catch (ex: PinLockedOutException) {
            assertEquals(10_000L, ex.remainingMs)
        }
        assertEquals(3, lockStore.state.retryCount)

        // After lockout expires, correct PIN succeeds and resets counter
        now += 10_000L
        assertTrue(verifier.verifyOrThrow("24680"))
        assertEquals(0, lockStore.state.retryCount)
        assertNull(lockStore.state.lockoutUntilMs)
    }

    private class InMemoryLockStateStore : PinLockStateStore {
        var state = PinLockState(retryCount = 0, lockoutUntilMs = null)
        override suspend fun readLockState(): PinLockState = state
        override suspend fun writeLockState(retryCount: Int, lockoutUntilMs: Long?) {
            state = PinLockState(retryCount = retryCount, lockoutUntilMs = lockoutUntilMs)
        }
    }
}
