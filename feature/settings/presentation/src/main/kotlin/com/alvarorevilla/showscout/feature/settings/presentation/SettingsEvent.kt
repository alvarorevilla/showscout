package com.alvarorevilla.showscout.feature.settings.presentation

import com.alvarorevilla.showscout.feature.settings.domain.model.ThemeMode

/** What the user does with the theme switch: the only input the UI can send. */
internal sealed interface SettingsEvent {
    /** The theme icon: show and store [mode] (the opposite of the theme shown). */
    data class SetThemeMode(val mode: ThemeMode) : SettingsEvent
}
