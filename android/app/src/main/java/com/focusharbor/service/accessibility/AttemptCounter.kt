package com.focusharbor.service.accessibility

import com.focusharbor.data.db.dao.BlockedAttemptLogDao
import com.focusharbor.data.db.entity.BlockedAttemptLogEntity
import com.focusharbor.data.repository.PrototypeDefaults
import com.focusharbor.data.repository.SafetyModeState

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
 * State is held in process memory (thread-safe across binder/IO callers) so it survives the block
 * card without adding DataStore disk I/O to the accessibility event path, and resets immediately when:
 * - Attempt 3 triggers the 10-second hard lock,
 * - Safety Mode triggers an immediate first-attempt hard lock,
 * - A counted blocked surface of a different app package is attempted, or
 * - Main Protection is turned OFF (`onProtectionEnabledChanged(false)` / `reset()`).
 */
class AttemptCounter(
    private val blockedAttemptLogDao: BlockedAttemptLogDao? = null,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
) {
    private val lock = Any()
    private var activePackage: String? = null
    private var currentCount: Int = 0

    fun currentAttemptCount(packageName: String): Int = synchronized(lock) {
        if (activePackage == packageName) currentCount else 0
    }

    fun activeAttemptedPackage(): String? = synchronized(lock) { activePackage }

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

        val occurredAt = clockMillis()
        val (decision, logEntry) = synchronized(lock) {
            if (activePackage != null && activePackage != packageName) {
                currentCount = 0
            }
            activePackage = packageName
            val attemptNumber = currentCount + 1
            val shouldHardLock = safetyModeActive || attemptNumber >= AttemptDecision.MAX_ATTEMPTS

            val resultDecision = if (shouldHardLock) {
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

        blockedAttemptLogDao?.insert(logEntry)
        return decision
    }

    companion object {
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
