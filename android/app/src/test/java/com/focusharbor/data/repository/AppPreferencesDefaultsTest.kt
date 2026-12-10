package com.focusharbor.data.repository

import com.focusharbor.data.datastore.StartupPreferences
import com.focusharbor.data.datastore.StartupPreferencesStore
import com.focusharbor.data.db.dao.AppPreferencesDao
import com.focusharbor.data.db.dao.ScheduleDao
import com.focusharbor.data.db.dao.SoundAssetDao
import com.focusharbor.data.db.entity.AppPreferencesEntity
import com.focusharbor.data.db.entity.ScheduleEntity
import com.focusharbor.data.db.entity.SoundAssetEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppPreferencesDefaultsTest {

    @Test
    fun prototypeDefaultsFactoryProducesCanonicalJsonAndScalars() {
        val entity = PrototypeDefaults.defaultAppPreferencesEntity()

        assertEquals(1, entity.id)
        assertEquals("light", entity.theme)
        assertEquals("en", entity.language)
        assertTrue(entity.splashAnimationEnabled)
        assertFalse(entity.firstBootDone)
        assertEquals(1, entity.setupStep)
        assertFalse(entity.setupCompleted)
        assertFalse(entity.protectionEnabled)
        assertNull(entity.dnsTamperFlag)
        assertNull(entity.pinHash)
        assertTrue(entity.fingerprintUnlockEnabled)
        assertEquals("pin", entity.pinUnlockFirstMethod)
        assertEquals(0, entity.pinRetryCount)
        assertNull(entity.pinLockoutUntil)
        assertFalse(entity.uninstallProtectionEnabled)
        assertFalse(entity.commitmentModeEnabled)
        assertFalse(entity.lowRamModeEnabled)
        assertFalse(entity.strictFocusDefault)
        assertEquals("[]", entity.keepMeOutJson)

        val safety = PrototypeDefaults.json.decodeFromString<SafetyModeState>(entity.safetyModeJson)
        assertFalse(safety.on)
        assertNull(safety.until)
        assertEquals(
            listOf("instagram", "facebook", "fblite", "youtube", "tiktok", "x", "reddit", "linkedin", "snapchat"),
            safety.apps,
        )

        val honesty = PrototypeDefaults.json.decodeFromString<HonestyReminderState>(entity.honestyReminderJson)
        assertFalse(honesty.on)
        assertEquals("always", honesty.frequency)
        assertEquals(5, honesty.seconds)
        assertEquals("question", honesty.after)
        assertEquals("", honesty.text)
        assertEquals(listOf("instagram", "facebook", "youtube", "tiktok", "x", "reddit"), honesty.apps)

        val panic = PrototypeDefaults.json.decodeFromString<PanicModeState>(entity.panicModeJson)
        assertEquals(60, panic.calmSeconds)
        assertEquals(10, panic.blockMinutes)
        assertNull(panic.lastAt)

        val lockPhone = PrototypeDefaults.json.decodeFromString<LockPhoneState>(requireNotNull(entity.lockphoneJson))
        assertFalse(lockPhone.on)
        assertNull(lockPhone.until)
        assertTrue(lockPhone.apps.isEmpty())
        assertNull(lockPhone.startedAt)
        assertNull(entity.hubJson)

        val reels = PrototypeDefaults.json.parseToJsonElement(entity.reelsShortsToggles).jsonObject
        assertTrue(reels["ig_reels"]!!.jsonPrimitive.boolean)
        assertTrue(reels["yt_shorts"]!!.jsonPrimitive.boolean)
        assertTrue(reels["fb_short"]!!.jsonPrimitive.boolean)
        assertFalse(reels["fb_full"]!!.jsonPrimitive.boolean)
        assertTrue(reels["fbl_short"]!!.jsonPrimitive.boolean)
        assertFalse(reels["fbl_full"]!!.jsonPrimitive.boolean)
        assertTrue(reels["tiktok_full"]!!.jsonPrimitive.boolean)
        assertFalse(reels["ig_stories"]!!.jsonPrimitive.boolean)
        assertFalse(reels["fb_stories"]!!.jsonPrimitive.boolean)
        assertFalse(reels["yt_comments"]!!.jsonPrimitive.boolean)

        val clock = PrototypeDefaults.json.decodeFromString<ClockStyleState>(entity.clockStyleJson)
        assertEquals("digital", clock.clock)
        assertEquals("ring", clock.timer)
        assertEquals("digital", clock.stopwatch)

        val greeting = PrototypeDefaults.json.decodeFromString<DashboardGreetingState>(entity.dashboardGreetingJson)
        assertEquals("", greeting.line)
        assertEquals("", greeting.name)

        assertEquals(30, entity.dailyPauseAllowanceMinutes)
        assertEquals("00:00", entity.emergencyAllowanceResetTime)
        assertEquals("schedule,reels,clock,appblocker,calm,tutorial", entity.dashboardCardOrder)
        assertEquals("hero", entity.dashboardTopCard)
        assertEquals(25, entity.pomodoroFocusMinutes)
        assertEquals(5, entity.pomodoroShortBreakMinutes)
        assertEquals(15, entity.pomodoroLongBreakMinutes)
        assertEquals(4, entity.pomodoroLongBreakEvery)
        assertEquals(80, entity.waveMasterVolume)
        assertEquals("[]", entity.waveLovedJson)
        assertFalse(entity.waveShuffle)
        assertTrue(entity.waveCrossfade)
        assertEquals(80, entity.myAudioVolume)
        assertEquals("alafasy", entity.quranReciter)
        assertEquals("stream", entity.quranSource)
        assertTrue(entity.calmSpaceThoughtLabelingEnabled)
        assertTrue(entity.calmSpaceWorryTimeEnabled)
        assertEquals("18:00", entity.worryTime)
        assertEquals(15, entity.worryDurationMinutes)
        assertTrue(entity.worryReminderEnabled)
    }

    @Test
    fun ensureDefaultRowIsIdempotentAndPreservesPinLockoutAcrossAppRestart() = runTest {
        val dao = FakeAppPreferencesDao()
        val store = FakeStartupPreferencesStore()
        val repo = AppPreferencesRepository(dao, store)

        val seeded = repo.ensureDefaultRow()
        assertEquals(PrototypeDefaults.defaultAppPreferencesEntity(), seeded)
        assertEquals("light", store.startupPreferencesFlow.value.theme)

        // Simulate 4 failed PIN attempts with an active 15s lockout and a user theme change
        repo.setTheme("dark")
        repo.updatePinLockoutState(retryCount = 4, lockoutUntil = 99_999L)

        // App restart runs ensureDefaultRow() again: MUST NOT reset PIN retry/lockout or theme
        val afterAppRestart = repo.ensureDefaultRow()
        assertEquals("dark", afterAppRestart.theme)
        assertEquals(4, afterAppRestart.pinRetryCount)
        assertEquals(99_999L, afterAppRestart.pinLockoutUntil)
        assertEquals("dark", store.startupPreferencesFlow.value.theme)

        // Phone restart runs BootCompletedReceiver -> resetPinLockoutOnDeviceBoot()
        repo.resetPinLockoutOnDeviceBoot()
        val afterDeviceReboot = repo.getSnapshot()
        assertEquals(0, afterDeviceReboot.pinRetryCount)
        assertNull(afterDeviceReboot.pinLockoutUntil)

        // First unlock method defaults to 'pin' and normalises invalid values safely
        assertEquals("pin", afterDeviceReboot.pinUnlockFirstMethod)
        repo.setPinUnlockFirstMethod("biometric")
        assertEquals("biometric", repo.getSnapshot().pinUnlockFirstMethod)
        repo.setPinUnlockFirstMethod("face_only_invalid")
        assertEquals("pin", repo.getSnapshot().pinUnlockFirstMethod)
    }

    @Test
    fun lockedWaveContractConstantsMatchSpec() {
        assertEquals(
            listOf("brown-noise" to 55, "binaural-alpha" to 30),
            PrototypeDefaults.DEEP_FOCUS_PRESET_LAYERS,
        )
        assertEquals(
            mapOf(
                "brown-noise" to "deep and warm",
                "pink-noise" to "soft, like rainfall",
                "white-noise" to "bright, blocks voices",
                "binaural-alpha" to "10 Hz, calm. headphones",
                "binaural-beta" to "15 Hz, alert. headphones",
                "binaural-gamma" to "40 Hz, sharp. headphones",
            ),
            PrototypeDefaults.NOISE_BRIEFS,
        )
    }

    @Test
    fun normaliseHubAndDashboardKeepPresetCompleteness() {
        val normalisedDashboard = AppPreferencesRepository.normaliseDashboardOrder(
            listOf("calm", "unknown", "calm", "clock"),
        )
        assertEquals(listOf("calm", "clock", "schedule", "reels", "appblocker", "tutorial"), normalisedDashboard)

        val normalisedHub = AppPreferencesRepository.normaliseHubLayout(
            HubLayoutState(order = listOf("clock", "bogus"), main = listOf("clock")),
        )
        assertEquals(12, normalisedHub.order.size)
        assertEquals("clock", normalisedHub.order.first())
        assertEquals(listOf("clock"), normalisedHub.main)
    }

    @Test
    fun ensureFixedProfilesAndWaveSoundAssetsSeedCorrectly() = runTest {
        val dao = FakeAppPreferencesDao()
        val store = FakeStartupPreferencesStore()
        val scheduleDao = FakeScheduleDao()
        val soundAssetDao = FakeSoundAssetDao()
        val repo = AppPreferencesRepository(dao, store, scheduleDao, soundAssetDao)

        repo.ensureDefaultRow(todayDateKey = "2026-12-06")

        // Fixed profiles: 3 built-ins seeded with enabled/isActive = false, fixed = true, name unchanged, date = today
        val profiles = scheduleDao.snapshot()
        assertEquals(3, profiles.size)
        assertEquals(listOf("pf-student", "pf-productivity", "pf-night"), profiles.map { it.id })
        assertEquals(listOf("Student Focus", "Productivity", "Night Detox"), profiles.map { it.name })
        profiles.forEach { profile ->
            assertTrue(profile.fixed)
            assertFalse(profile.isActive)
            assertEquals("regular", profile.type)
            assertEquals("2026-12-06", profile.date)
            val expectedApps = PrototypeDefaults.json.encodeToString(
                kotlinx.serialization.builtins.ListSerializer(kotlinx.serialization.serializer<String>()),
                PrototypeDefaults.PROFILE_APPS.getValue(profile.template),
            )
            assertEquals(expectedApps, profile.apps)
        }

        // Simulate renamed/unfixed tamper + user turning Student Focus on -> ensureDefaultRow restores metadata while preserving isActive
        scheduleDao.tamperForTest("pf-student", name = "Custom", fixed = false, isActive = true)
        repo.ensureDefaultRow(todayDateKey = "2026-12-07")
        val repaired = scheduleDao.getById("pf-student")!!
        assertEquals("Student Focus", repaired.name)
        assertTrue(repaired.fixed)
        assertTrue(repaired.isActive)

        // Wave sound assets: all 60 pre-filled with originalSource = Moodist, licenseName = "", verificationStatus = pending_verification
        val sounds = soundAssetDao.snapshot()
        assertEquals(60, sounds.size)
        sounds.forEach { asset ->
            assertEquals("Moodist", asset.originalSource)
            assertEquals("", asset.licenseName)
            assertEquals("pending_verification", asset.verificationStatus)
        }
        assertEquals(
            mapOf("rain" to 8, "nature" to 10, "animals" to 9, "places" to 9, "transport" to 6, "things" to 7, "urban" to 5, "noise" to 6),
            sounds.groupingBy { it.category }.eachCount(),
        )
        assertEquals(
            setOf("rain-on-a-window", "frogs", "village-at-night", "vinyl-crackle"),
            sounds.filter { it.isNearMatch }.map { it.id }.toSet(),
        )
    }

    private class FakeAppPreferencesDao : AppPreferencesDao {
        private val state = MutableStateFlow<AppPreferencesEntity?>(null)

        override fun observe(): Flow<AppPreferencesEntity?> = state
        override suspend fun getOnce(): AppPreferencesEntity? = state.value
        override suspend fun insertIfAbsent(entity: AppPreferencesEntity): Long {
            if (state.value != null) return -1L
            state.value = entity
            return 1L
        }

        override suspend fun update(entity: AppPreferencesEntity) {
            state.value = entity
        }

        override suspend fun updateTheme(theme: String) {
            state.value = state.value?.copy(theme = theme)
        }

        override suspend fun updateLanguage(language: String) {
            state.value = state.value?.copy(language = language)
        }

        override suspend fun updateSplashAnimationEnabled(enabled: Boolean) {
            state.value = state.value?.copy(splashAnimationEnabled = enabled)
        }

        override suspend fun markFirstBootDone() {
            state.value = state.value?.copy(firstBootDone = true)
        }

        override suspend fun updateSetupState(step: Int, completed: Boolean) {
            state.value = state.value?.copy(
                setupStep = step,
                setupCompleted = completed,
            )
        }

        override suspend fun updateProtectionState(enabled: Boolean, tamperFlag: String?) {
            state.value = state.value?.copy(protectionEnabled = enabled, dnsTamperFlag = tamperFlag)
        }

        override suspend fun saveNewPinAndResetLockout(pinHash: String, fingerprintEnabled: Boolean) {
            state.value = state.value?.copy(
                pinHash = pinHash,
                fingerprintUnlockEnabled = fingerprintEnabled,
                pinRetryCount = 0,
                pinLockoutUntil = null,
            )
        }

        override suspend fun clearPinHash() {
            state.value = state.value?.copy(
                pinHash = null,
                pinRetryCount = 0,
                pinLockoutUntil = null,
            )
        }

        override suspend fun updateFingerprintUnlockEnabled(enabled: Boolean) {
            state.value = state.value?.copy(fingerprintUnlockEnabled = enabled)
        }

        override suspend fun updatePinUnlockFirstMethod(method: String) {
            state.value = state.value?.copy(pinUnlockFirstMethod = method)
        }

        override suspend fun updatePinLockoutState(retryCount: Int, lockoutUntil: Long?) {
            state.value = state.value?.copy(pinRetryCount = retryCount, pinLockoutUntil = lockoutUntil)
        }

        override suspend fun resetPinLockoutOnBoot() {
            state.value = state.value?.copy(pinRetryCount = 0, pinLockoutUntil = null)
        }

        override suspend fun updateDashboardCardOrder(order: String) {
            state.value = state.value?.copy(dashboardCardOrder = order)
        }

        override suspend fun updateDashboardHeader(topCard: String, greetingJson: String) {
            state.value = state.value?.copy(dashboardTopCard = topCard, dashboardGreetingJson = greetingJson)
        }

        override suspend fun updateHubJson(hubJson: String?) {
            state.value = state.value?.copy(hubJson = hubJson)
        }

        override suspend fun updateClockStyleJson(clockStyleJson: String) {
            state.value = state.value?.copy(clockStyleJson = clockStyleJson)
        }

        override suspend fun updateReelsShortsToggles(togglesJson: String) {
            state.value = state.value?.copy(reelsShortsToggles = togglesJson)
        }

        override suspend fun updateWebsiteBlockerRedirectUrl(url: String) {
            state.value = state.value?.copy(websiteBlockerRedirectUrl = url)
        }

        override suspend fun updateDailyPauseAllowanceMinutes(minutes: Int) {
            state.value = state.value?.copy(dailyPauseAllowanceMinutes = minutes)
        }

        override suspend fun updateEmergencyAllowanceResetTime(time: String) {
            state.value = state.value?.copy(emergencyAllowanceResetTime = time)
        }

        override suspend fun updateStrictFocusDefault(enabled: Boolean) {
            state.value = state.value?.copy(strictFocusDefault = enabled)
        }

        override suspend fun updateStrictBypassDay(day: String?) {
            state.value = state.value?.copy(strictBypassDay = day)
        }
    }

    private class FakeStartupPreferencesStore : StartupPreferencesStore {
        override val startupPreferencesFlow = MutableStateFlow(StartupPreferences())

        override suspend fun syncFromEntity(entity: AppPreferencesEntity) {
            startupPreferencesFlow.value = startupPreferencesFlow.value.copy(
                theme = entity.theme,
                language = entity.language,
                splashAnimationEnabled = entity.splashAnimationEnabled,
                firstBootDone = entity.firstBootDone,
            )
        }

        override suspend fun setTheme(theme: String) {
            startupPreferencesFlow.value = startupPreferencesFlow.value.copy(theme = theme)
        }

        override suspend fun setLanguage(language: String) {
            startupPreferencesFlow.value = startupPreferencesFlow.value.copy(language = language)
        }

        override suspend fun setSplashAnimationEnabled(enabled: Boolean) {
            startupPreferencesFlow.value = startupPreferencesFlow.value.copy(splashAnimationEnabled = enabled)
        }

        override suspend fun markFirstBootDone() {
            startupPreferencesFlow.value = startupPreferencesFlow.value.copy(firstBootDone = true)
        }
    }

    private class FakeScheduleDao : ScheduleDao {
        private val items = linkedMapOf<String, ScheduleEntity>()
        private val flow = MutableStateFlow<List<ScheduleEntity>>(emptyList())

        override fun observeAll(): Flow<List<ScheduleEntity>> = flow
        override suspend fun getAll(): List<ScheduleEntity> = items.values.toList()
        override suspend fun getById(id: String): ScheduleEntity? = items[id]
        override suspend fun upsert(entity: ScheduleEntity) {
            items[entity.id] = entity
            flow.value = items.values.toList()
        }

        override suspend fun insertIfAbsent(entity: ScheduleEntity): Long {
            if (items.containsKey(entity.id)) return -1L
            items[entity.id] = entity
            flow.value = items.values.toList()
            return 1L
        }

        override suspend fun updateEnabled(id: String, enabled: Boolean) {
            val cur = items[id] ?: return
            items[id] = cur.copy(isActive = enabled)
            flow.value = items.values.toList()
        }

        override suspend fun deleteById(id: String) {
            if (items.remove(id) != null) {
                flow.value = items.values.toList()
            }
        }

        override suspend fun enforceFixedMetadata(id: String, name: String) {
            val cur = items[id] ?: return
            items[id] = cur.copy(fixed = true, name = name)
            flow.value = items.values.toList()
        }

        fun tamperForTest(id: String, name: String, fixed: Boolean, isActive: Boolean) {
            val cur = items[id] ?: return
            items[id] = cur.copy(name = name, fixed = fixed, isActive = isActive)
            flow.value = items.values.toList()
        }

        fun snapshot(): List<ScheduleEntity> = items.values.toList()
    }

    private class FakeSoundAssetDao : SoundAssetDao {
        private val items = linkedMapOf<String, SoundAssetEntity>()
        private val flow = MutableStateFlow<List<SoundAssetEntity>>(emptyList())

        override fun observeAll(): Flow<List<SoundAssetEntity>> = flow
        override suspend fun count(): Int = items.size
        override suspend fun insertAllIfAbsent(assets: List<SoundAssetEntity>) {
            for (asset in assets) {
                items.putIfAbsent(asset.id, asset)
            }
            flow.value = items.values.toList()
        }

        fun snapshot(): List<SoundAssetEntity> = items.values.toList()
    }
}
