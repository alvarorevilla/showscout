package com.alvarorevilla.showscout.feature.settings.presentation

/** What the user does with the theme switch: the only input the UI can send. */
sealed interface SettingsEvent {
    /** The theme icon: show and store [dark] (the opposite of what was shown). */
    data class SetDarkTheme(val dark: Boolean) : SettingsEvent
}
