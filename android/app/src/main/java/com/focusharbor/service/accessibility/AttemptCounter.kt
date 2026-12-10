package com.focusharbor.service.accessibility

import com.focusharbor.data.db.dao.BlockedAttemptLogDao
import com.focusharbor.data.db.entity.BlockedAttemptLogEntity
import com.focusharbor.data.repository.PrototypeDefaults
import com.focusharbor.data.repository.SafetyModeState
import kotlin.math.ceil

sealed interface AttemptDecision {
    data class Ignored(val why: String) : AttemptDecision

    data class NonCountedBlockCardRequest(
        val packageName: String,
        val platform: AppPlatform,
        val surface: DetectedSurface,
        val reason: String,
    ) : AttemptDecision

    data class BlockCardRequest(
        val attemptNumber: Int,
        val maxAttempts: Int = MAX_ATTEMPTS,
        val packageName: String,
        val platform: AppPlatform,
        val surface: DetectedSurface,
        val reason: String,
    ) : AttemptDecision

    data class HardLockInProgress(
        val remainingSeconds: Int,
        val untilElapsedRealtimeMs: Long,
    ) : AttemptDecision

    data class HardLockRequest(
        val packageName: String,
        val platform: AppPlatform,
        val surface: DetectedSurface,
        val attemptNumber: Int,
        val lockDurationSeconds: Int = HARD_LOCK_DURATION_SECONDS,
        val triggeredBySafetyMode: Boolean,
        val sourceLabel: String,
        val reason: String,
    ) : AttemptDecision

    companion object {
        const val MAX_ATTEMPTS = 3
        const val HARD_LOCK_DURATION_SECONDS = 10
        const val SOURCE_REELS_SHORTS = "Reels & Shorts"
        const val SOURCE_SAFETY_MODE = "Safety Mode"
    }
}

/**
 * Per-app Reels & Shorts attempt counter (`02_AppFlow.md` §4, §3d, `05_Schema.md` §2.9).
 *
 * Attempt counts and the monotonic 10-second hard-lock deadline are held in process memory
 * (thread-safe across binder/IO callers), avoiding disk I/O on the accessibility event path. The
 * per-app attempt count resets when a hard lock triggers, a counted blocked surface of another app
 * is attempted, or Main Protection turns OFF; a running hard-lock deadline is independent and is
 * never cleared by a Temporary Bypass.
 */
class AttemptCounter(
    private val blockedAttemptLogDao: BlockedAttemptLogDao? = null,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val elapsedRealtimeMillis: () -> Long = { System.nanoTime() / NANOS_PER_MILLISECOND },
) {
    private val lock = Any()
    private var activePackage: String? = null
    private var currentCount: Int = 0
    private var hardLockUntilElapsedRealtimeMs: Long = 0L

    fun currentAttemptCount(packageName: String): Int = synchronized(lock) {
        if (activePackage == packageName) currentCount else 0
    }

    fun activeAttemptedPackage(): String? = synchronized(lock) { activePackage }

    fun hardLockRemainingSeconds(nowElapsedRealtimeMs: Long = elapsedRealtimeMillis()): Int = synchronized(lock) {
        remainingHardLockSeconds(nowElapsedRealtimeMs)
    }

    fun reset() {
        synchronized(lock) {
            activePackage = null
            currentCount = 0
        }
    }

    fun onProtectionEnabledChanged(enabled: Boolean) {
        if (!enabled) {
            reset()
        }
    }

    suspend fun onSurfaceDetected(
        packageName: String,
        surface: DetectedSurface,
        blockEnabled: Boolean,
        reason: String,
        protectionEnabled: Boolean = true,
        bypassActive: Boolean = false,
        safetyModeActive: Boolean = false,
    ): AttemptDecision {
        val occurredAt = clockMillis()
        val nowElapsedRealtimeMs = elapsedRealtimeMillis()
        val activeHardLock = synchronized(lock) {
            val remaining = remainingHardLockSeconds(nowElapsedRealtimeMs)
            if (remaining > 0) AttemptDecision.HardLockInProgress(remaining, hardLockUntilElapsedRealtimeMs) else null
        }
        if (activeHardLock != null) {
            // A temporary bypass is intentionally unable to shorten or skip this countdown.
            return activeHardLock
        }
        if (!protectionEnabled) {
            reset()
            return AttemptDecision.Ignored("protection_off")
        }
        if (!blockEnabled) {
            return AttemptDecision.Ignored("toggle_off")
        }
        if (bypassActive) {
            return AttemptDecision.Ignored("bypass_active")
        }
        if (!surface.countsTowardLock) {
            return AttemptDecision.NonCountedBlockCardRequest(
                packageName = packageName,
                platform = surface.platform,
                surface = surface,
                reason = reason,
            )
        }

        val (decision, logEntry) = synchronized(lock) {
            val remaining = remainingHardLockSeconds(nowElapsedRealtimeMs)
            if (remaining > 0) {
                AttemptDecision.HardLockInProgress(remaining, hardLockUntilElapsedRealtimeMs) to null
            } else {
                if (activePackage != null && activePackage != packageName) {
                    currentCount = 0
                }
                activePackage = packageName
                val attemptNumber = currentCount + 1
                val shouldHardLock = safetyModeActive || attemptNumber >= AttemptDecision.MAX_ATTEMPTS

                val resultDecision = if (shouldHardLock) {
                    hardLockUntilElapsedRealtimeMs = nowElapsedRealtimeMs +
                        AttemptDecision.HARD_LOCK_DURATION_SECONDS * MILLIS_PER_SECOND
                    currentCount = 0
                    activePackage = null
                    AttemptDecision.HardLockRequest(
                        packageName = packageName,
                        platform = surface.platform,
                        surface = surface,
                        attemptNumber = attemptNumber,
                        lockDurationSeconds = AttemptDecision.HARD_LOCK_DURATION_SECONDS,
                        triggeredBySafetyMode = safetyModeActive,
                        sourceLabel = if (safetyModeActive) {
                            AttemptDecision.SOURCE_SAFETY_MODE
                        } else {
                            AttemptDecision.SOURCE_REELS_SHORTS
                        },
                        reason = reason,
                    )
                } else {
                    currentCount = attemptNumber
                    AttemptDecision.BlockCardRequest(
                        attemptNumber = attemptNumber,
                        maxAttempts = AttemptDecision.MAX_ATTEMPTS,
                        packageName = packageName,
                        platform = surface.platform,
                        surface = surface,
                        reason = reason,
                    )
                }

                val entity = BlockedAttemptLogEntity(
                    packageName = packageName,
                    shortFormSubType = surface.shortFormSubType,
                    attemptNumber = attemptNumber,
                    occurredAt = occurredAt,
                )
                resultDecision to entity
            }
        }

        if (logEntry != null) blockedAttemptLogDao?.insert(logEntry)
        return decision
    }

    private fun remainingHardLockSeconds(nowElapsedRealtimeMs: Long): Int {
        if (hardLockUntilElapsedRealtimeMs <= nowElapsedRealtimeMs) {
            hardLockUntilElapsedRealtimeMs = 0L
            return 0
        }
        return ceil((hardLockUntilElapsedRealtimeMs - nowElapsedRealtimeMs) / MILLIS_PER_SECOND.toDouble()).toInt()
    }

    companion object {
        private const val MILLIS_PER_SECOND = 1_000L
        private const val NANOS_PER_MILLISECOND = 1_000_000L

        fun isSafetyModeActive(safetyModeJson: String?, nowMillis: Long): Boolean {
            if (safetyModeJson.isNullOrBlank()) return false
            val state = runCatching {
                PrototypeDefaults.json.decodeFromString<SafetyModeState>(safetyModeJson)
            }.getOrNull() ?: return false
            return state.on && (state.until == null || nowMillis < state.until)
        }

        fun formatLogLine(decision: AttemptDecision): String = when (decision) {
            is AttemptDecision.BlockCardRequest ->
                "AttemptRequest type=block_card attempt=${decision.attemptNumber}/${decision.maxAttempts} " +
                    "app=${decision.platform.appId} pkg=${decision.packageName} " +
                    "surface=${decision.surface.shortFormSubType} reason=${decision.reason}"
            is AttemptDecision.HardLockInProgress ->
                "AttemptRequest type=hard_lock_in_progress remainingSec=${decision.remainingSeconds} " +
                    "untilElapsedRealtimeMs=${decision.untilElapsedRealtimeMs}"
            is AttemptDecision.HardLockRequest ->
                "AttemptRequest type=hard_lock source=\"${decision.sourceLabel}\" " +
                    "safetyMode=${decision.triggeredBySafetyMode} durationSec=${decision.lockDurationSeconds} " +
                    "attempt=${decision.attemptNumber} app=${decision.platform.appId} pkg=${decision.packageName} " +
                    "surface=${decision.surface.shortFormSubType} reason=${decision.reason}"
            is AttemptDecision.NonCountedBlockCardRequest ->
                "AttemptRequest type=non_counted_card app=${decision.platform.appId} " +
                    "pkg=${decision.packageName} surface=${decision.surface.shortFormSubType} " +
                    "reason=${decision.reason}"
            is AttemptDecision.Ignored ->
                "AttemptRequest type=ignored why=${decision.why}"
        }
    }
}
