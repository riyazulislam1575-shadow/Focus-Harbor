package com.focusharbor

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusharbor.ui.FocusHarborApp
import com.focusharbor.ui.splash.BootSplashMode
import com.focusharbor.ui.splash.BootSplashOverlay
import com.focusharbor.ui.splash.BootSplashRules
import com.focusharbor.ui.theme.FocusHarborTheme

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as FocusHarborApplication

        setContent {
            val prefs by app.appPreferencesRepository.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = null,
            )
            val context = LocalContext.current
            var showBootSplash by rememberSaveable { mutableStateOf(true) }
            var capturedMode by remember { mutableStateOf<BootSplashMode?>(null) }
            var markedFirstBoot by remember { mutableStateOf(false) }

            val currentPrefs = prefs
            if (currentPrefs == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF1B2B21)),
                )
            } else {
                val activeMode = capturedMode ?: BootSplashRules.resolveMode(
                    firstBootDone = currentPrefs.firstBootDone,
                    splashAnimationEnabled = currentPrefs.splashAnimationEnabled,
                    reduceMotionEnabled = BootSplashRules.isReduceMotionEnabled(context),
                ).also { capturedMode = it }

                LaunchedEffect(showBootSplash, currentPrefs.firstBootDone) {
                    if (showBootSplash && !currentPrefs.firstBootDone && !markedFirstBoot) {
                        markedFirstBoot = true
                        app.appPreferencesRepository.markFirstBootDone()
                    }
                }

                FocusHarborTheme(
                    themeMode = currentPrefs.theme,
                    language = currentPrefs.language,
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        FocusHarborApp(
                            preferences = currentPrefs,
                            preferencesRepository = app.appPreferencesRepository,
                            protectionMonitor = app.protectionMonitor,
                        )
                        if (showBootSplash) {
                            BootSplashOverlay(
                                mode = activeMode,
                                onFinished = { showBootSplash = false },
                            )
                        }
                    }
                }
            }
        }
    }
}
