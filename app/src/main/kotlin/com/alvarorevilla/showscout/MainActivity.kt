package com.alvarorevilla.showscout

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import dagger.hilt.android.AndroidEntryPoint

/** Single activity. It only hosts Compose; screens and navigation live in the features. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super.onCreate: swaps the splash theme for the app theme once the first frame is ready.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Draw behind the system bars (the default look from targetSdk 35); the UI handles the insets.
        enableEdgeToEdge()
        setContent {
            ScoutTheme {
                ShowScoutApp()
            }
        }
    }
}
