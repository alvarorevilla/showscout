package com.alvarorevilla.showscout.theme

import android.content.res.Configuration
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.graphics.drawable.toDrawable
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutSystemColors

/**
 * The system's light or dark mode for the bars and the window, which Compose does not draw; called
 * again on each change, as the activity is not recreated. See decision "Theme follows the system".
 */
internal fun ComponentActivity.applyWindowTheme() {
    val dark = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
        Configuration.UI_MODE_NIGHT_YES
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
        navigationBarStyle = SystemBarStyle.auto(
            ScoutSystemColors.navigationBarScrim(dark = false),
            ScoutSystemColors.navigationBarScrim(dark = true)
        ) { dark }
    )
    window.setBackgroundDrawable(ScoutSystemColors.windowBackground(dark).toDrawable())
}
