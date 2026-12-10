package com.focusharbor

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.focusharbor.data.datastore.FocusHarborPreferencesDataStore
import com.focusharbor.data.db.FocusHarborDatabase
import com.focusharbor.data.repository.AndroidAllowanceClock
import com.focusharbor.data.repository.AppBlockRulesRepository
import com.focusharbor.data.repository.AppPreferencesRepository
import com.focusharbor.data.repository.PauseAllowanceRepository
import com.focusharbor.data.repository.BlockedWebsiteRepository
import com.focusharbor.data.repository.ScheduleRepository
import com.focusharbor.platform.DailyUsageMeter
import com.focusharbor.platform.InstalledAppsCatalog
import com.focusharbor.platform.InstalledAppsResolver
import com.focusharbor.platform.ProtectionMonitor
import com.focusharbor.platform.UsageStatsMeter
import com.focusharbor.security.AppPreferencesPinHashStorage
import com.focusharbor.security.AppPreferencesPinLockStateStore
import com.focusharbor.security.PinManager
import com.focusharbor.security.PinVerifier
import com.focusharbor.service.accessibility.AttemptCounter
import com.focusharbor.study.AndroidStudyClock
import com.focusharbor.study.RoomPomodoroSessionStore
import com.focusharbor.study.StudySessionController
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
            soundAssetDao = database.soundAssetDao(),
        )
    }

    val pauseAllowanceRepository: PauseAllowanceRepository by lazy {
        PauseAllowanceRepository(
            database = database,
            preferencesRepository = appPreferencesRepository,
            clock = AndroidAllowanceClock(this),
        )
    }

    val studySessionController: StudySessionController by lazy {
        StudySessionController(
            sessionStore = RoomPomodoroSessionStore(database.pomodoroSessionDao()),
            clock = AndroidStudyClock(),
        )
    }

    private val allowanceClockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            pauseAllowanceRepository.requestReconcile()
        }
    }

    val appBlockRulesRepository: AppBlockRulesRepository by lazy {
        val seedPrefs = getSharedPreferences("focus_harbor_app_blocker_seed", Context.MODE_PRIVATE)
        AppBlockRulesRepository(
            dao = database.trackedAppDao(),
            ownPackageName = packageName,
            hasSeededDefaultWhitelist = { seedPrefs.getBoolean("default_whitelist_seeded", false) },
            markDefaultWhitelistSeeded = { seedPrefs.edit().putBoolean("default_whitelist_seeded", true).apply() },
        )
    }

    val blockedWebsiteRepository: BlockedWebsiteRepository by lazy {
        val seedPrefs = getSharedPreferences("focus_harbor_website_blocker_seed", Context.MODE_PRIVATE)
        BlockedWebsiteRepository(
            dao = database.blockedWebsiteDao(),
            hasSeededDefaults = { seedPrefs.getBoolean("default_websites_seeded", false) },
            markDefaultsSeeded = { seedPrefs.edit().putBoolean("default_websites_seeded", true).apply() },
        )
    }

    val scheduleRepository: ScheduleRepository by lazy {
        val seedPrefs = getSharedPreferences("focus_harbor_schedule_seed", Context.MODE_PRIVATE)
        ScheduleRepository(
            dao = database.scheduleDao(),
            ownPackageName = packageName,
            hasSeededDefaults = { seedPrefs.getBoolean("default_schedules_seeded", false) },
            markDefaultsSeeded = { seedPrefs.edit().putBoolean("default_schedules_seeded", true).apply() },
        )
    }

    val dailyUsageMeter: DailyUsageMeter by lazy {
        UsageStatsMeter(context = this)
    }

    val attemptCounter: AttemptCounter by lazy {
        AttemptCounter(blockedAttemptLogDao = database.blockedAttemptLogDao())
    }

    val installedAppsCatalog: InstalledAppsCatalog by lazy {
        InstalledAppsCatalog(
            scope = applicationScope,
            onSnapshotRefreshed = { snapshot ->
                appBlockRulesRepository.syncSystemApps(snapshot.systemApps)
            },
        )
    }

    val pinManager: PinManager by lazy {
        PinManager(
            storage = AppPreferencesPinHashStorage(
                context = this,
                preferencesRepository = appPreferencesRepository,
            ),
        )
    }

    val pinVerifier: PinVerifier by lazy {
        PinVerifier(
            pinManager = pinManager,
            lockStateStore = AppPreferencesPinLockStateStore(appPreferencesRepository),
        )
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
        installedAppsCatalog.registerPackageReceiver(this)
        registerReceiver(
            allowanceClockReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(Intent.ACTION_DATE_CHANGED)
            },
            Context.RECEIVER_NOT_EXPORTED,
        )
        // Seed default preferences row off main thread without altering existing PIN retry/lockout
        // or dnsTamperFlag state, then start live tamper monitoring.
        applicationScope.launch {
            appPreferencesRepository.ensureDefaultRow()
            pauseAllowanceRepository.reconcileNow()
            val installedSnapshot = installedAppsCatalog.refresh(this@FocusHarborApplication)
            val browserPkgs = InstalledAppsResolver.resolveBrowserPackages(this@FocusHarborApplication)
            val systemPkgs = installedSnapshot.systemApps.mapNotNullTo(mutableSetOf()) { it.packageName }
            appBlockRulesRepository.seedDefaultWhitelistIfInstalled(installedSnapshot.allInstalledLabels)
            blockedWebsiteRepository.seedDefaultsIfFirstRun()
            scheduleRepository.seedDefaultsIfFirstRun(
                installedPackages = installedSnapshot.allInstalledLabels.keys,
                browserPackages = browserPkgs,
                systemPackages = systemPkgs,
            )
            protectionMonitor.start()
        }
        applicationScope.launch {
            pauseAllowanceRepository.runMaintenanceLoop()
        }
        applicationScope.launch {
            studySessionController.runTickerLoop()
        }
        applicationScope.launch {
            var lastProtectionEnabled: Boolean? = null
            var lastAllowanceSettings: Pair<Int, String>? = null
            appPreferencesRepository.preferencesFlow.collect { prefs ->
                attemptCounter.onProtectionEnabledChanged(prefs.protectionEnabled)
                val allowanceSettings = prefs.dailyPauseAllowanceMinutes to prefs.emergencyAllowanceResetTime
                if (lastAllowanceSettings != allowanceSettings) {
                    pauseAllowanceRepository.requestReconcile()
                }
                if (lastProtectionEnabled != prefs.protectionEnabled && !prefs.protectionEnabled) {
                    runCatching { pauseAllowanceRepository.endAllActivePauses() }
                }
                lastAllowanceSettings = allowanceSettings
                lastProtectionEnabled = prefs.protectionEnabled
            }
        }
    }
}
