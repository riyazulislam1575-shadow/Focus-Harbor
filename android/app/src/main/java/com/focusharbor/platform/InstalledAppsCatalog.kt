package com.focusharbor.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.SystemClock
import android.util.Log
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Process-wide cached snapshot of installed launchable and core system apps (`07_BugFixes.md` §16d).
 * Warmed once in [com.focusharbor.FocusHarborApplication.onCreate] and refreshed after a 1-second
 * debounce when packages are added, changed, replaced, or removed.
 */
class InstalledAppsCatalog(
    private val scope: CoroutineScope,
    private val onSnapshotRefreshed: suspend (InstalledDeviceAppsSnapshot) -> Unit = {},
) {
    private val _snapshot = MutableStateFlow<InstalledDeviceAppsSnapshot?>(null)
    val snapshot: StateFlow<InstalledDeviceAppsSnapshot?> = _snapshot.asStateFlow()

    private val refreshMutex = Mutex()
    private val receiverRegistered = AtomicBoolean(false)
    private var debouncedRefreshJob: Job? = null

    suspend fun refresh(context: Context): InstalledDeviceAppsSnapshot = refreshMutex.withLock {
        val startMs = SystemClock.elapsedRealtime()
        val loaded = withContext(Dispatchers.IO) {
            InstalledAppsResolver.loadSnapshot(context.applicationContext)
        }
        val elapsed = SystemClock.elapsedRealtime() - startMs
        Log.d("FocusAppList", "snapshot apps=${loaded.launchableApps.size} in $elapsed ms")
        _snapshot.value = loaded
        onSnapshotRefreshed(loaded)
        loaded
    }

    fun scheduleRefresh(context: Context, debounceMs: Long = DEFAULT_DEBOUNCE_MS) {
        val appContext = context.applicationContext
        debouncedRefreshJob?.cancel()
        debouncedRefreshJob = scope.launch {
            delay(debounceMs)
            refresh(appContext)
        }
    }

    fun registerPackageReceiver(context: Context) {
        if (!receiverRegistered.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                if (action == Intent.ACTION_PACKAGE_ADDED ||
                    action == Intent.ACTION_PACKAGE_REMOVED ||
                    action == Intent.ACTION_PACKAGE_CHANGED ||
                    action == Intent.ACTION_PACKAGE_REPLACED
                ) {
                    scheduleRefresh(appContext)
                }
            }
        }
        runCatching {
            appContext.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        }.onFailure {
            receiverRegistered.set(false)
        }
    }

    companion object {
        const val DEFAULT_DEBOUNCE_MS: Long = 1_000L
    }
}
