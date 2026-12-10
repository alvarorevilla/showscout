package com.alvarorevilla.showscout.feature.settings.presentation

import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings

/**
 * What changes the settings state, dispatched only by `SettingsViewModel` and read only by its
 * reducer. Public because the ViewModel is (`MainActivity` reads it), and its state already holds
 * the domain [AppSettings]; the UI still cannot send a result: `onEvent` takes a [SettingsEvent].
 */
sealed interface SettingsResult {
    /** New settings from the repository. */
    data class Loaded(val settings: AppSettings) : SettingsResult

    /** The theme the user chose, shown before the disk write ends. */
    data class DarkThemeChosen(val dark: Boolean) : SettingsResult
}
