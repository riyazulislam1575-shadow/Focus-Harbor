package com.focusharbor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusharbor.ui.FocusHarborApp
import com.focusharbor.ui.theme.FocusHarborPalette
import com.focusharbor.ui.theme.FocusHarborTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as FocusHarborApplication

        setContent {
            val prefs by app.appPreferencesRepository.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = null,
            )
            val currentPrefs = prefs
            if (currentPrefs == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(FocusHarborPalette.BackgroundLight),
                )
            } else {
                FocusHarborTheme(
                    themeMode = currentPrefs.theme,
                    language = currentPrefs.language,
                ) {
                    FocusHarborApp(
                        preferences = currentPrefs,
                        preferencesRepository = app.appPreferencesRepository,
                        protectionMonitor = app.protectionMonitor,
                    )
                }
            }
        }
    }
}
