package com.focusharbor.service.boot

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.UserManager
import com.focusharbor.FocusHarborApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Resets the Self-Lock PIN retry counter and any active lockout solely after a full phone restart
 * (`02_AppFlow.md` §16a). App close/reopen and force-stop deliberately preserve the lockout state.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_LOCKED_BOOT_COMPLETED) {
            return
        }

        val userManager = context.getSystemService(UserManager::class.java)
        if (userManager != null && !userManager.isUserUnlocked) {
            // Room lives in Credential-Encrypted storage; BOOT_COMPLETED delivers once unlocked.
            return
        }

        val app = context.applicationContext as? FocusHarborApplication ?: return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                app.appPreferencesRepository.resetPinLockoutOnDeviceBoot()
                // Detect whether Private DNS / Accessibility / Overlay was tampered across reboot;
                // never auto-resumes protection if already OFF.
                app.protectionMonitor.checkNow()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
