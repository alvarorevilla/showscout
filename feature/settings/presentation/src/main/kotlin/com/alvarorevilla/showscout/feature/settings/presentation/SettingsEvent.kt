package com.alvarorevilla.showscout.feature.settings.presentation

import com.alvarorevilla.showscout.feature.settings.domain.model.AppLanguage
import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings

/** User taps on the switches, and the settings read from the repository. */
sealed interface SettingsEvent {
    /** The flag: switch from the language shown ([shown]) to the other one. */
    data class ToggleLanguage(val shown: AppLanguage) : SettingsEvent

    /** The theme icon: switch to the opposite of what is shown ([shownDark]). */
    data class ToggleTheme(val shownDark: Boolean) : SettingsEvent

    /** Internal: new settings from the repository. */
    data class Loaded(val settings: AppSettings) : SettingsEvent
}
