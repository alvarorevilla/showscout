package com.alvarorevilla.showscout.theme

import android.app.UiModeManager
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.graphics.drawable.toDrawable
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutSystemColors
import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.model.ThemeMode

/**
 * Applies the app's theme to what Android draws outside Compose: the activity's day/night mode, the
 * system bars and the window background. The app's theme can differ from the system's, and without
 * this the bars showed dark icons on graphite or a light navigation bar on a dark app.
 */
internal class WindowTheme(private val activity: AppCompatActivity) {

    /** Safe to call again after something restyles the window. */
    fun apply(settings: AppSettings) {
        // The activity's own day/night mode: Android and AppCompat then agree with the app on the
        // theme, so restyling the window (on a language change, for instance) never brings the
        // other one back.
        activity.delegate.localNightMode = appCompatNightMode(settings.themeMode)
        // Android 12+: the system keeps the app's own mode, so the next splash (drawn before the
        // app runs) already uses the theme chosen here. Before 12 the splash follows the system.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            activity.getSystemService(UiModeManager::class.java)
                .setApplicationNightMode(systemNightMode(settings.themeMode))
        }
        val dark = settings.isDark(systemDark = isSystemDark())
        activity.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
            navigationBarStyle = SystemBarStyle.auto(
                ScoutSystemColors.navigationBarScrim(dark = false),
                ScoutSystemColors.navigationBarScrim(dark = true)
            ) { dark }
        )
        activity.window.setBackgroundDrawable(ScoutSystemColors.windowBackground(dark).toDrawable())
    }

    private fun isSystemDark() =
        activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
}

/** The activity's AppCompat night mode for [mode]; System follows the system. */
internal fun appCompatNightMode(mode: ThemeMode): Int = when (mode) {
    ThemeMode.Dark -> AppCompatDelegate.MODE_NIGHT_YES
    ThemeMode.Light -> AppCompatDelegate.MODE_NIGHT_NO
    ThemeMode.System -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
}

/** The night mode given to the system (Android 12+, read by the splash); System follows it. */
internal fun systemNightMode(mode: ThemeMode): Int = when (mode) {
    ThemeMode.Dark -> UiModeManager.MODE_NIGHT_YES
    ThemeMode.Light -> UiModeManager.MODE_NIGHT_NO
    ThemeMode.System -> UiModeManager.MODE_NIGHT_AUTO
}
