package com.alvarorevilla.showscout.feature.settings.presentation

import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings

/** User taps on the theme switch, and the settings read from the repository. */
sealed interface SettingsEvent {
    /** The theme icon: show and store [dark] (the opposite of what was shown). */
    data class SetDarkTheme(val dark: Boolean) : SettingsEvent

    /** Internal: new settings from the repository. */
    data class Loaded(val settings: AppSettings) : SettingsEvent
}
