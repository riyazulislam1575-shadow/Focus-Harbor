package com.focusharbor.security

import com.focusharbor.data.repository.AppPreferencesRepository

data class PinLockState(
    val retryCount: Int,
    val lockoutUntilMs: Long?,
)

interface PinLockStateStore {
    suspend fun readLockState(): PinLockState
    suspend fun writeLockState(retryCount: Int, lockoutUntilMs: Long?)
}

class PinLockedOutException(
    val remainingMs: Long,
    val retryCount: Int,
    val isRecoveryOffered: Boolean,
) : IllegalStateException("Self-Lock PIN locked out for ${remainingMs}ms")

class PinNotSetException : IllegalStateException("Self-Lock PIN is not configured")

class AppPreferencesPinLockStateStore(
    private val preferencesRepository: AppPreferencesRepository,
) : PinLockStateStore {
    override suspend fun readLockState(): PinLockState {
        val snapshot = preferencesRepository.getSnapshot()
        return PinLockState(
            retryCount = snapshot.pinRetryCount,
            lockoutUntilMs = snapshot.pinLockoutUntil,
        )
    }

    override suspend fun writeLockState(retryCount: Int, lockoutUntilMs: Long?) {
        preferencesRepository.updatePinLockoutState(
            retryCount = retryCount,
            lockoutUntil = lockoutUntilMs,
        )
    }
}

/**
 * Verifies the Self-Lock PIN against persistent lockout policy (`02_AppFlow.md` §16a):
 * refuses verification without modifying the counter while locked out, resets on match,
 * and increments/applies 15 s lockout on mismatch.
 */
class PinVerifier(
    private val pinManager: PinManager,
    private val lockStateStore: PinLockStateStore,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    suspend fun verifyOrThrow(pin: String, nowMs: Long = clockMs()): Boolean {
        val state = lockStateStore.readLockState()
        val remainingMs = PinLockoutPolicy.remainingLockoutMs(state.lockoutUntilMs, nowMs)
        if (remainingMs > 0L) {
            throw PinLockedOutException(
                remainingMs = remainingMs,
                retryCount = state.retryCount,
                isRecoveryOffered = PinLockoutPolicy.isRecoveryOffered(state.retryCount),
            )
        }
        if (!pinManager.isPinSet()) {
            throw PinNotSetException()
        }
        val matched = pinManager.verify(pin)
        if (matched) {
            val reset = PinLockoutPolicy.onCorrectAttempt()
            lockStateStore.writeLockState(reset.retryCount, reset.lockoutUntilMs)
            return true
        }
        val next = PinLockoutPolicy.onWrongAttempt(state.retryCount, nowMs)
        lockStateStore.writeLockState(next.retryCount, next.lockoutUntilMs)
        return false
    }

    suspend fun recordBiometricSuccessOrThrow(nowMs: Long = clockMs()) {
        val state = lockStateStore.readLockState()
        val remainingMs = PinLockoutPolicy.remainingLockoutMs(state.lockoutUntilMs, nowMs)
        if (remainingMs > 0L) {
            throw PinLockedOutException(
                remainingMs = remainingMs,
                retryCount = state.retryCount,
                isRecoveryOffered = PinLockoutPolicy.isRecoveryOffered(state.retryCount),
            )
        }
        val reset = PinLockoutPolicy.onCorrectAttempt()
        lockStateStore.writeLockState(reset.retryCount, reset.lockoutUntilMs)
    }
}
