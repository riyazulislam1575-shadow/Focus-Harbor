package com.focusharbor.data.repository

import com.focusharbor.data.datastore.StartupPreferences
import com.focusharbor.data.datastore.StartupPreferencesStore
import com.focusharbor.data.db.dao.AppPreferencesDao
import com.focusharbor.data.db.dao.ScheduleDao
import com.focusharbor.data.db.dao.SoundAssetDao
import com.focusharbor.data.db.entity.AppPreferencesEntity
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString

/**
 * Single source of truth for singleton app preferences (`app_preferences` row id = 1)
 * with fast-access DataStore mirroring for startup theme/locale/splash state.
 */
class AppPreferencesRepository(
    private val dao: AppPreferencesDao,
    private val dataStore: StartupPreferencesStore,
    private val scheduleDao: ScheduleDao? = null,
    private val soundAssetDao: SoundAssetDao? = null,
) {
    private val bootstrapMutex = Mutex()

    val preferencesFlow: Flow<AppPreferencesEntity> =
        dao.observe().map { it ?: PrototypeDefaults.defaultAppPreferencesEntity() }

    val startupPreferencesFlow: Flow<StartupPreferences> = dataStore.startupPreferencesFlow

    /**
     * Inserts the default row (`id = 1`) once if absent using `PrototypeDefaults` (`core.js` `DEFAULTS`),
     * seeds the three fixed Focus Profiles (`ensureFixedProfiles()`), pre-fills all 60 Wave `sound_assets`
     * metadata rows (`pending_verification`), and leaves existing user settings and PIN retry/lockout untouched.
     *
     * Never clears `pinRetryCount` or `pinLockoutUntil` (`02_AppFlow.md` §16a).
     */
    suspend fun ensureDefaultRow(
        todayDateKey: String = LocalDate.now().toString(),
    ): AppPreferencesEntity = bootstrapMutex.withLock {
        val defaults = PrototypeDefaults.defaultAppPreferencesEntity()
        dao.insertIfAbsent(defaults)
        scheduleDao?.ensureFixedProfiles(PrototypeDefaults.defaultFixedScheduleEntities(todayDateKey))
        soundAssetDao?.insertAllIfAbsent(PrototypeDefaults.WAVE_SOUND_ASSETS)
        val current = dao.getOnce() ?: defaults
        dataStore.syncFromEntity(current)
        current
    }

    suspend fun getSnapshot(): AppPreferencesEntity = dao.getOnce() ?: ensureDefaultRow()

    suspend fun setTheme(theme: String) {
        val valid = when (theme) {
            "light", "dark", "system" -> theme
            else -> PrototypeDefaults.THEME
        }
        ensureDefaultRow()
        dao.updateTheme(valid)
        dataStore.setTheme(valid)
    }

    suspend fun setLanguage(language: String) {
        val valid = when (language) {
            "en", "bn", "system" -> language
            else -> PrototypeDefaults.LANGUAGE
        }
        ensureDefaultRow()
        dao.updateLanguage(valid)
        dataStore.setLanguage(valid)
    }

    suspend fun setSplashAnimationEnabled(enabled: Boolean) {
        ensureDefaultRow()
        dao.updateSplashAnimationEnabled(enabled)
        dataStore.setSplashAnimationEnabled(enabled)
    }

    suspend fun markFirstBootDone() {
        ensureDefaultRow()
        dao.markFirstBootDone()
        dataStore.markFirstBootDone()
    }

    suspend fun updateSetupState(step: Int, completed: Boolean) {
        ensureDefaultRow()
        dao.updateSetupState(step.coerceIn(1, 7), completed)
    }

    suspend fun updateProtectionState(enabled: Boolean, tamperFlag: String?) {
        ensureDefaultRow()
        dao.updateProtectionState(enabled, tamperFlag)
    }

    suspend fun updatePinLockoutState(retryCount: Int, lockoutUntil: Long?) {
        ensureDefaultRow()
        dao.updatePinLockoutState(retryCount.coerceAtLeast(0), lockoutUntil)
    }

    /** Called strictly from BootCompletedReceiver on device reboot (`02_AppFlow.md` §16a). */
    suspend fun resetPinLockoutOnDeviceBoot() {
        ensureDefaultRow()
        dao.resetPinLockoutOnBoot()
    }

    suspend fun saveNewPinAndResetLockout(pinHash: String, fingerprintEnabled: Boolean) {
        ensureDefaultRow()
        dao.saveNewPinAndResetLockout(pinHash, fingerprintEnabled)
    }

    suspend fun clearPinHash() {
        ensureDefaultRow()
        dao.clearPinHash()
    }

    suspend fun setFingerprintUnlockEnabled(enabled: Boolean) {
        ensureDefaultRow()
        dao.updateFingerprintUnlockEnabled(enabled)
    }

    suspend fun setPinUnlockFirstMethod(method: String) {
        ensureDefaultRow()
        dao.updatePinUnlockFirstMethod(normalisePinUnlockFirstMethod(method))
    }

    suspend fun updateDashboardCardOrder(order: List<String>) {
        ensureDefaultRow()
        dao.updateDashboardCardOrder(normaliseDashboardOrder(order).joinToString(","))
    }

    suspend fun updateDashboardHeader(topCard: String, greeting: DashboardGreetingState) {
        ensureDefaultRow()
        val safeTop = if (topCard == "greet") "greet" else "hero"
        dao.updateDashboardHeader(safeTop, PrototypeDefaults.json.encodeToString(greeting))
    }

    suspend fun updateHubLayout(layout: HubLayoutState) {
        ensureDefaultRow()
        val normalised = normaliseHubLayout(layout)
        dao.updateHubJson(PrototypeDefaults.json.encodeToString(normalised))
    }

    suspend fun resetHubLayout() {
        ensureDefaultRow()
        dao.updateHubJson(null)
    }

    suspend fun updateClockStyle(clockStyle: ClockStyleState) {
        ensureDefaultRow()
        dao.updateClockStyleJson(PrototypeDefaults.json.encodeToString(clockStyle))
    }

    suspend fun updateReelsShortsToggles(toggles: ReelsShortsToggles) {
        ensureDefaultRow()
        dao.updateReelsShortsToggles(PrototypeDefaults.json.encodeToString(toggles))
    }

    suspend fun updateWebsiteBlockerRedirectUrl(url: String) {
        ensureDefaultRow()
        val normalized = url.trim().ifBlank { PrototypeDefaults.WEBSITE_BLOCKER_REDIRECT_URL }
        dao.updateWebsiteBlockerRedirectUrl(normalized)
    }

    suspend fun setDailyPauseAllowanceMinutes(minutes: Int) {
        ensureDefaultRow()
        dao.updateDailyPauseAllowanceMinutes(minutes.coerceIn(1, 180))
    }

    suspend fun setEmergencyAllowanceResetTime(time: String) {
        ensureDefaultRow()
        dao.updateEmergencyAllowanceResetTime(AllowanceTimeRules.normaliseResetTime(time))
    }

    suspend fun setStrictFocusDefault(enabled: Boolean) {
        ensureDefaultRow()
        dao.updateStrictFocusDefault(enabled)
    }

    suspend fun recordStrictBypassDay(day: String?) {
        ensureDefaultRow()
        dao.updateStrictBypassDay(day?.trim()?.ifBlank { null })
    }

    companion object {
        /** Reorder-only rule (`03_UI_Spec.md` §7.1, `core.js` `normaliseQa`). */
        fun normaliseDashboardOrder(raw: List<String>): List<String> {
            val valid = raw.filter { it in PrototypeDefaults.QA_DEFAULT }.distinct()
            val missing = PrototypeDefaults.QA_DEFAULT.filterNot { it in valid }
            return valid + missing
        }

        /** Drops unknown hub ids and appends missing ids in preset order (`05_Schema.md` §2.1). */
        fun normaliseHubLayout(layout: HubLayoutState?): HubLayoutState {
            if (layout == null) return PrototypeDefaults.defaultHubLayoutState()
            val orderValid = layout.order.filter { it in PrototypeDefaults.HUB_PRESET_ORDER }.distinct()
            val orderMissing = PrototypeDefaults.HUB_PRESET_ORDER.filterNot { it in orderValid }
            val fullOrder = orderValid + orderMissing
            val mainValid = layout.main.filter { it in PrototypeDefaults.HUB_PRESET_ORDER }.distinct()
            return HubLayoutState(
                order = fullOrder,
                main = if (mainValid.isEmpty()) PrototypeDefaults.HUB_PRESET_MAIN else mainValid,
            )
        }

        const val PIN_UNLOCK_METHOD_PIN: String = "pin"
        const val PIN_UNLOCK_METHOD_BIOMETRIC: String = "biometric"

        fun normalisePinUnlockFirstMethod(raw: String?): String = when (raw?.trim()?.lowercase()) {
            PIN_UNLOCK_METHOD_BIOMETRIC -> PIN_UNLOCK_METHOD_BIOMETRIC
            else -> PIN_UNLOCK_METHOD_PIN
        }
    }
}
