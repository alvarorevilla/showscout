package com.alvarorevilla.showscout

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.presentation.SettingsActions
import com.alvarorevilla.showscout.feature.settings.presentation.SettingsViewModel
import com.alvarorevilla.showscout.theme.WindowTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch

/**
 * Single activity. It only hosts Compose; screens and navigation live in the features. An
 * `AppCompatActivity` for its own day/night mode (`localNightMode`), which follows the app's theme.
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    /** The app's settings: the theme of the whole app comes from here. */
    private val settings: SettingsViewModel by viewModels()

    /** The app's theme on the window and the system bars (outside Compose). */
    private val windowTheme = WindowTheme(this)

    /** Set once the stored theme is applied to the window and the system bars. */
    private var themeApplied = false

    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super.onCreate: swaps the splash theme for the app theme. The splash stays until
        // the stored theme is applied, so the app never shows the other one.
        installSplashScreen().setKeepOnScreenCondition { !themeApplied }
        super.onCreate(savedInstanceState)
        // Applied by the activity, not from Compose: the splash must not wait for a frame it is
        // holding back. It also turns on edge-to-edge, with the theme's system bars. Not tied to
        // the lifecycle on purpose: applying the theme is idempotent and must happen while stopped
        // too, so the app returns in the chosen theme.
        lifecycleScope.launch {
            settings.state.mapNotNull { it.settings }.collect(::applyTheme)
        }
        setContent {
            val state by settings.state.collectAsStateWithLifecycle()
            // Nothing is drawn before the settings are read: the splash covers those few ms.
            val stored = state.settings ?: return@setContent
            val darkTheme = stored.isDark(systemDark = isSystemInDarkTheme())
            ScoutTheme(darkTheme = darkTheme) {
                // The theme switch shows the theme applied here, and a tap shows on the next frame.
                ShowScoutApp(searchActions = {
                    SettingsActions(darkTheme, onEvent = settings::onEvent)
                })
            }
        }
    }

    private fun applyTheme(settings: AppSettings) {
        windowTheme.apply(settings)
        themeApplied = true
    }

    /**
     * The manifest handles language and light/dark changes: they redraw in place, without
     * recreating.
     */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // The system theme may have changed (uiMode is handled here too). Posted: AppCompat
        // restyles the window after this call, which could leave the system bars in the other
        // theme.
        window.decorView.post { settings.state.value.settings?.let(::applyTheme) }
    }
}
