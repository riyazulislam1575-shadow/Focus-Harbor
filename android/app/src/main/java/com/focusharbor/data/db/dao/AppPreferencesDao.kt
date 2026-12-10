package com.focusharbor.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.focusharbor.data.db.entity.AppPreferencesEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppPreferencesDao {

    @Query("SELECT * FROM app_preferences WHERE id = 1")
    fun observe(): Flow<AppPreferencesEntity?>

    @Query("SELECT * FROM app_preferences WHERE id = 1")
    suspend fun getOnce(): AppPreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(entity: AppPreferencesEntity): Long

    @Update
    suspend fun update(entity: AppPreferencesEntity)

    @Query("UPDATE app_preferences SET theme = :theme WHERE id = 1")
    suspend fun updateTheme(theme: String)

    @Query("UPDATE app_preferences SET language = :language WHERE id = 1")
    suspend fun updateLanguage(language: String)

    @Query("UPDATE app_preferences SET splashAnimationEnabled = :enabled WHERE id = 1")
    suspend fun updateSplashAnimationEnabled(enabled: Boolean)

    @Query("UPDATE app_preferences SET firstBootDone = 1 WHERE id = 1")
    suspend fun markFirstBootDone()

    @Query("UPDATE app_preferences SET setupStep = :step, setupCompleted = :completed WHERE id = 1")
    suspend fun updateSetupState(step: Int, completed: Boolean)

    @Query("UPDATE app_preferences SET protectionEnabled = :enabled, dnsTamperFlag = :tamperFlag WHERE id = 1")
    suspend fun updateProtectionState(enabled: Boolean, tamperFlag: String?)

    @Query("UPDATE app_preferences SET pinHash = :pinHash, fingerprintUnlockEnabled = :fingerprintEnabled, pinRetryCount = 0, pinLockoutUntil = NULL WHERE id = 1")
    suspend fun saveNewPinAndResetLockout(pinHash: String, fingerprintEnabled: Boolean)

    @Query("UPDATE app_preferences SET pinHash = NULL, pinRetryCount = 0, pinLockoutUntil = NULL WHERE id = 1")
    suspend fun clearPinHash()

    @Query("UPDATE app_preferences SET fingerprintUnlockEnabled = :enabled WHERE id = 1")
    suspend fun updateFingerprintUnlockEnabled(enabled: Boolean)

    @Query("UPDATE app_preferences SET pinUnlockFirstMethod = :method WHERE id = 1")
    suspend fun updatePinUnlockFirstMethod(method: String)

    @Query("UPDATE app_preferences SET pinRetryCount = :retryCount, pinLockoutUntil = :lockoutUntil WHERE id = 1")
    suspend fun updatePinLockoutState(retryCount: Int, lockoutUntil: Long?)

    /**
     * Called ONLY by BootCompletedReceiver after a full device restart (02_AppFlow.md §16a).
     * Never call on app launch or process recreation.
     */
    @Query("UPDATE app_preferences SET pinRetryCount = 0, pinLockoutUntil = NULL WHERE id = 1")
    suspend fun resetPinLockoutOnBoot()

    @Query("UPDATE app_preferences SET dashboardCardOrder = :order WHERE id = 1")
    suspend fun updateDashboardCardOrder(order: String)

    @Query("UPDATE app_preferences SET dashboardTopCard = :topCard, dashboardGreetingJson = :greetingJson WHERE id = 1")
    suspend fun updateDashboardHeader(topCard: String, greetingJson: String)

    @Query("UPDATE app_preferences SET hubJson = :hubJson WHERE id = 1")
    suspend fun updateHubJson(hubJson: String?)

    @Query("UPDATE app_preferences SET clockStyleJson = :clockStyleJson WHERE id = 1")
    suspend fun updateClockStyleJson(clockStyleJson: String)

    @Query("UPDATE app_preferences SET reelsShortsToggles = :togglesJson WHERE id = 1")
    suspend fun updateReelsShortsToggles(togglesJson: String)

    @Query("UPDATE app_preferences SET websiteBlockerRedirectUrl = :url WHERE id = 1")
    suspend fun updateWebsiteBlockerRedirectUrl(url: String)

    @Query("UPDATE app_preferences SET dailyPauseAllowanceMinutes = :minutes WHERE id = 1")
    suspend fun updateDailyPauseAllowanceMinutes(minutes: Int)

    @Query("UPDATE app_preferences SET emergencyAllowanceResetTime = :time WHERE id = 1")
    suspend fun updateEmergencyAllowanceResetTime(time: String)

    @Query("UPDATE app_preferences SET strictFocusDefault = :enabled WHERE id = 1")
    suspend fun updateStrictFocusDefault(enabled: Boolean)

    @Query("UPDATE app_preferences SET strictBypassDay = :day WHERE id = 1")
    suspend fun updateStrictBypassDay(day: String?)
}
