package com.focusharbor.data.repository

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import androidx.room.withTransaction
import com.focusharbor.data.db.FocusHarborDatabase
import com.focusharbor.data.db.entity.AppPreferencesEntity
import com.focusharbor.data.db.entity.EmergencyAllowanceStateEntity
import com.focusharbor.data.db.entity.PauseLogEntity
import java.time.ZoneId
import kotlin.math.ceil
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/** One wall/monotonic reading. Boot count distinguishes elapsed-time values across phone restarts. */
data class AllowanceClockReading(
    val wallTimeMs: Long,
    val elapsedRealtimeMs: Long,
    val bootCount: Int,
    val zoneId: ZoneId,
)

fun interface AllowanceClock {
    fun read(): AllowanceClockReading
}

class AndroidAllowanceClock(context: Context) : AllowanceClock {
    private val appContext = context.applicationContext

    override fun read(): AllowanceClockReading {
        val bootCount = runCatching {
            Settings.Global.getInt(appContext.contentResolver, Settings.Global.BOOT_COUNT, -1)
        }.getOrDefault(-1)
        return AllowanceClockReading(
            wallTimeMs = System.currentTimeMillis(),
            elapsedRealtimeMs = SystemClock.elapsedRealtime(),
            bootCount = bootCount,
            zoneId = ZoneId.systemDefault(),
        )
    }
}

enum class AllowanceFundingSource {
    SHARED_POOL,
    EXTRA_GRANT,
}

data class AllowanceStartCommand(
    val sourceAction: String,
    val scopeDescription: String,
    val durationMinutes: Int,
    val fundingSource: AllowanceFundingSource,
    val targetPackageName: String? = null,
    /** A non-package target, currently the Focus Profile id. Stored in the v3 targetPackageName column. */
    val targetId: String? = null,
)

sealed interface AllowanceStartResult {
    data class Started(val logId: Long) : AllowanceStartResult
    data object ProtectionOff : AllowanceStartResult
    data object ProtectionPaused : AllowanceStartResult
    data object InsufficientAllowance : AllowanceStartResult
    data object NoGrantAvailable : AllowanceStartResult
    data object InvalidRequest : AllowanceStartResult
    data object AlreadyActive : AllowanceStartResult
}

sealed interface AllowanceEndResult {
    data object Ended : AllowanceEndResult
    data object AlreadyEnded : AllowanceEndResult
}

data class PauseAllowanceSnapshot(
    val state: EmergencyAllowanceStateEntity,
    val dailyAllowanceMinutes: Int,
    val resetTime: String,
    val nextResetAt: Long,
    val nowWallTimeMs: Long,
    val nowElapsedRealtimeMs: Long,
    val currentBootCount: Int,
    val availableSecondsToday: Int,
    val reservedSecondsToday: Int,
    val grantsAvailable: Int,
    val activePauses: List<PauseLogEntity>,
    val history: List<PauseLogEntity>,
) {
    val remainingSecondsToday: Int get() = state.remainingSecondsToday
    val extraGrant1Available: Boolean get() = !state.extraGrant1UsedToday
    val extraGrant2Available: Boolean get() = !state.extraGrant2UsedToday
    val protectionPauseActive: Boolean
        get() = activePauses.any { it.sourceAction == PauseAllowanceRepository.SOURCE_PROTECTION_PAUSE }
    val activeAppUnlockPackages: Set<String>
        get() = activePauses
            .asSequence()
            .filter { it.sourceAction == PauseAllowanceRepository.SOURCE_APP_BLOCKER }
            .mapNotNull { it.targetPackageName }
            .toSet()
    val activeFocusProfileBypassIds: Set<String>
        get() = activePauses
            .asSequence()
            .filter { it.sourceAction == PauseAllowanceRepository.SOURCE_FOCUS_PROFILE }
            .mapNotNull { it.targetPackageName }
            .toSet()
    val reelsShortsBypassActive: Boolean
        get() = activePauses.any { it.sourceAction == PauseAllowanceRepository.SOURCE_REELS_SHORTS }
}

/**
 * Durable metering and reset owner for Task 2.7.
 *
 * Shared-pool time is metered as the union of all simultaneously active shared-pool intervals. The
 * Room transaction serializes start, end, reset, grant consumption, and metering so parallel
 * requests cannot spend the same seconds twice. Active intervals use elapsedRealtime on the same
 * boot; a device reboot closes them rather than silently resuming them. The wall clock is used only
 * to determine local reset boundaries and readable history timestamps.
 */
class PauseAllowanceRepository(
    private val database: FocusHarborDatabase,
    private val preferencesRepository: AppPreferencesRepository,
    private val clock: AllowanceClock,
) {
    private val mutationMutex = Mutex()
    private val reconcileRequests = Channel<Unit>(capacity = Channel.CONFLATED)

    private val _snapshot = MutableStateFlow<PauseAllowanceSnapshot?>(null)
    val snapshotFlow: StateFlow<PauseAllowanceSnapshot?> = _snapshot.asStateFlow()

    private val _protectionPauseActive = MutableStateFlow(false)
    val protectionPauseActiveFlow: StateFlow<Boolean> = _protectionPauseActive.asStateFlow()

    private val _activeAppUnlockPackages = MutableStateFlow<Set<String>>(emptySet())
    val activeAppUnlockPackagesFlow: StateFlow<Set<String>> = _activeAppUnlockPackages.asStateFlow()

    /** Called by clock/timezone broadcasts to recalculate without waiting for the normal timer. */
    fun requestReconcile() {
        reconcileRequests.trySend(Unit)
    }

    suspend fun reconcileNow(): PauseAllowanceSnapshot = mutationMutex.withLock {
        val preferences = preferencesRepository.getSnapshot()
        val now = clock.read()
        val snapshot = database.withTransaction {
            val state = reconcileInside(preferences, now)
            buildSnapshotInside(preferences, now, state)
        }
        publish(snapshot)
        snapshot
    }

    /**
     * Runs while the app process is alive. Active pauses are checkpointed once a second and end at
     * their monotonic deadline; with no active pause, the loop sleeps until the next reset window.
     */
    suspend fun runMaintenanceLoop() {
        while (currentCoroutineContext().isActive) {
            val snapshot = reconcileNow()
            val now = clock.read()
            val waitMs = nextMaintenanceDelay(snapshot, now)
            withTimeoutOrNull(waitMs.coerceAtLeast(250L)) {
                reconcileRequests.receive()
            }
        }
    }

    suspend fun startQuickPause(durationMinutes: Int): AllowanceStartResult =
        startRequest(
            AllowanceStartCommand(
                sourceAction = SOURCE_PROTECTION_PAUSE,
                scopeDescription = "All Protection",
                durationMinutes = durationMinutes,
                fundingSource = AllowanceFundingSource.SHARED_POOL,
            ),
            requireProtectionEnabled = true,
        )

    /** Starts a PIN-verified temporary action. Call only after the Self-Lock PIN has succeeded. */
    suspend fun startRequest(command: AllowanceStartCommand): AllowanceStartResult =
        startRequest(command, requireProtectionEnabled = true)

    private suspend fun startRequest(
        command: AllowanceStartCommand,
        requireProtectionEnabled: Boolean,
    ): AllowanceStartResult = mutationMutex.withLock {
        val preferences = preferencesRepository.getSnapshot()
        val now = clock.read()
        val (result, snapshot) = database.withTransaction {
            var state = reconcileInside(preferences, now)
            var active = database.pauseLogDao().getActive()

            val validation = validateCommand(command)
            if (validation != null) {
                return@withTransaction validation to buildSnapshotInside(preferences, now, state)
            }
            if (requireProtectionEnabled && !preferences.protectionEnabled) {
                return@withTransaction AllowanceStartResult.ProtectionOff to
                    buildSnapshotInside(preferences, now, state)
            }
            if (command.sourceAction != SOURCE_PROTECTION_PAUSE &&
                active.any { it.sourceAction == SOURCE_PROTECTION_PAUSE }
            ) {
                return@withTransaction AllowanceStartResult.ProtectionPaused to
                    buildSnapshotInside(preferences, now, state)
            }
            if (active.any { it.sourceAction == command.sourceAction && sameTarget(it, command) }) {
                return@withTransaction AllowanceStartResult.AlreadyActive to
                    buildSnapshotInside(preferences, now, state)
            }

            val selectedSeconds = command.durationMinutes * SECONDS_PER_MINUTE
            var drawnFrom = DRAWN_FROM_SHARED_POOL
            when (command.fundingSource) {
                AllowanceFundingSource.SHARED_POOL -> {
                    val reserved = reservedSharedSeconds(active, now.elapsedRealtimeMs, now.bootCount)
                    val available = (state.remainingSecondsToday - reserved).coerceAtLeast(0)
                    if (selectedSeconds > available) {
                        return@withTransaction AllowanceStartResult.InsufficientAllowance to
                            buildSnapshotInside(preferences, now, state)
                    }
                }
                AllowanceFundingSource.EXTRA_GRANT -> {
                    if (command.sourceAction == SOURCE_PROTECTION_PAUSE) {
                        return@withTransaction AllowanceStartResult.InvalidRequest to
                            buildSnapshotInside(preferences, now, state)
                    }
                    drawnFrom = when {
                        !state.extraGrant1UsedToday -> DRAWN_FROM_EXTRA_GRANT_1
                        !state.extraGrant2UsedToday -> DRAWN_FROM_EXTRA_GRANT_2
                        else -> null
                    } ?: return@withTransaction AllowanceStartResult.NoGrantAvailable to
                        buildSnapshotInside(preferences, now, state)

                    state = when (drawnFrom) {
                        DRAWN_FROM_EXTRA_GRANT_1 -> state.copy(extraGrant1UsedToday = true)
                        else -> state.copy(extraGrant2UsedToday = true)
                    }
                    database.emergencyAllowanceStateDao().update(state)
                }
            }

            val logId = database.pauseLogDao().insert(
                PauseLogEntity(
                    durationMinutes = command.durationMinutes,
                    actualUsedSeconds = 0,
                    scopeDescription = command.scopeDescription,
                    sourceAction = command.sourceAction,
                    drawnFrom = drawnFrom,
                    startedAt = now.wallTimeMs,
                    startedElapsedRealtimeMs = now.elapsedRealtimeMs,
                    startedBootCount = now.bootCount,
                    allowancePeriodStartAt = state.lastResetAt,
                    // Schema v3 has one target key column. For Focus Profiles it stores the profile id.
                    targetPackageName = command.targetId ?: command.targetPackageName,
                ),
            )
            active = database.pauseLogDao().getActive()
            val resultSnapshot = buildSnapshotInside(preferences, now, state, active)
            AllowanceStartResult.Started(logId) to resultSnapshot
        }
        publish(snapshot)
        result
    }

    suspend fun endPause(logId: Long): AllowanceEndResult = mutationMutex.withLock {
        val preferences = preferencesRepository.getSnapshot()
        val now = clock.read()
        val (result, snapshot) = database.withTransaction {
            val state = reconcileInside(
                preferences = preferences,
                now = now,
                endingIds = setOf(logId),
            )
            val active = database.pauseLogDao().getActive()
            val entry = active.firstOrNull { it.id == logId }
            if (entry == null) {
                AllowanceEndResult.AlreadyEnded to buildSnapshotInside(preferences, now, state, active)
            } else {
                val onCurrentBoot = isOnCurrentBoot(entry, now.bootCount)
                val plannedEnd = entry.startedElapsedRealtimeMs + entry.durationMinutes * MINUTE_MS
                val endElapsed = if (onCurrentBoot) {
                    minOf(now.elapsedRealtimeMs, plannedEnd)
                } else {
                    entry.startedElapsedRealtimeMs + entry.actualUsedSeconds.coerceAtLeast(0) * 1_000L
                }
                val actualSeconds = if (onCurrentBoot) {
                    ceil((endElapsed - entry.startedElapsedRealtimeMs).coerceAtLeast(0L) / 1_000.0)
                        .toInt()
                        .coerceAtMost(entry.durationMinutes * SECONDS_PER_MINUTE)
                } else {
                    entry.actualUsedSeconds.coerceIn(0, entry.durationMinutes * SECONDS_PER_MINUTE)
                }
                database.pauseLogDao().update(
                    entry.copy(
                        actualUsedSeconds = maxOf(entry.actualUsedSeconds, actualSeconds),
                        endedAt = now.wallTimeMs,
                        endedElapsedRealtimeMs = endElapsed,
                    ),
                )
                val remainingActive = database.pauseLogDao().getActive()
                AllowanceEndResult.Ended to buildSnapshotInside(preferences, now, state, remainingActive)
            }
        }
        publish(snapshot)
        result
    }

    suspend fun endAllActivePauses(): PauseAllowanceSnapshot = mutationMutex.withLock {
        val preferences = preferencesRepository.getSnapshot()
        val now = clock.read()
        val snapshot = database.withTransaction {
            val endingIds = database.pauseLogDao().getActive().mapTo(mutableSetOf()) { it.id }
            val state = reconcileInside(preferences, now, endingIds = endingIds)
            val active = database.pauseLogDao().getActive()
            for (entry in active) {
                val onCurrentBoot = isOnCurrentBoot(entry, now.bootCount)
                val plannedEnd = entry.startedElapsedRealtimeMs + entry.durationMinutes * MINUTE_MS
                val endElapsed = if (onCurrentBoot) {
                    minOf(now.elapsedRealtimeMs, plannedEnd)
                } else {
                    entry.startedElapsedRealtimeMs + entry.actualUsedSeconds.coerceAtLeast(0) * 1_000L
                }
                val actualSeconds = if (onCurrentBoot) {
                    ceil((endElapsed - entry.startedElapsedRealtimeMs).coerceAtLeast(0L) / 1_000.0)
                        .toInt()
                        .coerceAtMost(entry.durationMinutes * SECONDS_PER_MINUTE)
                } else {
                    entry.actualUsedSeconds.coerceIn(0, entry.durationMinutes * SECONDS_PER_MINUTE)
                }
                database.pauseLogDao().update(
                    entry.copy(
                        actualUsedSeconds = maxOf(entry.actualUsedSeconds, actualSeconds),
                        endedAt = now.wallTimeMs,
                        endedElapsedRealtimeMs = endElapsed,
                    ),
                )
            }
            buildSnapshotInside(preferences, now, state)
        }
        publish(snapshot)
        snapshot
    }

    suspend fun clearHistory(): PauseAllowanceSnapshot = mutationMutex.withLock {
        val preferences = preferencesRepository.getSnapshot()
        val now = clock.read()
        val snapshot = database.withTransaction {
            val state = reconcileInside(preferences, now)
            database.pauseLogDao().clearHistory()
            buildSnapshotInside(preferences, now, state)
        }
        publish(snapshot)
        snapshot
    }

    private suspend fun reconcileInside(
        preferences: AppPreferencesEntity,
        now: AllowanceClockReading,
        endingIds: Set<Long> = emptySet(),
    ): EmergencyAllowanceStateEntity {
        val stateDao = database.emergencyAllowanceStateDao()
        val logDao = database.pauseLogDao()
        var state = stateDao.getOnce() ?: createInitialState(preferences, now).also {
            stateDao.insertIfAbsent(it)
        }

        if (state.lastResetAt <= 0L) {
            state = state.copy(lastResetAt = now.wallTimeMs)
        }

        val resetTime = AllowanceTimeRules.normaliseResetTime(preferences.emergencyAllowanceResetTime)
        val zoneId = now.zoneId.id
        val legacyClockState = state.resetScheduleAnchorAt <= 0L ||
            state.resetScheduleAnchorBootCount == -1 ||
            state.lastObservedWallTime <= 0L
        val crossedBootAndClockMovedBack = !legacyClockState &&
            state.lastObservedBootCount != -1 &&
            state.lastObservedBootCount != now.bootCount &&
            now.wallTimeMs < state.lastObservedWallTime
        val resetTimeChanged = !legacyClockState && state.resetTimeSnapshot != resetTime
        val resetZoneChanged = !legacyClockState && state.resetZoneId != zoneId
        val settingsChanged = resetTimeChanged || resetZoneChanged
        val scheduleChanged = settingsChanged || crossedBootAndClockMovedBack
        val legacyResetBoundary = if (legacyClockState) {
            val legacyAnchor = state.lastResetAt.takeIf { it > 0L } ?: now.wallTimeMs
            AllowanceTimeRules.nextResetAt(legacyAnchor, resetTime, now.zoneId)
        } else {
            null
        }
        val legacyResetDue = legacyResetBoundary?.let { now.wallTimeMs >= it } == true

        val storedScheduleBoundary = if (!legacyClockState && !crossedBootAndClockMovedBack) {
            val storedResetTime = AllowanceTimeRules.normaliseResetTime(state.resetTimeSnapshot)
            val storedZoneId = runCatching { ZoneId.of(state.resetZoneId) }.getOrDefault(now.zoneId)
            AllowanceTimeRules.nextResetAt(
                anchorAtEpochMs = state.resetScheduleAnchorAt,
                resetTime = storedResetTime,
                zoneId = storedZoneId,
            )
        } else {
            null
        }
        val storedScheduleDue = storedScheduleBoundary?.let { boundary ->
            AllowanceTimeRules.isResetDue(
                nowWallTimeMs = now.wallTimeMs,
                nowElapsedRealtimeMs = now.elapsedRealtimeMs,
                currentBootCount = now.bootCount,
                scheduledBoundaryWallTimeMs = boundary,
                scheduleAnchorWallTimeMs = state.resetScheduleAnchorAt,
                scheduleAnchorElapsedRealtimeMs = state.resetScheduleAnchorElapsedRealtimeMs,
                scheduleAnchorBootCount = state.resetScheduleAnchorBootCount,
            )
        } == true
        val honorOverdueStoredBoundary = settingsChanged && !crossedBootAndClockMovedBack && storedScheduleDue

        if (legacyClockState) {
            // v2 persisted the last reset wall time but not clock/zone anchors. Catch an overdue
            // reset once from that boundary; otherwise establish fresh dual-clock anchors now.
            state = if (legacyResetDue) {
                state.copy(
                    resetTimeSnapshot = resetTime,
                    resetZoneId = zoneId,
                    resetScheduleAnchorAt = state.lastResetAt.takeIf { it > 0L } ?: now.wallTimeMs,
                    resetScheduleAnchorElapsedRealtimeMs = 0L,
                    resetScheduleAnchorBootCount = -1,
                )
            } else {
                state.copy(
                    resetTimeSnapshot = resetTime,
                    resetZoneId = zoneId,
                    resetScheduleAnchorAt = now.wallTimeMs,
                    resetScheduleAnchorElapsedRealtimeMs = now.elapsedRealtimeMs,
                    resetScheduleAnchorBootCount = now.bootCount,
                )
            }
        } else if (scheduleChanged && !honorOverdueStoredBoundary) {
            state = state.copy(
                resetTimeSnapshot = resetTime,
                resetZoneId = zoneId,
                resetScheduleAnchorAt = now.wallTimeMs,
                resetScheduleAnchorElapsedRealtimeMs = now.elapsedRealtimeMs,
                resetScheduleAnchorBootCount = now.bootCount,
            )
        }

        var active = logDao.getActive()
        val scheduledResetAt = when {
            legacyClockState -> legacyResetBoundary?.takeIf { legacyResetDue }
                ?: AllowanceTimeRules.nextResetAt(
                    anchorAtEpochMs = state.resetScheduleAnchorAt,
                    resetTime = resetTime,
                    zoneId = now.zoneId,
                )
            honorOverdueStoredBoundary -> storedScheduleBoundary!!
            else -> AllowanceTimeRules.nextResetAt(
                anchorAtEpochMs = state.resetScheduleAnchorAt,
                resetTime = resetTime,
                zoneId = now.zoneId,
            )
        }
        val resetDue = when {
            legacyClockState -> legacyResetDue
            honorOverdueStoredBoundary -> true
            scheduleChanged -> false
            else -> storedScheduleDue
        }

        val oldBootEntries = active.filter { !isOnCurrentBoot(it, now.bootCount) }
        if (oldBootEntries.isNotEmpty()) {
            if (state.lastMeteredRemainderMs > 0 && oldBootEntries.any { it.drawnFrom == DRAWN_FROM_SHARED_POOL }) {
                state = state.copy(
                    remainingSecondsToday = (state.remainingSecondsToday - 1).coerceAtLeast(0),
                    lastMeteredRemainderMs = 0,
                )
            }
            oldBootEntries.forEach { entry ->
                val used = entry.actualUsedSeconds.coerceIn(0, entry.durationMinutes * SECONDS_PER_MINUTE)
                logDao.update(
                    entry.copy(
                        actualUsedSeconds = used,
                        endedAt = now.wallTimeMs,
                        endedElapsedRealtimeMs = entry.startedElapsedRealtimeMs + used * 1_000L,
                    ),
                )
            }
            active = logDao.getActive()
        }

        val currentBootEntries = active.filter { isOnCurrentBoot(it, now.bootCount) }
        val boundaryElapsed = if (
            resetDue && state.resetScheduleAnchorBootCount == now.bootCount
        ) {
            state.resetScheduleAnchorElapsedRealtimeMs +
                (scheduledResetAt - state.resetScheduleAnchorAt).coerceAtLeast(0L)
        } else {
            now.elapsedRealtimeMs
        }
        val meterTarget = if (resetDue) boundaryElapsed else now.elapsedRealtimeMs

        if (state.lastMeteredBootCount != now.bootCount) {
            val firstCurrentStart = currentBootEntries.minOfOrNull { it.startedElapsedRealtimeMs }
            state = state.copy(
                lastMeteredWallTime = now.wallTimeMs,
                lastMeteredElapsedRealtimeMs = firstCurrentStart ?: now.elapsedRealtimeMs,
                lastMeteredBootCount = now.bootCount,
                lastMeteredRemainderMs = 0,
            )
        }

        state = meterSharedPool(
            state = state,
            activeEntries = currentBootEntries,
            targetElapsedRealtimeMs = meterTarget,
            currentBootCount = now.bootCount,
            finalizingIds = if (resetDue) currentBootEntries.mapTo(mutableSetOf()) { it.id } else endingIds,
        )

        // Grant-backed entries do not meter the shared pool, but their real usage is checkpointed
        // so a process death or reboot cannot restart a grant at its full duration.
        active = logDao.getActive()
        for (entry in active.filter { isOnCurrentBoot(it, now.bootCount) && it.drawnFrom != DRAWN_FROM_SHARED_POOL }) {
            val cappedEnd = minOf(
                meterTarget,
                entry.startedElapsedRealtimeMs + entry.durationMinutes * MINUTE_MS,
            )
            val elapsedSeconds = ((cappedEnd - entry.startedElapsedRealtimeMs).coerceAtLeast(0L) / 1_000L)
                .coerceAtMost(entry.durationMinutes * SECONDS_PER_MINUTE.toLong())
                .toInt()
            if (elapsedSeconds > entry.actualUsedSeconds) {
                logDao.update(entry.copy(actualUsedSeconds = elapsedSeconds))
            }
        }

        active = logDao.getActive()
        val sharedPoolExhausted = state.remainingSecondsToday == 0
        val rowsToClose = active.filter { entry ->
            val onCurrentBoot = isOnCurrentBoot(entry, now.bootCount)
            resetDue || !onCurrentBoot ||
                (sharedPoolExhausted && entry.drawnFrom == DRAWN_FROM_SHARED_POOL) ||
                now.elapsedRealtimeMs >= entry.startedElapsedRealtimeMs + entry.durationMinutes * MINUTE_MS
        }
        for (entry in rowsToClose) {
            val onCurrentBoot = isOnCurrentBoot(entry, now.bootCount)
            val naturalEndElapsed = entry.startedElapsedRealtimeMs + entry.durationMinutes * MINUTE_MS
            val endElapsed = when {
                resetDue && onCurrentBoot -> minOf(boundaryElapsed, naturalEndElapsed)
                onCurrentBoot -> minOf(now.elapsedRealtimeMs, naturalEndElapsed)
                else -> entry.startedElapsedRealtimeMs + entry.actualUsedSeconds * 1_000L
            }
            val endWall = when {
                resetDue -> scheduledResetAt
                onCurrentBoot && endElapsed <= naturalEndElapsed -> {
                    val wallEstimate = entry.startedAt + (endElapsed - entry.startedElapsedRealtimeMs).coerceAtLeast(0L)
                    if (now.wallTimeMs < entry.startedAt) entry.startedAt else minOf(now.wallTimeMs, wallEstimate)
                }
                else -> now.wallTimeMs
            }
            val usedSeconds = if (onCurrentBoot) {
                val elapsed = ceil((endElapsed - entry.startedElapsedRealtimeMs).coerceAtLeast(0L) / 1_000.0)
                    .toInt()
                maxOf(entry.actualUsedSeconds, elapsed)
                    .coerceIn(0, entry.durationMinutes * SECONDS_PER_MINUTE)
            } else {
                entry.actualUsedSeconds.coerceIn(0, entry.durationMinutes * SECONDS_PER_MINUTE)
            }
            logDao.update(
                entry.copy(
                    actualUsedSeconds = usedSeconds,
                    endedAt = endWall,
                    endedElapsedRealtimeMs = endElapsed,
                ),
            )
        }

        if (resetDue) {
            state = if (honorOverdueStoredBoundary) {
                // Reconciled the overdue old boundary first; adopt the changed schedule anchored
                // at observation time so repeated reconciliation does not reset twice.
                state.copy(
                    remainingSecondsToday = preferences.dailyPauseAllowanceMinutes.coerceIn(1, 180) * SECONDS_PER_MINUTE,
                    extraGrant1UsedToday = false,
                    extraGrant2UsedToday = false,
                    lastResetAt = scheduledResetAt,
                    lastMeteredWallTime = now.wallTimeMs,
                    lastMeteredElapsedRealtimeMs = now.elapsedRealtimeMs,
                    lastMeteredBootCount = now.bootCount,
                    lastMeteredRemainderMs = 0,
                    resetTimeSnapshot = resetTime,
                    resetZoneId = zoneId,
                    resetScheduleAnchorAt = now.wallTimeMs,
                    resetScheduleAnchorElapsedRealtimeMs = now.elapsedRealtimeMs,
                    resetScheduleAnchorBootCount = now.bootCount,
                )
            } else {
                state.copy(
                    remainingSecondsToday = preferences.dailyPauseAllowanceMinutes.coerceIn(1, 180) * SECONDS_PER_MINUTE,
                    extraGrant1UsedToday = false,
                    extraGrant2UsedToday = false,
                    lastResetAt = scheduledResetAt,
                    lastMeteredWallTime = scheduledResetAt,
                    lastMeteredElapsedRealtimeMs = boundaryElapsed,
                    lastMeteredBootCount = now.bootCount,
                    lastMeteredRemainderMs = 0,
                    resetScheduleAnchorAt = scheduledResetAt,
                    resetScheduleAnchorElapsedRealtimeMs = boundaryElapsed,
                    resetScheduleAnchorBootCount = now.bootCount,
                )
            }
        } else if (logDao.getActive().none { it.drawnFrom == DRAWN_FROM_SHARED_POOL }) {
            state = state.copy(
                lastMeteredWallTime = now.wallTimeMs,
                lastMeteredElapsedRealtimeMs = now.elapsedRealtimeMs,
                lastMeteredBootCount = now.bootCount,
                lastMeteredRemainderMs = 0,
            )
        }

        state = state.copy(
            lastObservedWallTime = now.wallTimeMs,
            lastObservedElapsedRealtimeMs = now.elapsedRealtimeMs,
            lastObservedBootCount = now.bootCount,
        )
        stateDao.update(state)
        return state
    }

    private suspend fun meterSharedPool(
        state: EmergencyAllowanceStateEntity,
        activeEntries: List<PauseLogEntity>,
        targetElapsedRealtimeMs: Long,
        currentBootCount: Int,
        finalizingIds: Set<Long>,
    ): EmergencyAllowanceStateEntity {
        val sharedEntries = activeEntries.filter {
            it.drawnFrom == DRAWN_FROM_SHARED_POOL && isOnCurrentBoot(it, currentBootCount)
        }
        if (sharedEntries.isEmpty()) {
            return state.copy(
                lastMeteredElapsedRealtimeMs = targetElapsedRealtimeMs,
                lastMeteredBootCount = currentBootCount,
                lastMeteredRemainderMs = 0,
            )
        }

        val meterFrom = state.lastMeteredElapsedRealtimeMs.coerceAtMost(targetElapsedRealtimeMs)
        val windows = sharedEntries.mapNotNull { entry ->
            val start = maxOf(meterFrom, entry.startedElapsedRealtimeMs)
            val scheduledEnd = entry.startedElapsedRealtimeMs + entry.durationMinutes * MINUTE_MS
            val end = minOf(targetElapsedRealtimeMs, scheduledEnd)
            if (end <= start) null else AllowanceTimeRules.MeteringWindow(
                ownerId = entry.id,
                startedElapsedRealtimeMs = entry.startedElapsedRealtimeMs,
                startElapsedRealtimeMs = start,
                endElapsedRealtimeMs = end,
            )
        }
        val meteredMs = AllowanceTimeRules.unionDurationMs(windows)
        val hasFutureSharedPause = sharedEntries.any { entry ->
            entry.id !in finalizingIds &&
                entry.startedElapsedRealtimeMs + entry.durationMinutes * MINUTE_MS > targetElapsedRealtimeMs
        }
        val totalMs = meteredMs + state.lastMeteredRemainderMs.coerceIn(0, 999).toLong()
        val secondsToCharge = if (hasFutureSharedPause) {
            (totalMs / 1_000L).toInt()
        } else {
            ceil(totalMs / 1_000.0).toInt()
        }
        val charge = secondsToCharge.coerceIn(0, state.remainingSecondsToday.coerceAtLeast(0))
        val remainder = if (hasFutureSharedPause) (totalMs % 1_000L).toInt() else 0

        // History records each action's actual elapsed time; the shared balance is charged only for
        // the union of those intervals above, so overlapping actions never spend the same seconds twice.
        for (entry in sharedEntries) {
            val scheduledEnd = entry.startedElapsedRealtimeMs + entry.durationMinutes * MINUTE_MS
            val measuredEnd = minOf(targetElapsedRealtimeMs, scheduledEnd)
            val elapsedMs = (measuredEnd - entry.startedElapsedRealtimeMs).coerceAtLeast(0L)
            val roundUp = entry.id in finalizingIds || targetElapsedRealtimeMs >= scheduledEnd
            val measuredSeconds = if (roundUp) {
                ceil(elapsedMs / 1_000.0).toInt()
            } else {
                (elapsedMs / 1_000L).toInt()
            }.coerceAtMost(entry.durationMinutes * SECONDS_PER_MINUTE)
            if (measuredSeconds > entry.actualUsedSeconds) {
                database.pauseLogDao().update(entry.copy(actualUsedSeconds = measuredSeconds))
            }
        }

        val updated = state.copy(
            remainingSecondsToday = (state.remainingSecondsToday - charge).coerceAtLeast(0),
            lastMeteredElapsedRealtimeMs = targetElapsedRealtimeMs,
            lastMeteredBootCount = currentBootCount,
            lastMeteredRemainderMs = remainder,
        )
        database.emergencyAllowanceStateDao().update(updated)
        return updated
    }

    private suspend fun buildSnapshotInside(
        preferences: AppPreferencesEntity,
        now: AllowanceClockReading,
        state: EmergencyAllowanceStateEntity,
        activeOverride: List<PauseLogEntity>? = null,
    ): PauseAllowanceSnapshot {
        val logDao = database.pauseLogDao()
        val active = activeOverride ?: logDao.getActive()
        val all = logDao.getAll()
        val reserved = reservedSharedSeconds(active, now.elapsedRealtimeMs, now.bootCount)
        val resetTime = AllowanceTimeRules.normaliseResetTime(preferences.emergencyAllowanceResetTime)
        val zoneId = runCatching { ZoneId.of(state.resetZoneId) }.getOrDefault(now.zoneId)
        val anchor = state.resetScheduleAnchorAt.takeIf { it > 0L } ?: now.wallTimeMs
        val nextReset = AllowanceTimeRules.nextResetAt(anchor, resetTime, zoneId)
        return PauseAllowanceSnapshot(
            state = state,
            dailyAllowanceMinutes = preferences.dailyPauseAllowanceMinutes.coerceIn(1, 180),
            resetTime = resetTime,
            nextResetAt = nextReset,
            nowWallTimeMs = now.wallTimeMs,
            nowElapsedRealtimeMs = now.elapsedRealtimeMs,
            currentBootCount = now.bootCount,
            availableSecondsToday = (state.remainingSecondsToday - reserved).coerceAtLeast(0),
            reservedSecondsToday = reserved,
            grantsAvailable = listOf(state.extraGrant1UsedToday, state.extraGrant2UsedToday).count { !it },
            activePauses = active,
            history = all.filter { it.endedAt != null },
        )
    }

    private fun createInitialState(
        preferences: AppPreferencesEntity,
        now: AllowanceClockReading,
    ): EmergencyAllowanceStateEntity {
        val resetTime = AllowanceTimeRules.normaliseResetTime(preferences.emergencyAllowanceResetTime)
        return EmergencyAllowanceStateEntity(
            remainingSecondsToday = preferences.dailyPauseAllowanceMinutes.coerceIn(1, 180) * SECONDS_PER_MINUTE,
            lastResetAt = now.wallTimeMs,
            lastMeteredWallTime = now.wallTimeMs,
            lastMeteredElapsedRealtimeMs = now.elapsedRealtimeMs,
            lastMeteredBootCount = now.bootCount,
            lastObservedWallTime = now.wallTimeMs,
            lastObservedElapsedRealtimeMs = now.elapsedRealtimeMs,
            lastObservedBootCount = now.bootCount,
            resetTimeSnapshot = resetTime,
            resetZoneId = now.zoneId.id,
            resetScheduleAnchorAt = now.wallTimeMs,
            resetScheduleAnchorElapsedRealtimeMs = now.elapsedRealtimeMs,
            resetScheduleAnchorBootCount = now.bootCount,
        )
    }

    private suspend fun publish(snapshot: PauseAllowanceSnapshot) {
        _snapshot.value = snapshot
        _protectionPauseActive.value = snapshot.protectionPauseActive
        _activeAppUnlockPackages.value = snapshot.activeAppUnlockPackages
    }

    private fun nextMaintenanceDelay(
        snapshot: PauseAllowanceSnapshot,
        now: AllowanceClockReading,
    ): Long {
        val active = snapshot.activePauses
        if (active.isNotEmpty()) return ACTIVE_CHECKPOINT_MS

        val state = snapshot.state
        val nextReset = snapshot.nextResetAt
        val wallRemaining = (nextReset - now.wallTimeMs).coerceAtLeast(0L)
        val sameBoot = state.resetScheduleAnchorBootCount == now.bootCount
        val monotonicRemaining = if (sameBoot) {
            val expected = state.resetScheduleAnchorElapsedRealtimeMs +
                (nextReset - state.resetScheduleAnchorAt).coerceAtLeast(0L)
            (expected - now.elapsedRealtimeMs).coerceAtLeast(0L)
        } else {
            0L
        }
        return maxOf(wallRemaining, monotonicRemaining).coerceAtMost(MAX_IDLE_WAIT_MS).coerceAtLeast(1_000L)
    }

    private fun reservedSharedSeconds(
        active: List<PauseLogEntity>,
        nowElapsedRealtimeMs: Long,
        bootCount: Int,
    ): Int {
        val longestRemainingMs = active.asSequence()
            .filter { it.drawnFrom == DRAWN_FROM_SHARED_POOL && isOnCurrentBoot(it, bootCount) }
            .map { entry ->
                (entry.startedElapsedRealtimeMs + entry.durationMinutes * MINUTE_MS - nowElapsedRealtimeMs)
                    .coerceAtLeast(0L)
            }
            .maxOrNull() ?: 0L
        return ceil(longestRemainingMs / 1_000.0).toInt()
    }

    private fun validateCommand(command: AllowanceStartCommand): AllowanceStartResult? {
        if (command.durationMinutes !in 1..180 || command.scopeDescription.isBlank()) {
            return AllowanceStartResult.InvalidRequest
        }
        if (command.sourceAction !in ALLOWED_SOURCE_ACTIONS) return AllowanceStartResult.InvalidRequest
        when (command.sourceAction) {
            SOURCE_APP_BLOCKER -> {
                if (command.targetPackageName.isNullOrBlank() || !command.targetId.isNullOrBlank()) {
                    return AllowanceStartResult.InvalidRequest
                }
            }
            SOURCE_FOCUS_PROFILE -> {
                if (command.targetId.isNullOrBlank() || !command.targetPackageName.isNullOrBlank()) {
                    return AllowanceStartResult.InvalidRequest
                }
            }
            else -> {
                if (!command.targetPackageName.isNullOrBlank() || !command.targetId.isNullOrBlank()) {
                    return AllowanceStartResult.InvalidRequest
                }
            }
        }
        if (command.fundingSource == AllowanceFundingSource.EXTRA_GRANT && command.durationMinutes > GRANT_MINUTES) {
            return AllowanceStartResult.InvalidRequest
        }
        return null
    }

    private fun sameTarget(entry: PauseLogEntity, command: AllowanceStartCommand): Boolean = when (command.sourceAction) {
        SOURCE_APP_BLOCKER -> entry.targetPackageName == command.targetPackageName
        SOURCE_FOCUS_PROFILE -> entry.targetPackageName == command.targetId
        else -> true
    }

    private fun isOnCurrentBoot(entry: PauseLogEntity, currentBootCount: Int): Boolean =
        entry.startedBootCount == currentBootCount && entry.startedElapsedRealtimeMs > 0L

    companion object {
        const val SOURCE_PROTECTION_PAUSE = "protection_pause"
        const val SOURCE_APP_BLOCKER = "app_blocker"
        const val SOURCE_FOCUS_PROFILE = "schedule_blocker"
        const val SOURCE_REELS_SHORTS = "reels_shorts"
        const val SOURCE_FOCUS_SESSION_EARLY_EXIT = "focus_session_early_exit"

        const val DRAWN_FROM_SHARED_POOL = "shared_pool"
        const val DRAWN_FROM_EXTRA_GRANT_1 = "extra_grant_1"
        const val DRAWN_FROM_EXTRA_GRANT_2 = "extra_grant_2"

        const val GRANT_MINUTES = 10
        private const val SECONDS_PER_MINUTE = 60
        private const val MINUTE_MS = 60_000L
        private const val ACTIVE_CHECKPOINT_MS = 1_000L
        private const val MAX_IDLE_WAIT_MS = 6 * 60 * 60 * 1_000L

        private val ALLOWED_SOURCE_ACTIONS = setOf(
            SOURCE_PROTECTION_PAUSE,
            SOURCE_APP_BLOCKER,
            SOURCE_FOCUS_PROFILE,
            SOURCE_REELS_SHORTS,
            SOURCE_FOCUS_SESSION_EARLY_EXIT,
        )
    }
}
