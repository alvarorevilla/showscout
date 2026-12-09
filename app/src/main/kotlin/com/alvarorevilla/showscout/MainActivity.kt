package com.alvarorevilla.showscout

import android.app.UiModeManager
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.feature.settings.presentation.SettingsActions
import com.alvarorevilla.showscout.feature.settings.presentation.SettingsViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch

/** Navigation bar scrims (3-button navigation), off-white and graphite, as in Now in Android. */
private const val LIGHT_SCRIM = 0xE6FAFAF8.toInt()
private const val DARK_SCRIM = 0x80121212.toInt()

/**
 * Single activity. It only hosts Compose; screens and navigation live in the features. An
 * `AppCompatActivity` so the per-app language also applies before Android 13.
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    /** The app's language and theme: the theme of the whole app comes from here. */
    private val settings: SettingsViewModel by viewModels()

    /** Set once the stored theme is applied to the window and the system bars. */
    private var themeApplied = false

    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super.onCreate: swaps the splash theme for the app theme once the first frame is ready.
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // The splash stays until the stored theme is applied, so the app never shows the other one.
        splash.setKeepOnScreenCondition { !themeApplied }
        // Draw behind the system bars (the default look from targetSdk 35); the UI handles the insets.
        enableEdgeToEdge()
        // Applied by the activity, not from Compose: the splash must not wait for a frame it is holding back.
        lifecycleScope.launch {
            settings.state.mapNotNull {
                it.settings
            }.collect { stored -> applyTheme(stored.darkTheme) }
        }
        setContent {
            val state by settings.state.collectAsStateWithLifecycle()
            // Nothing is drawn before the settings are read: the splash covers those few ms.
            val stored = state.settings ?: return@setContent
            ScoutTheme(darkTheme = stored.darkTheme ?: isSystemInDarkTheme()) {
                // The switches use this activity's settings, so a theme tap shows on the next frame.
                ShowScoutApp(searchActions = {
                    SettingsActions(stored, onEvent = settings::onEvent)
                })
            }
        }
    }

    /**
     * The system bars' icons and the window behind Compose follow the app's theme, which can differ
     * from the system's: otherwise dark icons on graphite, or a light window during the splash exit.
     * [storedDark] is `null` while the app follows the system.
     */
    private fun applyTheme(storedDark: Boolean?) {
        // The activity's own day/night mode: Android and AppCompat then agree with the app on the theme,
        // so restyling the window (on a language change, for instance) never brings the other one back.
        delegate.localNightMode = when (storedDark) {
            true -> AppCompatDelegate.MODE_NIGHT_YES
            false -> AppCompatDelegate.MODE_NIGHT_NO
            null -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        // Android 12+: the system keeps the app's own mode, so the next splash (drawn before the app
        // runs) already uses the theme chosen here. Before 12 the splash follows the system.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(UiModeManager::class.java).setApplicationNightMode(
                when (storedDark) {
                    true -> UiModeManager.MODE_NIGHT_YES
                    false -> UiModeManager.MODE_NIGHT_NO
                    null -> UiModeManager.MODE_NIGHT_AUTO
                }
            )
        }
        val dark = storedDark ?: isSystemDark()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
            navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { dark }
        )
        window.setBackgroundDrawableResource(
            if (dark) R.color.brand_graphite else R.color.brand_off_white
        )
        themeApplied = true
    }

    private fun isSystemDark() =
        resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES

    /**
     * The manifest handles locale changes so Android 13+ redraws only the texts. Before 13, AppCompat
     * switches the language inside the app and Compose would not see it: the screen is recreated, as
     * it always was there.
     */
    override fun onConfigurationChanged(newConfig: Configuration) {
        val previous = resources.configuration.locales
        super.onConfigurationChanged(newConfig)
        // The system theme may have changed (uiMode is handled here too). Posted: AppCompat restyles the
        // window after this call on a locale change, which left light system bars on a dark app.
        window.decorView.post { settings.state.value.settings?.let { applyTheme(it.darkTheme) } }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU &&
            newConfig.locales != previous
        ) {
            recreate()
        }
    }
}
