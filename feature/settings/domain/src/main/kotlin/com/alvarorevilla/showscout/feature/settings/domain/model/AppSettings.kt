package com.alvarorevilla.showscout.feature.settings.domain.model

/** The app's preferences. [themeMode] is [ThemeMode.System] until the user picks a theme. */
data class AppSettings(val themeMode: ThemeMode) {
    /** The theme to show, decided by [themeMode] ([ThemeMode.isDark]). */
    fun isDark(systemDark: Boolean): Boolean = themeMode.isDark(systemDark)
}
