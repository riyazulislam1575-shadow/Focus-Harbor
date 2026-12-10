package com.focusharbor.platform

import com.focusharbor.data.datastore.StartupPreferences
import com.focusharbor.data.datastore.StartupPreferencesStore
import com.focusharbor.data.db.dao.AppPreferencesDao
import com.focusharbor.data.db.entity.AppPreferencesEntity
import com.focusharbor.data.repository.AppPreferencesRepository
import com.focusharbor.service.accessibility.FocusAccessibilityService
import com.focusharbor.ui.setup.SetupFlowRules
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TamperDetectionTest {

    @Test
    fun detectTamperCausePrioritizesDnsThenAccessibilityThenDisplay() {
        val allBad = ProtectionEnvironmentStatus(
            privateDnsActive = false,
            privateDnsHostname = null,
            hasActiveNetwork = true,
            displayOverOtherAppsGranted = false,
            accessibilityGranted = false,
            accessibilityRunning = false,
            ignoringBatteryOptimizations = false,
        )
        assertEquals(TamperCause.DNS, ProtectionMonitor.detectTamperCause(allBad))

        val accAndDisplayBad = allBad.copy(
            privateDnsActive = true,
            privateDnsHostname = "family.adguard-dns.com",
            dnsSettingIntact = true,
        )
        assertEquals(TamperCause.ACCESSIBILITY, ProtectionMonitor.detectTamperCause(accAndDisplayBad))

        val displayBadOnly = accAndDisplayBad.copy(
            accessibilityGranted = true,
            accessibilityRunning = true,
        )
        assertEquals(TamperCause.DISPLAY, ProtectionMonitor.detectTamperCause(displayBadOnly))

        val allHealthy = displayBadOnly.copy(displayOverOtherAppsGranted = true)
        assertNull(ProtectionMonitor.detectTamperCause(allHealthy))
    }

    @Test
    fun resolveToggleActionPreservesHomeFirstAndSetupRecoveryRules() {
        val healthy = ProtectionEnvironmentStatus(
            privateDnsActive = true,
            privateDnsHostname = "family.adguard-dns.com",
            hasActiveNetwork = true,
            displayOverOtherAppsGranted = true,
            accessibilityGranted = true,
            accessibilityRunning = true,
            ignoringBatteryOptimizations = true,
        )

        // Fresh install: tapping Protection OFF card opens setup at stored step without skipping
        val freshAction = ProtectionMonitor.resolveToggleAction(
            protectionEnabled = false,
            setupCompleted = false,
            setupStep = 3,
            env = healthy,
        )
        assertEquals(ProtectionToggleAction.OpenSetupAtStep(step = 3, recordedTamper = null), freshAction)

        // Setup completed earlier, but Private DNS changed -> records dns tamper & opens step 2
        val dnsTamperAction = ProtectionMonitor.resolveToggleAction(
            protectionEnabled = false,
            setupCompleted = true,
            setupStep = 7,
            env = healthy.copy(
                privateDnsHostname = "dns.google",
                dnsSettingIntact = false,
            ),
        )
        assertEquals(
            ProtectionToggleAction.OpenSetupAtStep(
                step = SetupFlowRules.STEP_PRIVATE_DNS,
                recordedTamper = TamperCause.DNS,
            ),
            dnsTamperAction,
        )

        // Setup completed earlier, Display-over revoked -> records display tamper & opens step 3
        val displayTamperAction = ProtectionMonitor.resolveToggleAction(
            protectionEnabled = false,
            setupCompleted = true,
            setupStep = 7,
            env = healthy.copy(displayOverOtherAppsGranted = false),
        )
        assertEquals(
            ProtectionToggleAction.OpenSetupAtStep(
                step = SetupFlowRules.STEP_OVERLAY,
                recordedTamper = TamperCause.DISPLAY,
            ),
            displayTamperAction,
        )

        // All checks passing while OFF & setupCompleted -> turns ON directly
        assertEquals(
            ProtectionToggleAction.TurnProtectionOn,
            ProtectionMonitor.resolveToggleAction(
                protectionEnabled = false,
                setupCompleted = true,
                setupStep = 7,
                env = healthy,
            ),
        )

        // Currently ON -> pause flow
        assertEquals(
            ProtectionToggleAction.RouteToPauseFlow,
            ProtectionMonitor.resolveToggleAction(
                protectionEnabled = true,
                setupCompleted = true,
                setupStep = 7,
                env = healthy,
            ),
        )
    }

    @Test
    fun tappingProtectionToggleDuringAllProtectionPauseResumesInsteadOfOpeningAllowanceFlow() {
        val healthy = ProtectionEnvironmentStatus(
            privateDnsActive = true,
            privateDnsHostname = "family.adguard-dns.com",
            hasActiveNetwork = true,
            displayOverOtherAppsGranted = true,
            accessibilityGranted = true,
            accessibilityRunning = true,
            ignoringBatteryOptimizations = true,
        )

        val action = ProtectionMonitor.resolveToggleAction(
            protectionEnabled = true,
            setupCompleted = true,
            setupStep = 7,
            env = healthy,
            protectionPauseActive = true,
        )

        assertEquals(ProtectionToggleAction.ResumeProtection, action)
    }

    @Test
    fun monitorFlipsProtectionOffOnTamperAndNeverAutoResumesAfterOsRestoration() = runTest {
        val dao = InMemoryAppPreferencesDao()
        val store = InMemoryStartupPreferencesStore()
        val repo = AppPreferencesRepository(dao, store)
        repo.ensureDefaultRow()
        repo.updateSetupState(step = 7, completed = true)
        repo.updateProtectionState(enabled = true, tamperFlag = null)

        var currentEnv = ProtectionEnvironmentStatus(
            privateDnsActive = true,
            privateDnsHostname = "family.adguard-dns.com",
            hasActiveNetwork = true,
            displayOverOtherAppsGranted = true,
            accessibilityGranted = true,
            accessibilityRunning = true,
            ignoringBatteryOptimizations = true,
        )

        val monitor = ProtectionMonitor(
            context = null,
            preferencesRepository = repo,
            scope = backgroundScope,
            elapsedRealtime = { 10_000L },
            statusInspector = { currentEnv },
        )

        // Healthy initially
        monitor.checkNow()
        assertTrue(repo.getSnapshot().protectionEnabled)
        assertNull(repo.getSnapshot().dnsTamperFlag)

        // User changes Private DNS -> immediately flips Protection OFF and persists tamper = "dns"
        currentEnv = currentEnv.copy(
            privateDnsHostname = "one.one.one.one",
            dnsSettingIntact = false,
        )
        val firstTamperEvent = backgroundScope.async(start = CoroutineStart.UNDISPATCHED) {
            monitor.tamperEvents.first()
        }
        monitor.checkNow()
        val tampered = repo.getSnapshot()
        assertFalse(tampered.protectionEnabled)
        assertEquals("dns", tampered.dnsTamperFlag)
        assertEquals(TamperCause.DNS, firstTamperEvent.await())

        // User restores Private DNS outside the app / across restart -> MUST NOT silently resume!
        currentEnv = currentEnv.copy(
            privateDnsHostname = "family.adguard-dns.com",
            dnsSettingIntact = true,
        )
        monitor.checkNow()
        val afterRestore = repo.getSnapshot()
        assertFalse(afterRestore.protectionEnabled)
        assertEquals("dns", afterRestore.dnsTamperFlag)
    }

    @Test
    fun protectionMonitorBootGraceHoldsThenFlipsWhenGraceElapses() = runTest {
        val dao = InMemoryAppPreferencesDao()
        val store = InMemoryStartupPreferencesStore()
        val repo = AppPreferencesRepository(dao, store)
        repo.ensureDefaultRow()
        repo.updateSetupState(step = 7, completed = true)
        repo.updateProtectionState(enabled = true, tamperFlag = null)

        var currentTime = 1000L
        val healthyEnv = ProtectionEnvironmentStatus(
            privateDnsActive = true,
            privateDnsHostname = "family.adguard-dns.com",
            hasActiveNetwork = true,
            displayOverOtherAppsGranted = true,
            accessibilityGranted = true,
            accessibilityRunning = false,
            ignoringBatteryOptimizations = true,
        )

        val monitor = ProtectionMonitor(
            context = null,
            preferencesRepository = repo,
            scope = backgroundScope,
            accessibilityGraceMs = 5_000L,
            elapsedRealtime = { currentTime },
            statusInspector = { healthyEnv },
        )
        monitor.start()

        // Within the grace period -> stays enabled, no flip
        monitor.checkNow()
        assertTrue(repo.getSnapshot().protectionEnabled)

        // When the grace period elapses -> flips to false with "accessibility"
        currentTime = 7_000L
        monitor.checkNow()
        assertFalse(repo.getSnapshot().protectionEnabled)
        assertEquals("accessibility", repo.getSnapshot().dnsTamperFlag)
    }

    @Test
    fun accessibilityPermissionRevokedFlipsImmediatelyInsideGrace() = runTest {
        val dao = InMemoryAppPreferencesDao()
        val store = InMemoryStartupPreferencesStore()
        val repo = AppPreferencesRepository(dao, store)
        repo.ensureDefaultRow()
        repo.updateSetupState(step = 7, completed = true)
        repo.updateProtectionState(enabled = true, tamperFlag = null)

        val noPermEnv = ProtectionEnvironmentStatus(
            privateDnsActive = true,
            privateDnsHostname = "family.adguard-dns.com",
            hasActiveNetwork = true,
            displayOverOtherAppsGranted = true,
            accessibilityGranted = false,
            accessibilityRunning = false,
            ignoringBatteryOptimizations = true,
        )

        val monitor = ProtectionMonitor(
            context = null,
            preferencesRepository = repo,
            scope = backgroundScope,
            accessibilityGraceMs = 5_000L,
            elapsedRealtime = { 8_000L },
            statusInspector = { noPermEnv },
        )
        monitor.start()

        // accessibilityGranted = false -> flips immediately even inside the grace period
        monitor.checkNow()
        assertFalse(repo.getSnapshot().protectionEnabled)
        assertEquals("accessibility", repo.getSnapshot().dnsTamperFlag)
    }

    @Test
    fun offlineNetworkIgnoresDnsTamperWhileOnlineNetworkFlipsImmediately() = runTest {
        val dao = InMemoryAppPreferencesDao()
        val store = InMemoryStartupPreferencesStore()
        val repo = AppPreferencesRepository(dao, store)
        repo.ensureDefaultRow()
        repo.updateSetupState(step = 7, completed = true)
        repo.updateProtectionState(enabled = true, tamperFlag = null)

        val offlineBadDns = ProtectionEnvironmentStatus(
            privateDnsActive = false,
            privateDnsHostname = "dns.google",
            hasActiveNetwork = false,
            displayOverOtherAppsGranted = true,
            accessibilityGranted = true,
            accessibilityRunning = false,
            ignoringBatteryOptimizations = true,
            dnsSettingIntact = false,
        )

        // DNS wrong with hasActiveNetwork = false -> no flip
        val offlineMonitor = ProtectionMonitor(
            context = null,
            preferencesRepository = repo,
            scope = backgroundScope,
            elapsedRealtime = { 9_000L },
            statusInspector = { offlineBadDns },
        )
        offlineMonitor.start()
        offlineMonitor.checkNow()
        assertTrue(repo.getSnapshot().protectionEnabled)

        // DNS wrong with hasActiveNetwork = true -> flips immediately with "dns"
        val onlineBadDns = offlineBadDns.copy(hasActiveNetwork = true)
        val onlineMonitor = ProtectionMonitor(
            context = null,
            preferencesRepository = repo,
            scope = backgroundScope,
            elapsedRealtime = { 9_000L },
            statusInspector = { onlineBadDns },
        )
        onlineMonitor.start()
        onlineMonitor.checkNow()
        assertFalse(repo.getSnapshot().protectionEnabled)
        assertEquals("dns", repo.getSnapshot().dnsTamperFlag)
    }

    @Test
    fun serviceConnectedOnceThenStoppedFlipsImmediatelyInsideGrace() = runTest {
        FocusAccessibilityService.setConnectedForTest(false)
        try {
            val dao = InMemoryAppPreferencesDao()
            val store = InMemoryStartupPreferencesStore()
            val repo = AppPreferencesRepository(dao, store)
            repo.ensureDefaultRow()
            repo.updateSetupState(step = 7, completed = true)
            repo.updateProtectionState(enabled = true, tamperFlag = null)

            val currentTime = 10_000L
            val env = ProtectionEnvironmentStatus(
                privateDnsActive = true,
                privateDnsHostname = "family.adguard-dns.com",
                hasActiveNetwork = true,
                displayOverOtherAppsGranted = true,
                accessibilityGranted = true,
                accessibilityRunning = false,
                ignoringBatteryOptimizations = true,
            )

            val monitor = ProtectionMonitor(
                context = null,
                preferencesRepository = repo,
                scope = backgroundScope,
                accessibilityGraceMs = 5_000L,
                elapsedRealtime = { currentTime },
                statusInspector = { env },
            )
            monitor.start()
            testScheduler.runCurrent()
            FocusAccessibilityService.setConnectedForTest(true)
            testScheduler.runCurrent()
            FocusAccessibilityService.setConnectedForTest(false)
            testScheduler.runCurrent()
            monitor.checkNow()
            assertFalse(repo.getSnapshot().protectionEnabled)
            assertEquals("accessibility", repo.getSnapshot().dnsTamperFlag)
        } finally {
            FocusAccessibilityService.setConnectedForTest(false)
        }
    }

    @Test
    fun isUsableNetworkValidationAndNetworkSettling() {
        assertTrue(ProtectionStatusChecker.isUsableNetwork(present = true, validated = true))
        assertFalse(ProtectionStatusChecker.isUsableNetwork(present = true, validated = false))
        assertFalse(ProtectionStatusChecker.isUsableNetwork(present = false, validated = true))
        assertFalse(ProtectionStatusChecker.isUsableNetwork(present = false, validated = false))
    }

    @Test
    fun checkNowEvaluatesDnsBeforeAnyNetworkChangeEvenAtLowUptime() = runTest {
        val dao = InMemoryAppPreferencesDao()
        val store = InMemoryStartupPreferencesStore()
        val repo = AppPreferencesRepository(dao, store)
        repo.ensureDefaultRow()
        repo.updateSetupState(step = 7, completed = true)
        repo.updateProtectionState(enabled = true, tamperFlag = null)

        val badDnsUsableNetwork = ProtectionEnvironmentStatus(
            privateDnsActive = false,
            privateDnsHostname = "dns.google",
            hasActiveNetwork = true,
            displayOverOtherAppsGranted = true,
            accessibilityGranted = true,
            accessibilityRunning = true,
            ignoringBatteryOptimizations = true,
        )
        val monitor = ProtectionMonitor(
            context = null,
            preferencesRepository = repo,
            scope = backgroundScope,
            elapsedRealtime = { 1_000L },
            statusInspector = { badDnsUsableNetwork },
        )

        monitor.checkNow()
        val snapshot = repo.getSnapshot()
        assertFalse(snapshot.protectionEnabled)
        assertEquals("dns", snapshot.dnsTamperFlag)
    }

    @Test
    fun isDnsSettingIntactUsesPrivateDnsSettingAndFallback() {
        assertTrue(
            ProtectionStatusChecker.isDnsSettingIntact(
                mode = "hostname",
                specifier = "family.adguard-dns.com",
                validated = false,
            ),
        )
        assertFalse(
            ProtectionStatusChecker.isDnsSettingIntact(
                mode = "hostname",
                specifier = "dns.google",
                validated = true,
            ),
        )
        assertFalse(
            ProtectionStatusChecker.isDnsSettingIntact(
                mode = "off",
                specifier = null,
                validated = true,
            ),
        )
        assertTrue(
            ProtectionStatusChecker.isDnsSettingIntact(
                mode = null,
                specifier = null,
                validated = true,
            ),
        )
        assertFalse(
            ProtectionStatusChecker.isDnsSettingIntact(
                mode = null,
                specifier = null,
                validated = false,
            ),
        )

        val unvalidatedButIntact = ProtectionEnvironmentStatus(
            privateDnsActive = false,
            privateDnsHostname = null,
            hasActiveNetwork = true,
            displayOverOtherAppsGranted = true,
            accessibilityGranted = true,
            accessibilityRunning = true,
            ignoringBatteryOptimizations = true,
            dnsSettingIntact = true,
        )
        assertEquals(ProtectionEnvironmentStatus.DnsStatus.NOT_CHECKED, unvalidatedButIntact.dnsStatus)
        assertNull(ProtectionMonitor.detectTamperCause(unvalidatedButIntact))

        val tamperedSetting = unvalidatedButIntact.copy(dnsSettingIntact = false)
        assertEquals(ProtectionEnvironmentStatus.DnsStatus.NOT_SET, tamperedSetting.dnsStatus)
        assertEquals(TamperCause.DNS, ProtectionMonitor.detectTamperCause(tamperedSetting))
    }

    private class InMemoryAppPreferencesDao : AppPreferencesDao {
        private val state = MutableStateFlow<AppPreferencesEntity?>(null)
        override fun observe(): Flow<AppPreferencesEntity?> = state
        override suspend fun getOnce(): AppPreferencesEntity? = state.value
        override suspend fun insertIfAbsent(entity: AppPreferencesEntity): Long {
            if (state.value != null) return -1L
            state.value = entity
            return 1L
        }
        override suspend fun update(entity: AppPreferencesEntity) { state.value = entity }
        override suspend fun updateTheme(theme: String) { state.value = state.value?.copy(theme = theme) }
        override suspend fun updateLanguage(language: String) { state.value = state.value?.copy(language = language) }
        override suspend fun updateSplashAnimationEnabled(enabled: Boolean) { state.value = state.value?.copy(splashAnimationEnabled = enabled) }
        override suspend fun markFirstBootDone() { state.value = state.value?.copy(firstBootDone = true) }
        override suspend fun updateSetupState(step: Int, completed: Boolean) {
            state.value = state.value?.copy(setupStep = step, setupCompleted = completed)
        }
        override suspend fun updateProtectionState(enabled: Boolean, tamperFlag: String?) {
            state.value = state.value?.copy(protectionEnabled = enabled, dnsTamperFlag = tamperFlag)
        }
        override suspend fun saveNewPinAndResetLockout(pinHash: String, fingerprintEnabled: Boolean) {}
        override suspend fun clearPinHash() {
            state.value = state.value?.copy(pinHash = null, pinRetryCount = 0, pinLockoutUntil = null)
        }
        override suspend fun updateFingerprintUnlockEnabled(enabled: Boolean) {}
        override suspend fun updatePinUnlockFirstMethod(method: String) {
            state.value = state.value?.copy(pinUnlockFirstMethod = method)
        }
        override suspend fun updatePinLockoutState(retryCount: Int, lockoutUntil: Long?) {}
        override suspend fun resetPinLockoutOnBoot() {}
        override suspend fun updateDashboardCardOrder(order: String) {}
        override suspend fun updateDashboardHeader(topCard: String, greetingJson: String) {}
        override suspend fun updateHubJson(hubJson: String?) {}
        override suspend fun updateClockStyleJson(clockStyleJson: String) {}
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

    private class InMemoryStartupPreferencesStore : StartupPreferencesStore {
        override val startupPreferencesFlow = MutableStateFlow(StartupPreferences())
        override suspend fun syncFromEntity(entity: AppPreferencesEntity) {}
        override suspend fun setTheme(theme: String) {}
        override suspend fun setLanguage(language: String) {}
        override suspend fun setSplashAnimationEnabled(enabled: Boolean) {}
        override suspend fun markFirstBootDone() {}
    }
}
