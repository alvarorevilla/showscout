package com.alvarorevilla.showscout

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.theme.applyWindowTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
internal class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        applyWindowTheme()
        setContent {
            ScoutTheme {
                ShowScoutApp()
            }
        }
    }

    /** The manifest handles language and light/dark changes in place, without recreating. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Compose follows a light/dark change on its own; the bars and window do not. Posted: the
        // window is restyled after this call, which would leave the status bar icons stale.
        window.decorView.post { applyWindowTheme() }
    }
}
