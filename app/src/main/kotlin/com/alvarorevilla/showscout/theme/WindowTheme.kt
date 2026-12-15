package com.alvarorevilla.showscout.theme

import android.app.UiModeManager
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.getSystemService
import androidx.core.graphics.drawable.toDrawable
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutSystemColors
import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.model.ThemeMode

/**
 * Applies the app's theme to what Android draws outside Compose: the activity's day/night mode, the
 * system bars and the window background. The app's theme can differ from the system's, and without
 * this the bars would show dark icons on graphite or a light navigation bar on a dark app.
 */
internal class WindowTheme(private val activity: AppCompatActivity) {

    /** Safe to call again after something restyles the window. */
    fun applyTo(settings: AppSettings) {
        applyNightModes(settings.themeMode)
        val dark = settings.isDark(systemDark = isSystemDark())
        applySystemBars(dark)
        activity.window.setBackgroundDrawable(ScoutSystemColors.windowBackground(dark).toDrawable())
    }

    /**
     * The activity's own day/night mode: Android and AppCompat then agree with the app on the
     * theme, so restyling the window (on a language change, for instance) never brings the other
     * one back. On Android 12+ the system also keeps the app's own mode, so the next splash (drawn
     * before the app runs) already uses it; before 12 the splash follows the system.
     */
    private fun applyNightModes(mode: ThemeMode) {
        activity.delegate.localNightMode = appCompatNightMode(mode)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Absent only on unusual builds: the splash then follows the system, nothing breaks.
            activity.getSystemService<UiModeManager>()
                ?.setApplicationNightMode(systemNightMode(mode))
        }
    }

    /** Transparent status bar and the theme's navigation scrim, icons readable on [dark]. */
    private fun applySystemBars(dark: Boolean) {
        activity.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
            navigationBarStyle = SystemBarStyle.auto(
                ScoutSystemColors.navigationBarScrim(dark = false),
                ScoutSystemColors.navigationBarScrim(dark = true)
            ) { dark }
        )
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
