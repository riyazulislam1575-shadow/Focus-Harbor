package com.focusharbor.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.focusharbor.data.datastore.StartupPreferences
import com.focusharbor.data.datastore.StartupPreferencesStore
import com.focusharbor.data.db.dao.AppPreferencesDao
import com.focusharbor.data.db.entity.AppPreferencesEntity
import com.focusharbor.data.db.entity.ScheduleEntity
import com.focusharbor.data.repository.AppPreferencesRepository
import com.focusharbor.data.repository.PrototypeDefaults
import com.focusharbor.platform.ProtectionEnvironmentStatus
import com.focusharbor.platform.ProtectionMonitor
import com.focusharbor.ui.focusprofile.EditProfileBottomSheet
import com.focusharbor.ui.focusprofile.EditProfileDraft
import com.focusharbor.ui.focusprofile.FocusProfileRouteScreen
import com.focusharbor.ui.navigation.FocusHarborTab
import com.focusharbor.ui.security.PinModal
import com.focusharbor.ui.settings.CommitmentSecurityRouteScreen
import com.focusharbor.ui.theme.FocusHarborTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.compose.ui.test.onAllNodesWithText
@RunWith(AndroidJUnit4::class)
class PinAndProfileUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun fix1_bottomNavBarHidesDuringFirstTimeAndSettingsPinSetupStepsAndRestoresOnCancel() {
        val fakeDao = InMemoryAppPreferencesDao(
            PrototypeDefaults.defaultAppPreferencesEntity().copy(
                protectionEnabled = true,
                setupCompleted = true,
                setupStep = 4,
                pinHash = null,
            ),
        )
        val fakeStore = InMemoryStartupPreferencesStore()
        val repository = AppPreferencesRepository(dao = fakeDao, dataStore = fakeStore)

        composeRule.setContent {
            val prefs by repository.preferencesFlow.collectAsState(
                initial = PrototypeDefaults.defaultAppPreferencesEntity(),
            )
            val scope = rememberCoroutineScope()
            val monitor = ProtectionMonitor(
                preferencesRepository = repository,
                scope = scope,
                statusInspector = { healthyEnvironmentStatus() },
            )
            FocusHarborTheme {
                FocusHarborApp(
                    preferences = prefs,
                    preferencesRepository = repository,
                    protectionMonitor = monitor,
                    onSavePinOverride = { pin ->
                        fakeDao.saveNewPinAndResetLockout(pinHash = "hash-$pin", fingerprintEnabled = true)
                        Result.success(Unit)
                    },
                    onVerifyPinOverride = { true },
                )
            }
        }

        // Bottom bar visible on Home before opening Set New PIN
        composeRule.onNodeWithTag("bottom_nav_bar").assertIsDisplayed()

        // Entry point 1: Home Protection Card ("Protection ON") when no PIN is set
        composeRule.onNodeWithText("Protection ON").performClick()

        // Step 1: Bottom nav bar hidden, Step 1 UI visible
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithTag("set_pin_screen").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(composeRule.onAllNodesWithTag("bottom_nav_bar").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("set_pin_next_btn").assertIsDisplayed()

        // Advance to Step 2 and verify bottom nav bar stays hidden
        listOf("1", "2", "3", "4", "5").forEach { digit ->
            composeRule.onNodeWithTag("set_pin_key_$digit").performClick()
        }
        composeRule.onNodeWithTag("set_pin_next_btn").performClick()
        composeRule.onNodeWithTag("set_pin_save_btn").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("bottom_nav_bar").fetchSemanticsNodes().isEmpty())

        // Cancel restores bottom nav bar cleanly
        composeRule.onNodeWithTag("set_pin_cancel_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithTag("bottom_nav_bar").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("bottom_nav_bar").assertIsDisplayed()

        // Entry point 2: Settings -> Commitment & Security -> Self-Lock PIN
        composeRule.onNodeWithTag("nav_tab_${FocusHarborTab.SETTINGS.route}").performClick()
        composeRule.onNodeWithTag("settings_row_commitment").performScrollTo().performClick()
        composeRule.onNodeWithTag("cs_self_lock_pin_row").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithTag("set_pin_screen").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(composeRule.onAllNodesWithTag("bottom_nav_bar").fetchSemanticsNodes().isEmpty())

        // Complete Step 1 -> Step 2 -> Save restores bottom nav bar (and re-opens PinModal since not from protection gate)
        listOf("1", "2", "3", "4", "5").forEach { digit ->
            composeRule.onNodeWithTag("set_pin_key_$digit").performClick()
        }
        composeRule.onNodeWithTag("set_pin_next_btn").performClick()
        listOf("1", "2", "3", "4", "5").forEach { digit ->
            composeRule.onNodeWithTag("set_pin_key_$digit").performClick()
        }
        composeRule.onNodeWithTag("set_pin_save_btn").performClick()
        composeRule.mainClock.advanceTimeBy(2_500L)

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("bottom_nav_bar").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("bottom_nav_bar").assertIsDisplayed()
    }

    @Test
    fun fix2_pinModalOffsetsDownwardWithinContainerAndKeepsAllControlsUsable() {
        var biometricClicked = false
        var recoveryClicked = false
        var dismissed = false

        composeRule.setContent {
            FocusHarborTheme {
                PinModal(
                    retryCount = 9,
                    lockoutUntilMs = null,
                    fingerprintEnabled = true,
                    unlockFirstMethod = "pin",
                    testBiometricAvailabilityOverride = true,
                    onDismiss = { dismissed = true },
                    onPinSuccess = {},
                    onVerifyPin = { false },
                    onRecoveryRequested = { recoveryClicked = true },
                )
            }
        }

        composeRule.onNodeWithTag("pin_modal_card").assertIsDisplayed()
        composeRule.onNodeWithTag("pin_modal_key_1").assertIsDisplayed()
        composeRule.onNodeWithTag("pin_modal_key_0").assertIsDisplayed()
        composeRule.onNodeWithTag("pin_modal_biometric_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("pin_modal_forgot_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("pin_modal_cancel_btn").performScrollTo().assertIsDisplayed()

        val containerBounds = composeRule.onNodeWithTag("pin_modal_container").getBoundsInRoot()
        val cardBounds = composeRule.onNodeWithTag("pin_modal_card").getBoundsInRoot()
        val topGap = cardBounds.top - containerBounds.top
        val bottomGap = containerBounds.bottom - cardBounds.bottom

        assertTrue("Expected card top within container", cardBounds.top >= containerBounds.top)
        assertTrue("Expected card bottom within container", cardBounds.bottom <= containerBounds.bottom)
        assertTrue(
            "Expected PinModal dialog card shifted downward (topGap=$topGap, bottomGap=$bottomGap)",
            topGap >= bottomGap,
        )

        composeRule.onNodeWithTag("pin_modal_forgot_btn").performClick()
        assertTrue(recoveryClicked)

        composeRule.onNodeWithTag("pin_modal_cancel_btn").performClick()
        assertTrue(dismissed)
        assertTrue(!biometricClicked)
    }

    @Test
    fun fix3_settingsFirstUnlockMethodSelectorPersistsAndBiometricFallbackKeepsKeypadUsable() {
        var selectedMethod by mutableStateOf("pin")
        var pinVerified = false

        composeRule.setContent {
            FocusHarborTheme {
                if (selectedMethod == "pin") {
                    CommitmentSecurityRouteScreen(
                        preferences = PrototypeDefaults.defaultAppPreferencesEntity().copy(
                            pinHash = "hash-12345",
                            fingerprintUnlockEnabled = true,
                            pinUnlockFirstMethod = selectedMethod,
                        ),
                        contentPadding = PaddingValues(16.dp),
                        onBack = {},
                        onSetOrChangePin = {},
                        onToggleBiometricUnlock = {},
                        onSelectUnlockFirstMethod = { selectedMethod = it },
                        onForgotPin = {},
                    )
                } else {
                    PinModal(
                        retryCount = 0,
                        lockoutUntilMs = null,
                        fingerprintEnabled = true,
                        unlockFirstMethod = selectedMethod,
                        testBiometricAvailabilityOverride = false,
                        onDismiss = {},
                        onPinSuccess = { pinVerified = true },
                        onVerifyPin = { it == "12345" },
                        onRecoveryRequested = {},
                    )
                }
            }
        }

        // Default is "pin" selected
        composeRule.onNodeWithTag("cs_first_method_pin").performScrollTo().assertIsSelected()
        composeRule.onNodeWithTag("cs_first_method_biometric").performScrollTo().assertIsNotSelected()

        // Selecting biometric triggers callback; PinModal renders with biometric unavailable -> keypad stays usable
        composeRule.onNodeWithTag("cs_first_method_biometric").performClick()
        assertEquals("biometric", selectedMethod)

        composeRule.onNodeWithTag("pin_modal_card").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithTag("pin_modal_biometric_btn").fetchSemanticsNodes().isEmpty(),
        )
        listOf("1", "2", "3", "4", "5").forEach { digit ->
            composeRule.onNodeWithTag("pin_modal_key_$digit").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 3_000L) { pinVerified }
        assertTrue(pinVerified)
    }

    @Test
    fun fix4_focusProfileHeaderAndNewAndExistingSheetsRenderClearOfTopEdges() {
        var saveCount = 0

        composeRule.setContent {
            FocusHarborTheme {
                FocusProfileRouteScreen(
                    contentPadding = PaddingValues(bottom = 84.dp),
                    onBack = {},
                    onShowToast = {},
                )
            }
        }

        composeRule.onNodeWithTag("fp_header_row").assertIsDisplayed()
        val headerBounds = composeRule.onNodeWithTag("fp_header_row").getBoundsInRoot()
        assertTrue("Expected Focus Profile header below top edge", headerBounds.top >= 0.dp)

        // Open New Profile sheet
        composeRule.onNodeWithTag("fp_add_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithTag("fp_sheet_header_row").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("fp_sheet_header_row").assertIsDisplayed()
        composeRule.onNodeWithTag("fp_sheet_save_btn").assertIsDisplayed()
        val sheetHeaderBounds = composeRule.onNodeWithTag("fp_sheet_header_row").getBoundsInRoot()
        assertTrue("Expected sheet header below top edge", sheetHeaderBounds.top >= 0.dp)

        // Also explicitly verify EditProfileBottomSheet in existing-profile mode
        composeRule.setContent {
            FocusHarborTheme {
                val existingDraft = EditProfileDraft.fromEntity(
                    ScheduleEntity(
                        id = "student",
                        name = "Student Focus",
                        fixed = true,
                        type = "regular",
                        startTime = "21:00",
                        endTime = "23:00",
                        activeDays = "[6,0,1,2,3]",
                        date = null,
                        template = "student",
                        apps = "[]",
                        silenceNotifications = false,
                        honesty = false,
                        isActive = false,
                    ),
                )
                EditProfileBottomSheet(
                    initialDraft = existingDraft,
                    selectableApps = emptyList(),
                    installedLabels = emptyMap(),
                    is24Hour = false,
                    isBengali = false,
                    dayShortNames = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"),
                    monthShortNames = listOf(
                        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
                        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
                    ),
                    onShowToast = {},
                    onDismiss = {},
                    onSave = { saveCount += 1 },
                    onDelete = {},
                )
            }
        }

        composeRule.onNodeWithTag("fp_sheet_header_row").assertIsDisplayed()
        composeRule.onNodeWithTag("fp_sheet_save_btn").assertIsDisplayed()
        val editBounds = composeRule.onNodeWithTag("fp_sheet_header_row").getBoundsInRoot()
        assertTrue("Expected existing profile sheet header below top edge", editBounds.top >= 0.dp)
        composeRule.onNodeWithTag("fp_sheet_save_btn").performClick()
        assertEquals(1, saveCount)
    }

    @Test
    fun regularProtectionOffPinPromptShowsBiometricWhenEnabledAndAvailable() {
        val fakeDao = InMemoryAppPreferencesDao(
            PrototypeDefaults.defaultAppPreferencesEntity().copy(
                protectionEnabled = true,
                setupCompleted = true,
                setupStep = 4,
                pinHash = "hash-12345",
                fingerprintUnlockEnabled = true,
                pinUnlockFirstMethod = "pin",
            ),
        )
        val repository = AppPreferencesRepository(
            dao = fakeDao,
            dataStore = InMemoryStartupPreferencesStore(),
        )

        composeRule.setContent {
            val prefs by repository.preferencesFlow.collectAsState(
                initial = PrototypeDefaults.defaultAppPreferencesEntity(),
            )
            val scope = rememberCoroutineScope()
            val monitor = ProtectionMonitor(
                preferencesRepository = repository,
                scope = scope,
                statusInspector = { healthyEnvironmentStatus() },
            )
            FocusHarborTheme {
                FocusHarborApp(
                    preferences = prefs,
                    preferencesRepository = repository,
                    protectionMonitor = monitor,
                    testPinModalBiometricAvailabilityOverride = true,
                    onVerifyPinOverride = { true },
                )
            }
        }

        composeRule.onNodeWithTag("nav_tab_${FocusHarborTab.SETTINGS.route}").performClick()
        composeRule.onNodeWithText("Pause & Emergency Allowance").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("Complete Off with PIN").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Complete Off with PIN").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithTag("pin_modal_container").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pin_modal_biometric_btn").assertIsDisplayed()
    }

    private fun healthyEnvironmentStatus(): ProtectionEnvironmentStatus =
        ProtectionEnvironmentStatus(
            privateDnsActive = true,
            privateDnsHostname = PrototypeDefaults.REQUIRED_PRIVATE_DNS_HOST,
            hasActiveNetwork = true,
            networkPresent = true,
            displayOverOtherAppsGranted = true,
            accessibilityGranted = true,
            accessibilityRunning = true,
            ignoringBatteryOptimizations = true,
            usageAccessGranted = false,
            dnsSettingIntact = true,
        )

    private class InMemoryAppPreferencesDao(
        initial: AppPreferencesEntity,
    ) : AppPreferencesDao {
        private val state = MutableStateFlow<AppPreferencesEntity?>(initial)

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
            state.value = state.value?.copy(setupStep = step, setupCompleted = completed)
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
            state.value = state.value?.copy(pinHash = null, pinRetryCount = 0, pinLockoutUntil = null)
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

    private class InMemoryStartupPreferencesStore : StartupPreferencesStore {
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
}
