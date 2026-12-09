package com.alvarorevilla.showscout.feature.settings.domain.model

/**
 * The app's preferences. [darkTheme] is `null` until the user picks one: the app then follows the
 * system setting. The language is not here: the app follows the phone's.
 */
data class AppSettings(val darkTheme: Boolean?) {
    /** The theme to show: the stored one, else the system's. The single place this rule lives. */
    fun isDark(systemDark: Boolean): Boolean = darkTheme ?: systemDark
}
