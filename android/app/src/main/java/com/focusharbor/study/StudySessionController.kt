package com.focusharbor.study

import android.os.SystemClock
import com.focusharbor.data.db.dao.PomodoroSessionDao
import com.focusharbor.data.db.entity.AppPreferencesEntity
import com.focusharbor.data.db.entity.PomodoroSessionEntity
import com.focusharbor.data.repository.AllowanceStartResult
import java.time.LocalDate
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class PomodoroPhase {
    IDLE,
    FOCUS,
    SHORT_BREAK,
    LONG_BREAK,
}

enum class StudyPauseResult {
    PAUSED,
    BLOCKED_BY_STRICT_FOCUS,
    NOT_RUNNING,
}

interface StudyClock {
    fun wallTimeMs(): Long
    fun elapsedRealtimeMs(): Long
    fun localDateKey(): String
}

class AndroidStudyClock : StudyClock {
    override fun wallTimeMs(): Long = System.currentTimeMillis()
    override fun elapsedRealtimeMs(): Long = SystemClock.elapsedRealtime()
    override fun localDateKey(): String = LocalDate.now().toString()
}

interface PomodoroSessionStore {
    suspend fun insert(entity: PomodoroSessionEntity): Long
    suspend fun update(entity: PomodoroSessionEntity)
    suspend fun getById(id: Long): PomodoroSessionEntity?
}

class RoomPomodoroSessionStore(
    private val dao: PomodoroSessionDao,
) : PomodoroSessionStore {
    override suspend fun insert(entity: PomodoroSessionEntity): Long = dao.insert(entity)
    override suspend fun update(entity: PomodoroSessionEntity) = dao.update(entity)
    override suspend fun getById(id: Long): PomodoroSessionEntity? = dao.getById(id)
}

data class StudySessionUiState(
    val phase: PomodoroPhase = PomodoroPhase.IDLE,
    val strict: Boolean = false,
    val paused: Boolean = false,
    val plannedDurationSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val cycleIndex: Int = 0,
    val completedFocusCount: Int = 0,
    val startedAtMs: Long = 0L,
    val activeRowId: Long? = null,
    val activeSegmentType: String? = null,
    val focusMinutesSetting: Int = 25,
    val shortBreakMinutesSetting: Int = 5,
    val longBreakMinutesSetting: Int = 15,
    val longBreakEverySetting: Int = 4,
    val sessionStrictEnabled: Boolean = false,
) {
    val isRunning: Boolean
        get() = phase != PomodoroPhase.IDLE

    val isBreakPhase: Boolean
        get() = phase == PomodoroPhase.SHORT_BREAK || phase == PomodoroPhase.LONG_BREAK

    val elapsedSeconds: Int
        get() = (plannedDurationSeconds - remainingSeconds).coerceIn(0, plannedDurationSeconds)
}

/**
 * Minimal real Study / Pomodoro state machine (`02_AppFlow.md` §3b / §9a):
 * - Runs Focus -> Short/Long Break cycles using saved `AppPreferencesEntity` intervals.
 * - Strict Focus locks pause and early stop during Focus (offering only the separate once-a-day
 *   `strictBypassDay` release) and lifts automatically when the Break phase starts.
 * - Ending an unrestricted Focus segment early logs `stopped_early` and never charges Emergency Allowance.
 * - Ending a Break early starts the allowance and finalizes the same active Break under the controller
 *   mutex; stale requests do not start or charge an allowance.
 */
class StudySessionController(
    private val sessionStore: PomodoroSessionStore,
    private val clock: StudyClock,
) {
    private val mutex = Mutex()
    private val _state = MutableStateFlow(StudySessionUiState())
    val state: StateFlow<StudySessionUiState> = _state.asStateFlow()

    suspend fun startFocusSession(preferences: AppPreferencesEntity): Boolean = mutex.withLock {
        if (_state.value.isRunning) return@withLock false
        val focusMin = preferences.pomodoroFocusMinutes.coerceIn(5, 90)
        val shortMin = preferences.pomodoroShortBreakMinutes.coerceIn(1, 14)
        val longMin = preferences.pomodoroLongBreakMinutes.coerceIn(15, 30)
        val every = preferences.pomodoroLongBreakEvery.coerceIn(2, 6)
        val strict = preferences.strictFocusDefault

        val now = clock.wallTimeMs()
        val plannedSeconds = focusMin * 60
        val rowId = sessionStore.insert(
            PomodoroSessionEntity(
                segmentType = SEGMENT_FOCUS,
                plannedDurationSeconds = plannedSeconds,
                actualDurationSeconds = null,
                status = STATUS_RUNNING,
                strict = strict,
                linkedSubjectId = null,
                startedAt = now,
                endedAt = null,
                cycleIndex = 1,
            ),
        )
        _state.value = StudySessionUiState(
            phase = PomodoroPhase.FOCUS,
            strict = strict,
            paused = false,
            plannedDurationSeconds = plannedSeconds,
            remainingSeconds = plannedSeconds,
            cycleIndex = 1,
            completedFocusCount = 0,
            startedAtMs = now,
            activeRowId = rowId,
            activeSegmentType = SEGMENT_FOCUS,
            focusMinutesSetting = focusMin,
            shortBreakMinutesSetting = shortMin,
            longBreakMinutesSetting = longMin,
            longBreakEverySetting = every,
            sessionStrictEnabled = strict,
        )
        true
    }

    suspend fun pause(): StudyPauseResult = mutex.withLock {
        val current = _state.value
        if (!current.isRunning || current.paused) return@withLock StudyPauseResult.NOT_RUNNING
        if (current.phase == PomodoroPhase.FOCUS && current.strict) {
            return@withLock StudyPauseResult.BLOCKED_BY_STRICT_FOCUS
        }
        _state.value = current.copy(paused = true)
        StudyPauseResult.PAUSED
    }

    suspend fun resume(): Boolean = mutex.withLock {
        val current = _state.value
        if (!current.isRunning || !current.paused) return@withLock false
        _state.value = current.copy(paused = false)
        true
    }

    suspend fun tick(elapsedSeconds: Int = 1) = mutex.withLock {
        if (elapsedSeconds <= 0) return@withLock
        val current = _state.value
        if (!current.isRunning || current.paused) return@withLock

        val nextRemaining = (current.remainingSeconds - elapsedSeconds).coerceAtLeast(0)
        if (nextRemaining > 0) {
            _state.value = current.copy(remainingSeconds = nextRemaining)
            return@withLock
        }

        transitionCompletedSegmentLocked(current, clock.wallTimeMs())
    }

    /**
     * Completes an active unrestricted Focus segment and starts the ensuing Short/Long Break.
     * Refused when not in an unrestricted Focus phase; never charges Emergency Allowance.
     */
    suspend fun completeUnrestrictedFocusToBreak(): Boolean = mutex.withLock {
        val current = _state.value
        if (current.phase != PomodoroPhase.FOCUS || current.strict) return@withLock false
        transitionCompletedSegmentLocked(current, clock.wallTimeMs())
        true
    }

    /**
     * Stops an unrestricted Focus segment early and logs it as `stopped_early`.
     * Never charges Emergency Allowance (`02_AppFlow.md` §9a / prompt contract).
     */
    suspend fun stopUnrestrictedFocusEarly(): Boolean = mutex.withLock {
        val current = _state.value
        if (current.phase != PomodoroPhase.FOCUS || current.strict) return@withLock false
        finalizeActiveRowLocked(current, STATUS_STOPPED_EARLY, clock.wallTimeMs())
        _state.value = StudySessionUiState()
        true
    }

    fun canUseStrictBypassToday(strictBypassDay: String?): Boolean =
        strictBypassDay != clock.localDateKey()

    /**
     * Releases a running Strict Focus session via the once-a-day biometric/PIN bypass (`strictBypassDay`),
     * completely separate from Emergency Allowance / Break Early Exit (`02_AppFlow.md` §3b).
     */
    suspend fun completeStrictFocusBypass(
        strictBypassDay: String?,
        persistStrictBypassDay: suspend (String) -> Unit,
    ): Boolean = mutex.withLock {
        val current = _state.value
        if (current.phase != PomodoroPhase.FOCUS || !current.strict) return@withLock false
        val today = clock.localDateKey()
        if (strictBypassDay == today) return@withLock false

        persistStrictBypassDay(today)
        finalizeActiveRowLocked(current, STATUS_STOPPED_EARLY, clock.wallTimeMs())
        _state.value = StudySessionUiState()
        true
    }

    fun remainingBreakMinutesForEarlyExit(): Int? {
        val current = _state.value
        if (!current.isBreakPhase) return null
        return StudyEarlyExitPolicy.remainingBreakMinutes(current.remainingSeconds)
    }

    /**
     * Starts the confirmed allowance and finalizes the same Break segment as one serialized action.
     * If the Break ended or changed while the PIN dialog was open, `startAllowance` is not called.
     * The active remainder is recalculated at confirmation so elapsed PIN-entry time is not overcharged.
     */
    suspend fun startBreakEarlyExitWithAllowance(
        expectedSegmentRowId: Long,
        startAllowance: suspend (remainingMinutes: Int) -> AllowanceStartResult,
    ): AllowanceStartResult? = mutex.withLock {
        val current = _state.value
        if (!current.isBreakPhase || current.activeRowId != expectedSegmentRowId) return@withLock null
        val remainingMinutes = StudyEarlyExitPolicy.remainingBreakMinutes(current.remainingSeconds)
            ?: return@withLock null

        val result = startAllowance(remainingMinutes)
        if (result is AllowanceStartResult.Started) {
            finalizeActiveRowLocked(current, STATUS_STOPPED_EARLY, clock.wallTimeMs())
            _state.value = StudySessionUiState()
        }
        result
    }

    suspend fun runTickerLoop() {
        var lastTickElapsedMs = clock.elapsedRealtimeMs()
        while (currentCoroutineContext().isActive) {
            delay(TICK_POLL_MS)
            val nowElapsed = clock.elapsedRealtimeMs()
            val deltaSeconds = ((nowElapsed - lastTickElapsedMs) / 1_000L).toInt()
            if (deltaSeconds >= 1) {
                lastTickElapsedMs += deltaSeconds * 1_000L
                val current = _state.value
                if (current.isRunning && !current.paused) {
                    tick(deltaSeconds)
                }
            }
        }
    }

    private suspend fun transitionCompletedSegmentLocked(
        current: StudySessionUiState,
        nowWallMs: Long,
    ) {
        finalizeActiveRowLocked(current, STATUS_COMPLETED, nowWallMs)
        when (current.phase) {
            PomodoroPhase.FOCUS -> {
                val newCompletedCount = current.completedFocusCount + 1
                val isLongBreak = newCompletedCount % current.longBreakEverySetting == 0
                val nextPhase = if (isLongBreak) PomodoroPhase.LONG_BREAK else PomodoroPhase.SHORT_BREAK
                val nextType = if (isLongBreak) SEGMENT_LONG_BREAK else SEGMENT_SHORT_BREAK
                val breakMinutes = if (isLongBreak) current.longBreakMinutesSetting else current.shortBreakMinutesSetting
                val plannedSeconds = breakMinutes * 60
                // 02_AppFlow.md §3b: Strict Focus lifts for the break.
                val rowId = sessionStore.insert(
                    PomodoroSessionEntity(
                        segmentType = nextType,
                        plannedDurationSeconds = plannedSeconds,
                        actualDurationSeconds = null,
                        status = STATUS_RUNNING,
                        strict = false,
                        linkedSubjectId = null,
                        startedAt = nowWallMs,
                        endedAt = null,
                        cycleIndex = current.cycleIndex,
                    ),
                )
                _state.value = current.copy(
                    phase = nextPhase,
                    strict = false,
                    paused = false,
                    plannedDurationSeconds = plannedSeconds,
                    remainingSeconds = plannedSeconds,
                    completedFocusCount = newCompletedCount,
                    startedAtMs = nowWallMs,
                    activeRowId = rowId,
                    activeSegmentType = nextType,
                )
            }
            PomodoroPhase.SHORT_BREAK, PomodoroPhase.LONG_BREAK -> {
                val nextCycle = current.cycleIndex + 1
                val plannedSeconds = current.focusMinutesSetting * 60
                val nextStrict = current.sessionStrictEnabled
                val rowId = sessionStore.insert(
                    PomodoroSessionEntity(
                        segmentType = SEGMENT_FOCUS,
                        plannedDurationSeconds = plannedSeconds,
                        actualDurationSeconds = null,
                        status = STATUS_RUNNING,
                        strict = nextStrict,
                        linkedSubjectId = null,
                        startedAt = nowWallMs,
                        endedAt = null,
                        cycleIndex = nextCycle,
                    ),
                )
                _state.value = current.copy(
                    phase = PomodoroPhase.FOCUS,
                    strict = nextStrict,
                    paused = false,
                    plannedDurationSeconds = plannedSeconds,
                    remainingSeconds = plannedSeconds,
                    cycleIndex = nextCycle,
                    startedAtMs = nowWallMs,
                    activeRowId = rowId,
                    activeSegmentType = SEGMENT_FOCUS,
                )
            }
            PomodoroPhase.IDLE -> Unit
        }
    }

    private suspend fun finalizeActiveRowLocked(
        current: StudySessionUiState,
        terminalStatus: String,
        endedAtMs: Long,
    ) {
        val rowId = current.activeRowId ?: return
        val existing = sessionStore.getById(rowId)
            ?: PomodoroSessionEntity(
                id = rowId,
                segmentType = current.activeSegmentType ?: SEGMENT_FOCUS,
                plannedDurationSeconds = current.plannedDurationSeconds,
                actualDurationSeconds = null,
                status = STATUS_RUNNING,
                strict = current.strict,
                linkedSubjectId = null,
                startedAt = current.startedAtMs,
                endedAt = null,
                cycleIndex = current.cycleIndex,
            )
        sessionStore.update(
            existing.copy(
                actualDurationSeconds = current.elapsedSeconds,
                status = terminalStatus,
                endedAt = endedAtMs,
            ),
        )
    }

    companion object {
        const val SEGMENT_FOCUS = "focus"
        const val SEGMENT_SHORT_BREAK = "short_break"
        const val SEGMENT_LONG_BREAK = "long_break"

        const val STATUS_RUNNING = "running"
        const val STATUS_COMPLETED = "completed"
        const val STATUS_STOPPED_EARLY = "stopped_early"

        private const val TICK_POLL_MS = 1_000L
    }
}
