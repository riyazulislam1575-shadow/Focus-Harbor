package com.focusharbor.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.focusharbor.data.datastore.StartupPreferences
import com.focusharbor.data.datastore.StartupPreferencesStore
import com.focusharbor.data.db.FocusHarborDatabase
import com.focusharbor.data.db.entity.AppPreferencesEntity
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PauseAllowanceRepositoryBehaviorTest {

    private lateinit var context: Context
    private lateinit var database: FocusHarborDatabase
    private lateinit var preferencesRepository: AppPreferencesRepository
    private var persistentDatabaseName: String? = null
    private lateinit var clock: MutableAllowanceClock
    private lateinit var repository: PauseAllowanceRepository

    @Before
    fun setUp() = runBlocking {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, FocusHarborDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        database.appPreferencesDao().insertIfAbsent(
            PrototypeDefaults.defaultAppPreferencesEntity().copy(
                protectionEnabled = true,
                dailyPauseAllowanceMinutes = 30,
                emergencyAllowanceResetTime = "00:00",
            ),
        )
        preferencesRepository = AppPreferencesRepository(
            dao = database.appPreferencesDao(),
            dataStore = NoOpStartupPreferencesStore(),
        )
        clock = MutableAllowanceClock(
            AllowanceClockReading(
                wallTimeMs = Instant.parse("2026-12-01T12:00:00Z").toEpochMilli(),
                elapsedRealtimeMs = 100_000L,
                bootCount = 7,
                zoneId = ZoneId.of("UTC"),
            ),
        )
        repository = newRepository()
    }

    @After
    fun tearDown() {
        if (::database.isInitialized) database.close()
        persistentDatabaseName?.let(context::deleteDatabase)
        persistentDatabaseName = null
    }

    @Test
    fun quickPauseUsesSharedPoolAndCannotUseAnExtraGrant() = runBlocking {
        val grantAttempt = repository.startRequest(
            command(
                sourceAction = PauseAllowanceRepository.SOURCE_PROTECTION_PAUSE,
                durationMinutes = 1,
                fundingSource = AllowanceFundingSource.EXTRA_GRANT,
            ),
        )
        assertEquals(AllowanceStartResult.InvalidRequest, grantAttempt)

        val quickPauseId = startedId(repository.startQuickPause(durationMinutes = 5))
        val active = requireNotNull(repository.snapshotFlow.value).activePauses.single()
        assertEquals(PauseAllowanceRepository.SOURCE_PROTECTION_PAUSE, active.sourceAction)
        assertEquals(PauseAllowanceRepository.DRAWN_FROM_SHARED_POOL, active.drawnFrom)

        clock.advanceBy(2 * MINUTE_MS)
        assertEquals(AllowanceEndResult.Ended, repository.endPause(quickPauseId))
        val snapshot = repository.reconcileNow()
        assertEquals(28 * 60, snapshot.state.remainingSecondsToday)
        assertEquals(2, snapshot.grantsAvailable)
        assertTrue(snapshot.activePauses.isEmpty())

        preferencesRepository.updateProtectionState(enabled = false, tamperFlag = null)
        assertEquals(
            AllowanceStartResult.ProtectionOff,
            repository.startQuickPause(durationMinutes = 1),
        )
    }

    @Test
    fun endingEarlyChargesOnlyActualSharedPoolUseAndReleasesUnusedReservation() = runBlocking {
        val logId = startedId(
            repository.startRequest(
                command(
                    sourceAction = PauseAllowanceRepository.SOURCE_REELS_SHORTS,
                    durationMinutes = 10,
                ),
            ),
        )
        assertEquals(20 * 60, requireNotNull(repository.snapshotFlow.value).availableSecondsToday)

        clock.advanceBy(4 * MINUTE_MS)
        assertEquals(AllowanceEndResult.Ended, repository.endPause(logId))

        val snapshot = repository.reconcileNow()
        val log = database.pauseLogDao().getAll().single()
        assertEquals(26 * 60, snapshot.state.remainingSecondsToday)
        assertEquals(26 * 60, snapshot.availableSecondsToday)
        assertEquals(0, snapshot.reservedSecondsToday)
        assertEquals(4 * 60, log.actualUsedSeconds)
        assertNotNull(log.endedAt)
        assertTrue(snapshot.activePauses.isEmpty())
    }

    @Test
    fun overlappingSharedPoolActionsAreChargedByTheirTimeUnionOnly() = runBlocking {
        val firstId = startedId(
            repository.startRequest(appBlocker("com.example.first", durationMinutes = 10)),
        )
        clock.advanceBy(2 * MINUTE_MS)
        val secondId = startedId(
            repository.startRequest(focusProfile("profile-two", durationMinutes = 10)),
        )

        // First action runs from t=0 to t=5; second runs from t=2 to t=12.
        // Ending the first early must charge the shared interval once and leave the second active.
        clock.advanceBy(3 * MINUTE_MS)
        assertEquals(AllowanceEndResult.Ended, repository.endPause(firstId))
        val afterEarlyEnd = requireNotNull(repository.snapshotFlow.value)
        assertEquals(25 * 60, afterEarlyEnd.state.remainingSecondsToday)
        assertEquals(7 * 60, afterEarlyEnd.reservedSecondsToday)
        assertEquals(18 * 60, afterEarlyEnd.availableSecondsToday)
        assertEquals(1, afterEarlyEnd.activePauses.size)

        clock.advanceBy(7 * MINUTE_MS)
        val snapshot = repository.reconcileNow()
        val logs = database.pauseLogDao().getAll().associateBy { it.id }

        // The union is 12 minutes, although the two history rows each record their own 5/10 minutes.
        assertEquals(18 * 60, snapshot.state.remainingSecondsToday)
        assertTrue(snapshot.activePauses.isEmpty())
        assertEquals(5 * 60, logs.getValue(firstId).actualUsedSeconds)
        assertEquals(10 * 60, logs.getValue(secondId).actualUsedSeconds)
        assertNotNull(logs.getValue(firstId).endedAt)
        assertNotNull(logs.getValue(secondId).endedAt)
    }

    @Test
    fun extraGrantUseDoesNotSpendPoolAndPoolUseDoesNotConsumeGrant() = runBlocking {
        val grantId = startedId(
            repository.startRequest(
                appBlocker(
                    "com.example.grant",
                    durationMinutes = 10,
                    fundingSource = AllowanceFundingSource.EXTRA_GRANT,
                ),
            ),
        )
        val poolId = startedId(
            repository.startRequest(
                command(
                    sourceAction = PauseAllowanceRepository.SOURCE_REELS_SHORTS,
                    durationMinutes = 5,
                    fundingSource = AllowanceFundingSource.SHARED_POOL,
                ),
            ),
        )

        clock.advanceBy(4 * MINUTE_MS)
        assertEquals(AllowanceEndResult.Ended, repository.endPause(poolId))
        assertEquals(AllowanceEndResult.Ended, repository.endPause(grantId))
        val snapshot = repository.reconcileNow()
        val logs = database.pauseLogDao().getAll().associateBy { it.id }

        assertEquals(26 * 60, snapshot.state.remainingSecondsToday)
        assertEquals(1, snapshot.grantsAvailable)
        assertTrue(snapshot.state.extraGrant1UsedToday)
        assertFalse(snapshot.state.extraGrant2UsedToday)
        assertEquals(PauseAllowanceRepository.DRAWN_FROM_EXTRA_GRANT_1, logs.getValue(grantId).drawnFrom)
        assertEquals(4 * 60, logs.getValue(grantId).actualUsedSeconds)
        assertEquals(PauseAllowanceRepository.DRAWN_FROM_SHARED_POOL, logs.getValue(poolId).drawnFrom)
        assertEquals(4 * 60, logs.getValue(poolId).actualUsedSeconds)
        assertTrue(snapshot.activePauses.isEmpty())
    }

    @Test
    fun expiredExtraGrantEndsWithoutSpendingSharedPool() = runBlocking {
        val grantId = startedId(
            repository.startRequest(
                appBlocker(
                    "com.example.expiring-grant",
                    durationMinutes = 1,
                    fundingSource = AllowanceFundingSource.EXTRA_GRANT,
                ),
            ),
        )

        clock.advanceBy(MINUTE_MS)
        val snapshot = repository.reconcileNow()
        val log = database.pauseLogDao().getAll().single()

        assertTrue(snapshot.activePauses.isEmpty())
        assertEquals(30 * 60, snapshot.state.remainingSecondsToday)
        assertEquals(1, snapshot.grantsAvailable)
        assertTrue(snapshot.state.extraGrant1UsedToday)
        assertEquals(1 * 60, log.actualUsedSeconds)
        assertNotNull(log.endedAt)
        assertEquals(grantId, log.id)
    }

    @Test
    fun exhaustedPoolClosesActiveActionAndRejectsAnotherStart() = runBlocking {
        preferencesRepository.setDailyPauseAllowanceMinutes(2)
        val logId = startedId(
            repository.startRequest(
                command(
                    sourceAction = PauseAllowanceRepository.SOURCE_REELS_SHORTS,
                    durationMinutes = 2,
                ),
            ),
        )

        clock.advanceBy(2 * MINUTE_MS)
        val snapshot = repository.reconcileNow()
        val log = database.pauseLogDao().getAll().single()
        val rejected = repository.startRequest(
            command(
                sourceAction = PauseAllowanceRepository.SOURCE_FOCUS_SESSION_EARLY_EXIT,
                durationMinutes = 1,
            ),
        )

        assertEquals(0, snapshot.state.remainingSecondsToday)
        assertEquals(0, snapshot.availableSecondsToday)
        assertTrue(snapshot.activePauses.isEmpty())
        assertEquals(2 * 60, log.actualUsedSeconds)
        assertNotNull(log.endedAt)
        assertEquals(AllowanceStartResult.InsufficientAllowance, rejected)
        assertEquals(logId, log.id)
    }

    @Test
    fun scheduledResetEndsActivePoolAndGrantActionsAndRefillsExactlyOnce() = runBlocking {
        val midnight = Instant.parse("2026-12-02T00:00:00Z").toEpochMilli()
        clock.set(
            AllowanceClockReading(
                wallTimeMs = Instant.parse("2026-12-01T23:58:00Z").toEpochMilli(),
                elapsedRealtimeMs = 5_000_000L,
                bootCount = 7,
                zoneId = ZoneId.of("UTC"),
            ),
        )
        preferencesRepository.setEmergencyAllowanceResetTime("00:00")

        repository.startRequest(
            command(
                sourceAction = PauseAllowanceRepository.SOURCE_REELS_SHORTS,
                durationMinutes = 10,
            ),
        )
        repository.startRequest(
            appBlocker(
                "com.example.grant-one",
                durationMinutes = 10,
                fundingSource = AllowanceFundingSource.EXTRA_GRANT,
            ),
        )
        repository.startRequest(
            focusProfile(
                "grant-profile",
                durationMinutes = 10,
                fundingSource = AllowanceFundingSource.EXTRA_GRANT,
            ),
        )

        preferencesRepository.setDailyPauseAllowanceMinutes(45)
        val beforeReset = repository.reconcileNow()
        assertEquals(30 * 60, beforeReset.state.remainingSecondsToday)

        // Reconcile 30 seconds after midnight; actions must still end and meter at the boundary.
        clock.advanceBy(2 * MINUTE_MS + 30_000L)
        val resetSnapshot = repository.reconcileNow()
        val logsAtReset = database.pauseLogDao().getAll()
        val repeatedSnapshot = repository.reconcileNow()

        assertEquals(midnight, resetSnapshot.state.lastResetAt)
        assertEquals(45 * 60, resetSnapshot.state.remainingSecondsToday)
        assertEquals(2, resetSnapshot.grantsAvailable)
        assertFalse(resetSnapshot.state.extraGrant1UsedToday)
        assertFalse(resetSnapshot.state.extraGrant2UsedToday)
        assertTrue(resetSnapshot.activePauses.isEmpty())
        assertEquals(3, logsAtReset.size)
        assertTrue(logsAtReset.all { it.endedAt == midnight && it.actualUsedSeconds == 2 * 60 })
        assertEquals(45 * 60, repeatedSnapshot.state.remainingSecondsToday)
        assertEquals(midnight, repeatedSnapshot.state.lastResetAt)
    }

    @Test
    fun databaseReopenReconcilesPersistedUseAfterProcessDeathWithoutDoubleCharging() = runBlocking {
        val name = "pause-allowance-process-recreation-test"
        persistentDatabaseName = name
        context.deleteDatabase(name)
        database.close()
        database = Room.databaseBuilder(context, FocusHarborDatabase::class.java, name)
            .allowMainThreadQueries()
            .build()
        database.appPreferencesDao().insertIfAbsent(
            PrototypeDefaults.defaultAppPreferencesEntity().copy(
                protectionEnabled = true,
                dailyPauseAllowanceMinutes = 30,
                emergencyAllowanceResetTime = "00:00",
            ),
        )
        preferencesRepository = AppPreferencesRepository(
            dao = database.appPreferencesDao(),
            dataStore = NoOpStartupPreferencesStore(),
        )
        repository = newRepository()

        val poolId = startedId(
            repository.startRequest(
                command(
                    sourceAction = PauseAllowanceRepository.SOURCE_REELS_SHORTS,
                    durationMinutes = 10,
                ),
            ),
        )
        val grantId = startedId(
            repository.startRequest(
                appBlocker(
                    "com.example.process-grant",
                    durationMinutes = 10,
                    fundingSource = AllowanceFundingSource.EXTRA_GRANT,
                ),
            ),
        )
        clock.advanceBy(4 * MINUTE_MS)

        // Closing and reopening the file-backed Room database drops process-local repository state.
        database.close()
        database = Room.databaseBuilder(context, FocusHarborDatabase::class.java, name)
            .allowMainThreadQueries()
            .build()
        preferencesRepository = AppPreferencesRepository(
            dao = database.appPreferencesDao(),
            dataStore = NoOpStartupPreferencesStore(),
        )
        val recreatedRepository = newRepository()
        val afterRecreation = recreatedRepository.reconcileNow()
        val afterRepeatedReconcile = recreatedRepository.reconcileNow()
        val activeLogs = database.pauseLogDao().getActive().associateBy { it.id }

        assertEquals(26 * 60, afterRecreation.state.remainingSecondsToday)
        assertEquals(4 * 60, activeLogs.getValue(poolId).actualUsedSeconds)
        assertEquals(4 * 60, activeLogs.getValue(grantId).actualUsedSeconds)
        assertEquals(1, afterRecreation.grantsAvailable)
        assertTrue(afterRecreation.state.extraGrant1UsedToday)
        assertEquals(6 * 60, afterRecreation.reservedSecondsToday)
        assertEquals(26 * 60, afterRepeatedReconcile.state.remainingSecondsToday)
        assertEquals(2, afterRepeatedReconcile.activePauses.size)

        assertEquals(AllowanceEndResult.Ended, recreatedRepository.endPause(poolId))
        assertEquals(AllowanceEndResult.Ended, recreatedRepository.endPause(grantId))
        assertEquals(26 * 60, recreatedRepository.reconcileNow().state.remainingSecondsToday)
        assertTrue(database.pauseLogDao().getActive().isEmpty())
    }

    @Test
    fun rebootClosesActivePoolAndGrantRowsInsteadOfResumingThem() = runBlocking {
        val poolId = startedId(
            repository.startRequest(appBlocker("com.example.pool", durationMinutes = 10)),
        )
        val grantId = startedId(
            repository.startRequest(
                focusProfile(
                    "profile-grant",
                    durationMinutes = 10,
                    fundingSource = AllowanceFundingSource.EXTRA_GRANT,
                ),
            ),
        )
        clock.advanceBy(2 * MINUTE_MS)
        repository.reconcileNow() // Persist the last same-boot usage checkpoint.
        clock.reboot(downtimeMs = 1_000L)

        val restartedRepository = newRepository()
        val afterReboot = restartedRepository.reconcileNow()
        val logs = database.pauseLogDao().getAll().associateBy { it.id }
        val repeated = restartedRepository.reconcileNow()

        assertTrue(afterReboot.activePauses.isEmpty())
        assertEquals(28 * 60, afterReboot.state.remainingSecondsToday)
        assertEquals(1, afterReboot.grantsAvailable)
        assertEquals(2 * 60, logs.getValue(poolId).actualUsedSeconds)
        assertEquals(2 * 60, logs.getValue(grantId).actualUsedSeconds)
        assertNotNull(logs.getValue(poolId).endedAt)
        assertNotNull(logs.getValue(grantId).endedAt)
        assertEquals(28 * 60, repeated.state.remainingSecondsToday)
        assertTrue(repeated.activePauses.isEmpty())
    }

    @Test
    fun forwardWallClockJumpResetTimeEditAndTimezoneChangeDoNotRefillEarly() = runBlocking {
        clock.set(
            AllowanceClockReading(
                wallTimeMs = Instant.parse("2026-12-01T23:58:00Z").toEpochMilli(),
                elapsedRealtimeMs = 8_000_000L,
                bootCount = 7,
                zoneId = ZoneId.of("UTC"),
            ),
        )
        preferencesRepository.setEmergencyAllowanceResetTime("00:00")
        repository.startRequest(
            command(
                sourceAction = PauseAllowanceRepository.SOURCE_REELS_SHORTS,
                durationMinutes = 5,
            ),
        )

        clock.advanceBy(MINUTE_MS)
        clock.jumpWallBy(2 * MINUTE_MS) // Wall clock crosses midnight; monotonic time has not.
        val afterForwardJump = repository.reconcileNow()
        preferencesRepository.setEmergencyAllowanceResetTime("01:00")
        val afterResetTimeEdit = repository.reconcileNow()
        clock.changeZone(ZoneId.of("Asia/Dhaka"))
        val afterZoneChange = repository.reconcileNow()

        assertEquals(29 * 60, afterForwardJump.state.remainingSecondsToday)
        assertEquals(29 * 60, afterResetTimeEdit.state.remainingSecondsToday)
        assertEquals(29 * 60, afterZoneChange.state.remainingSecondsToday)
        assertEquals(1, afterZoneChange.activePauses.size)
        assertFalse(afterZoneChange.state.extraGrant1UsedToday)
        assertFalse(afterZoneChange.state.extraGrant2UsedToday)
    }

    @Test
    fun overdueResetReconcilesOnceWhenResetTimeChangesAfterOldBoundary() = runBlocking {
        val midnight = Instant.parse("2026-12-02T00:00:00Z").toEpochMilli()
        val observedAt = Instant.parse("2026-12-02T00:03:00Z").toEpochMilli()
        clock.set(
            AllowanceClockReading(
                wallTimeMs = Instant.parse("2026-12-01T23:58:00Z").toEpochMilli(),
                elapsedRealtimeMs = 5_000_000L,
                bootCount = 7,
                zoneId = ZoneId.of("UTC"),
            ),
        )
        preferencesRepository.setEmergencyAllowanceResetTime("00:00")

        val poolId = startedId(
            repository.startRequest(
                command(
                    sourceAction = PauseAllowanceRepository.SOURCE_REELS_SHORTS,
                    durationMinutes = 10,
                ),
            ),
        )
        val grant1Id = startedId(
            repository.startRequest(
                appBlocker(
                    "com.example.overdue-edit-grant-1",
                    durationMinutes = 10,
                    fundingSource = AllowanceFundingSource.EXTRA_GRANT,
                ),
            ),
        )
        val grant2Id = startedId(
            repository.startRequest(
                focusProfile(
                    "overdue-edit-grant-2",
                    durationMinutes = 10,
                    fundingSource = AllowanceFundingSource.EXTRA_GRANT,
                ),
            ),
        )
        preferencesRepository.setDailyPauseAllowanceMinutes(45)

        val beforeReset = repository.reconcileNow()
        assertEquals(30 * 60, beforeReset.state.remainingSecondsToday)
        assertEquals(0, beforeReset.grantsAvailable)
        assertTrue(beforeReset.state.extraGrant1UsedToday)
        assertTrue(beforeReset.state.extraGrant2UsedToday)
        assertEquals(3, beforeReset.activePauses.size)

        // Advance both clocks past the stored 00:00 boundary, then edit reset time to 00:01
        // (which is already between midnight and 00:03) before reconciling.
        clock.advanceBy(5 * MINUTE_MS)
        preferencesRepository.setEmergencyAllowanceResetTime("00:01")

        val resetSnapshot = repository.reconcileNow()
        val repeatedSnapshot = repository.reconcileNow()
        val logs = database.pauseLogDao().getAll().associateBy { it.id }

        assertEquals(midnight, resetSnapshot.state.lastResetAt)
        assertEquals("00:01", resetSnapshot.state.resetTimeSnapshot)
        assertEquals(observedAt, resetSnapshot.state.resetScheduleAnchorAt)
        assertEquals(
            Instant.parse("2026-12-03T00:01:00Z").toEpochMilli(),
            resetSnapshot.nextResetAt,
        )
        assertEquals(45 * 60, resetSnapshot.state.remainingSecondsToday)
        assertEquals(2, resetSnapshot.grantsAvailable)
        assertFalse(resetSnapshot.state.extraGrant1UsedToday)
        assertFalse(resetSnapshot.state.extraGrant2UsedToday)
        assertTrue(resetSnapshot.activePauses.isEmpty())
        assertEquals(3, logs.size)
        assertEquals(midnight, logs.getValue(poolId).endedAt)
        assertEquals(2 * 60, logs.getValue(poolId).actualUsedSeconds)
        assertEquals(midnight, logs.getValue(grant1Id).endedAt)
        assertEquals(2 * 60, logs.getValue(grant1Id).actualUsedSeconds)
        assertEquals(midnight, logs.getValue(grant2Id).endedAt)
        assertEquals(2 * 60, logs.getValue(grant2Id).actualUsedSeconds)

        // Repeated reconciliation must stay idempotent and must not trigger a second reset at 00:01.
        assertEquals(45 * 60, repeatedSnapshot.state.remainingSecondsToday)
        assertEquals(midnight, repeatedSnapshot.state.lastResetAt)
        assertEquals(2, repeatedSnapshot.grantsAvailable)
        assertFalse(repeatedSnapshot.state.extraGrant1UsedToday)
        assertFalse(repeatedSnapshot.state.extraGrant2UsedToday)

        startedId(
            repository.startRequest(
                command(
                    sourceAction = PauseAllowanceRepository.SOURCE_REELS_SHORTS,
                    durationMinutes = 1,
                ),
            ),
        )
        clock.advanceBy(MINUTE_MS)
        val afterPostResetUse = repository.reconcileNow()
        assertEquals(44 * 60, afterPostResetUse.state.remainingSecondsToday)
        assertEquals(midnight, afterPostResetUse.state.lastResetAt)
    }

    @Test
    fun overdueResetReconcilesOnceWhenTimezoneChangesAfterOldBoundary() = runBlocking {
        val midnight = Instant.parse("2026-12-02T00:00:00Z").toEpochMilli()
        val observedAt = Instant.parse("2026-12-02T00:00:30Z").toEpochMilli()
        clock.set(
            AllowanceClockReading(
                wallTimeMs = Instant.parse("2026-12-01T23:58:00Z").toEpochMilli(),
                elapsedRealtimeMs = 6_000_000L,
                bootCount = 7,
                zoneId = ZoneId.of("UTC"),
            ),
        )
        preferencesRepository.setEmergencyAllowanceResetTime("00:00")

        val poolId = startedId(
            repository.startRequest(
                command(
                    sourceAction = PauseAllowanceRepository.SOURCE_REELS_SHORTS,
                    durationMinutes = 10,
                ),
            ),
        )
        val grant1Id = startedId(
            repository.startRequest(
                appBlocker(
                    "com.example.overdue-zone-grant-1",
                    durationMinutes = 10,
                    fundingSource = AllowanceFundingSource.EXTRA_GRANT,
                ),
            ),
        )
        val grant2Id = startedId(
            repository.startRequest(
                focusProfile(
                    "overdue-zone-grant-2",
                    durationMinutes = 10,
                    fundingSource = AllowanceFundingSource.EXTRA_GRANT,
                ),
            ),
        )
        preferencesRepository.setDailyPauseAllowanceMinutes(45)

        val beforeReset = repository.reconcileNow()
        assertEquals(30 * 60, beforeReset.state.remainingSecondsToday)
        assertEquals(0, beforeReset.grantsAvailable)
        assertTrue(beforeReset.state.extraGrant1UsedToday)
        assertTrue(beforeReset.state.extraGrant2UsedToday)
        assertEquals(3, beforeReset.activePauses.size)

        // Advance both clocks 30s past UTC midnight, then switch timezone before reconciling.
        clock.advanceBy(2 * MINUTE_MS + 30_000L)
        clock.changeZone(ZoneId.of("Asia/Dhaka"))

        val resetSnapshot = repository.reconcileNow()
        val repeatedSnapshot = repository.reconcileNow()
        val logs = database.pauseLogDao().getAll().associateBy { it.id }

        assertEquals(midnight, resetSnapshot.state.lastResetAt)
        assertEquals("Asia/Dhaka", resetSnapshot.state.resetZoneId)
        assertEquals(observedAt, resetSnapshot.state.resetScheduleAnchorAt)
        assertEquals(
            Instant.parse("2026-12-02T18:00:00Z").toEpochMilli(),
            resetSnapshot.nextResetAt,
        )
        assertEquals(45 * 60, resetSnapshot.state.remainingSecondsToday)
        assertEquals(2, resetSnapshot.grantsAvailable)
        assertFalse(resetSnapshot.state.extraGrant1UsedToday)
        assertFalse(resetSnapshot.state.extraGrant2UsedToday)
        assertTrue(resetSnapshot.activePauses.isEmpty())
        assertEquals(3, logs.size)
        assertEquals(midnight, logs.getValue(poolId).endedAt)
        assertEquals(2 * 60, logs.getValue(poolId).actualUsedSeconds)
        assertEquals(midnight, logs.getValue(grant1Id).endedAt)
        assertEquals(2 * 60, logs.getValue(grant1Id).actualUsedSeconds)
        assertEquals(midnight, logs.getValue(grant2Id).endedAt)
        assertEquals(2 * 60, logs.getValue(grant2Id).actualUsedSeconds)

        assertEquals(45 * 60, repeatedSnapshot.state.remainingSecondsToday)
        assertEquals(midnight, repeatedSnapshot.state.lastResetAt)
        assertEquals(2, repeatedSnapshot.grantsAvailable)
        assertFalse(repeatedSnapshot.state.extraGrant1UsedToday)
        assertFalse(repeatedSnapshot.state.extraGrant2UsedToday)

        startedId(repository.startRequest(appBlocker("com.example.post-zone-use", durationMinutes = 1)))
        clock.advanceBy(MINUTE_MS)
        val afterPostResetUse = repository.reconcileNow()
        assertEquals(44 * 60, afterPostResetUse.state.remainingSecondsToday)
        assertEquals(midnight, afterPostResetUse.state.lastResetAt)
    }

    @Test
    fun forwardWallClockJumpFollowedByRebootRollbackPastOldBoundaryDoesNotRefill() = runBlocking {
        val midnight = Instant.parse("2026-12-02T00:00:00Z").toEpochMilli()
        clock.set(
            AllowanceClockReading(
                wallTimeMs = Instant.parse("2026-12-01T23:58:00Z").toEpochMilli(),
                elapsedRealtimeMs = 8_000_000L,
                bootCount = 7,
                zoneId = ZoneId.of("UTC"),
            ),
        )
        preferencesRepository.setEmergencyAllowanceResetTime("00:00")

        val poolId = startedId(
            repository.startRequest(
                command(
                    sourceAction = PauseAllowanceRepository.SOURCE_REELS_SHORTS,
                    durationMinutes = 5,
                ),
            ),
        )
        val grant1Id = startedId(
            repository.startRequest(
                appBlocker(
                    "com.example.rollback-grant-1",
                    durationMinutes = 5,
                    fundingSource = AllowanceFundingSource.EXTRA_GRANT,
                ),
            ),
        )
        val grant2Id = startedId(
            repository.startRequest(
                focusProfile(
                    "rollback-grant-2",
                    durationMinutes = 5,
                    fundingSource = AllowanceFundingSource.EXTRA_GRANT,
                ),
            ),
        )
        clock.advanceBy(MINUTE_MS)
        val beforeJump = repository.reconcileNow()
        assertEquals(29 * 60, beforeJump.state.remainingSecondsToday)
        assertEquals(0, beforeJump.grantsAvailable)
        assertTrue(beforeJump.state.extraGrant1UsedToday)
        assertTrue(beforeJump.state.extraGrant2UsedToday)

        // Jump wall clock +5h past midnight without monotonic time reaching midnight, then
        // reboot and roll wall clock back -4h so wall time is < lastObservedWallTime yet still
        // past the old midnight boundary (with a setting edit also attempted on the new boot).
        clock.jumpWallBy(5 * 60 * MINUTE_MS)
        val afterJump = repository.reconcileNow()
        assertEquals(29 * 60, afterJump.state.remainingSecondsToday)
        assertEquals(0, afterJump.grantsAvailable)

        clock.reboot(downtimeMs = 1_000L)
        clock.jumpWallBy(-4 * 60 * MINUTE_MS)
        preferencesRepository.setEmergencyAllowanceResetTime("01:00")

        val afterRollback = repository.reconcileNow()
        val repeated = repository.reconcileNow()
        val logs = database.pauseLogDao().getAll().associateBy { it.id }

        assertEquals(29 * 60, afterRollback.state.remainingSecondsToday)
        assertEquals(0, afterRollback.grantsAvailable)
        assertTrue(afterRollback.state.extraGrant1UsedToday)
        assertTrue(afterRollback.state.extraGrant2UsedToday)
        assertTrue(afterRollback.activePauses.isEmpty())
        assertTrue(afterRollback.state.lastResetAt < midnight)
        assertEquals(60, logs.getValue(poolId).actualUsedSeconds)
        assertEquals(60, logs.getValue(grant1Id).actualUsedSeconds)
        assertEquals(60, logs.getValue(grant2Id).actualUsedSeconds)

        assertEquals(29 * 60, repeated.state.remainingSecondsToday)
        assertEquals(0, repeated.grantsAvailable)
        assertTrue(repeated.state.extraGrant1UsedToday)
        assertTrue(repeated.state.extraGrant2UsedToday)
    }

    @Test
    fun concurrentSharedPoolStartsAcrossRepositoryInstancesCannotOverbook() = runBlocking {
        preferencesRepository.setDailyPauseAllowanceMinutes(10)
        val firstRepository = repository
        val secondRepository = newRepository()
        val requests = listOf(
            appBlocker("com.example.concurrent-one", durationMinutes = 7),
            focusProfile("concurrent-profile", durationMinutes = 7),
        )

        val results = coroutineScope {
            listOf(
                async(Dispatchers.IO) { firstRepository.startRequest(requests[0]) },
                async(Dispatchers.IO) { secondRepository.startRequest(requests[1]) },
            ).awaitAll()
        }
        val snapshot = firstRepository.reconcileNow()

        assertEquals(1, results.count { it is AllowanceStartResult.Started })
        assertEquals(1, results.count { it == AllowanceStartResult.InsufficientAllowance })
        assertEquals(1, database.pauseLogDao().getActive().size)
        assertEquals(10 * 60, snapshot.state.remainingSecondsToday)
        assertEquals(7 * 60, snapshot.reservedSecondsToday)
        assertEquals(3 * 60, snapshot.availableSecondsToday)
    }

    @Test
    fun concurrentGrantStartsConsumeExactlyTwoGrantsWithoutTouchingPool() = runBlocking {
        val repositories = listOf(repository, newRepository(), newRepository())
        val requests = listOf(
            appBlocker(
                "com.example.grant-concurrent-one",
                durationMinutes = 10,
                fundingSource = AllowanceFundingSource.EXTRA_GRANT,
            ),
            focusProfile(
                "grant-concurrent-profile",
                durationMinutes = 10,
                fundingSource = AllowanceFundingSource.EXTRA_GRANT,
            ),
            command(
                sourceAction = PauseAllowanceRepository.SOURCE_REELS_SHORTS,
                durationMinutes = 10,
                fundingSource = AllowanceFundingSource.EXTRA_GRANT,
            ),
        )

        val results = coroutineScope {
            repositories.zip(requests).map { (repo, request) ->
                async(Dispatchers.IO) { repo.startRequest(request) }
            }.awaitAll()
        }
        val snapshot = repository.reconcileNow()

        assertEquals(2, results.count { it is AllowanceStartResult.Started })
        assertEquals(1, results.count { it == AllowanceStartResult.NoGrantAvailable })
        assertEquals(30 * 60, snapshot.state.remainingSecondsToday)
        assertEquals(0, snapshot.grantsAvailable)
        assertEquals(2, database.pauseLogDao().getActive().size)
        assertEquals(
            setOf(
                PauseAllowanceRepository.DRAWN_FROM_EXTRA_GRANT_1,
                PauseAllowanceRepository.DRAWN_FROM_EXTRA_GRANT_2,
            ),
            snapshot.activePauses.map { it.drawnFrom }.toSet(),
        )
    }

    private fun newRepository(): PauseAllowanceRepository =
        PauseAllowanceRepository(database, preferencesRepository, clock)

    private fun appBlocker(
        packageName: String,
        durationMinutes: Int,
        fundingSource: AllowanceFundingSource = AllowanceFundingSource.SHARED_POOL,
    ): AllowanceStartCommand = command(
        sourceAction = PauseAllowanceRepository.SOURCE_APP_BLOCKER,
        durationMinutes = durationMinutes,
        fundingSource = fundingSource,
        scopeDescription = packageName,
        targetPackageName = packageName,
    )

    private fun focusProfile(
        profileId: String,
        durationMinutes: Int,
        fundingSource: AllowanceFundingSource = AllowanceFundingSource.SHARED_POOL,
    ): AllowanceStartCommand = command(
        sourceAction = PauseAllowanceRepository.SOURCE_FOCUS_PROFILE,
        durationMinutes = durationMinutes,
        fundingSource = fundingSource,
        scopeDescription = profileId,
        targetId = profileId,
    )

    private fun command(
        sourceAction: String,
        durationMinutes: Int,
        fundingSource: AllowanceFundingSource = AllowanceFundingSource.SHARED_POOL,
        scopeDescription: String = "Test allowance action",
        targetPackageName: String? = null,
        targetId: String? = null,
    ): AllowanceStartCommand = AllowanceStartCommand(
        sourceAction = sourceAction,
        scopeDescription = scopeDescription,
        durationMinutes = durationMinutes,
        fundingSource = fundingSource,
        targetPackageName = targetPackageName,
        targetId = targetId,
    )

    private fun startedId(result: AllowanceStartResult): Long {
        assertTrue("Expected Started, got $result", result is AllowanceStartResult.Started)
        return (result as AllowanceStartResult.Started).logId
    }

    private class MutableAllowanceClock(
        private var current: AllowanceClockReading,
    ) : AllowanceClock {
        override fun read(): AllowanceClockReading = current

        fun set(reading: AllowanceClockReading) {
            current = reading
        }

        fun advanceBy(milliseconds: Long) {
            current = current.copy(
                wallTimeMs = current.wallTimeMs + milliseconds,
                elapsedRealtimeMs = current.elapsedRealtimeMs + milliseconds,
            )
        }

        fun jumpWallBy(milliseconds: Long) {
            current = current.copy(wallTimeMs = current.wallTimeMs + milliseconds)
        }

        fun changeZone(zoneId: ZoneId) {
            current = current.copy(zoneId = zoneId)
        }

        fun reboot(downtimeMs: Long) {
            current = current.copy(
                wallTimeMs = current.wallTimeMs + downtimeMs,
                elapsedRealtimeMs = 1_000L,
                bootCount = current.bootCount + 1,
            )
        }
    }

    private class NoOpStartupPreferencesStore : StartupPreferencesStore {
        override val startupPreferencesFlow = MutableStateFlow(StartupPreferences())

        override suspend fun syncFromEntity(entity: AppPreferencesEntity) = Unit
        override suspend fun setTheme(theme: String) = Unit
        override suspend fun setLanguage(language: String) = Unit
        override suspend fun setSplashAnimationEnabled(enabled: Boolean) = Unit
        override suspend fun markFirstBootDone() = Unit
    }

    private companion object {
        const val MINUTE_MS = 60_000L
    }
}
