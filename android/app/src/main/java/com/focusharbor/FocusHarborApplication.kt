package com.focusharbor

import android.app.Application
import com.focusharbor.data.datastore.FocusHarborPreferencesDataStore
import com.focusharbor.data.db.FocusHarborDatabase
import com.focusharbor.data.repository.AppPreferencesRepository
import com.focusharbor.platform.ProtectionMonitor
import com.focusharbor.service.accessibility.AttemptCounter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FocusHarborApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: FocusHarborDatabase by lazy {
        FocusHarborDatabase.getInstance(this)
    }

    val preferencesDataStore: FocusHarborPreferencesDataStore by lazy {
        FocusHarborPreferencesDataStore(this)
    }

    val appPreferencesRepository: AppPreferencesRepository by lazy {
        AppPreferencesRepository(
            dao = database.appPreferencesDao(),
            dataStore = preferencesDataStore,
            scheduleDao = database.scheduleDao(),
            soundAssetDao = database.soundAssetDao(),
        )
    }

    val attemptCounter: AttemptCounter by lazy {
        AttemptCounter(blockedAttemptLogDao = database.blockedAttemptLogDao())
    }

    val protectionMonitor: ProtectionMonitor by lazy {
        ProtectionMonitor(
            context = this,
            preferencesRepository = appPreferencesRepository,
            scope = applicationScope,
        )
    }

    override fun onCreate() {
        super.onCreate()
        // Seed default preferences row off main thread without altering existing PIN retry/lockout
        // or dnsTamperFlag state, then start live tamper monitoring.
        applicationScope.launch {
            appPreferencesRepository.ensureDefaultRow()
            protectionMonitor.start()
        }
        applicationScope.launch {
            appPreferencesRepository.preferencesFlow.collect { prefs ->
                attemptCounter.onProtectionEnabledChanged(prefs.protectionEnabled)
            }
        }
    }
}
