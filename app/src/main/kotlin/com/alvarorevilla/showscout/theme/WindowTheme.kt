package com.alvarorevilla.showscout.theme

import android.content.res.Configuration
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.graphics.drawable.toDrawable
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutSystemColors

/**
 * Applies the system's light or dark mode to what Android draws outside Compose: edge-to-edge
 * with the system bars, and the window background. The activity handles a light/dark change
 * itself (no recreation), so the window theme from the manifest would otherwise stay in the old
 * mode: dark icons on graphite, or a light navigation bar on a dark app. Safe to call again.
 */
internal fun ComponentActivity.applyWindowTheme() {
    val dark = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
        Configuration.UI_MODE_NIGHT_YES
    // Transparent status bar and the theme's navigation scrim, icons readable on the background.
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
        navigationBarStyle = SystemBarStyle.auto(
            ScoutSystemColors.navigationBarScrim(dark = false),
            ScoutSystemColors.navigationBarScrim(dark = true)
        ) { dark }
    )
    window.setBackgroundDrawable(ScoutSystemColors.windowBackground(dark).toDrawable())
}
