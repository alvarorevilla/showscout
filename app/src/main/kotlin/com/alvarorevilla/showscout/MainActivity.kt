package com.alvarorevilla.showscout

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.theme.applyWindowTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single activity. It only hosts Compose; screens and navigation live in the features. The theme
 * follows the system's light or dark mode.
 */
@AndroidEntryPoint
internal class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super.onCreate: swaps the splash theme for the app theme once the first frame is
        // ready.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Edge-to-edge, with the system bars and the window in the system's theme.
        applyWindowTheme()
        setContent {
            ScoutTheme {
                ShowScoutApp()
            }
        }
    }

    /**
     * The manifest handles language and light/dark changes: they redraw in place, without
     * recreating.
     */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // The system theme may have changed (uiMode is handled here too): Compose follows it on
        // its own, the system bars and the window do not. Posted: the window is restyled after
        // this call, which would leave the status bar icons in the old mode.
        window.decorView.post { applyWindowTheme() }
    }
}
