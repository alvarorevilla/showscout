package com.alvarorevilla.showscout

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.feature.settings.presentation.SettingsViewModel
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single activity. It only hosts Compose; screens and navigation live in the features. An
 * `AppCompatActivity` so the per-app language also applies before Android 13.
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    /** The app's language and theme: the theme of the whole app comes from here. */
    private val settings: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super.onCreate: swaps the splash theme for the app theme once the first frame is ready.
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // The splash stays until the stored theme is read, so the app never flashes the other one.
        splash.setKeepOnScreenCondition { settings.state.value.settings == null }
        // Draw behind the system bars (the default look from targetSdk 35); the UI handles the insets.
        enableEdgeToEdge()
        setContent {
            val state by settings.state.collectAsStateWithLifecycle()
            ScoutTheme(darkTheme = state.settings?.darkTheme ?: isSystemInDarkTheme()) {
                ShowScoutApp()
            }
        }
    }
}
