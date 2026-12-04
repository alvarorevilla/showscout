package com.alvarorevilla.showscout.feature.settings.domain.model

/**
 * The app's preferences. [darkTheme] is `null` until the user picks one: the app then follows the
 * system setting.
 */
data class AppSettings(val language: AppLanguage, val darkTheme: Boolean?)
