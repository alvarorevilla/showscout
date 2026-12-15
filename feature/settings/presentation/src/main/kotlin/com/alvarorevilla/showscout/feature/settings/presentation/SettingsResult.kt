package com.alvarorevilla.showscout.feature.settings.presentation

import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.model.ThemeMode

/**
 * What changes the settings state, dispatched only by `SettingsViewModel` and read only by its
 * reducer. Public because the ViewModel is (`MainActivity` reads it), and its state already holds
 * the domain [AppSettings]; the UI still cannot send a result: `onEvent` takes a [SettingsEvent].
 */
sealed interface SettingsResult {
    /** New settings from the repository. */
    data class Loaded(val settings: AppSettings) : SettingsResult

    /** The mode the user chose with tap number [tap], shown before the disk write ends. */
    data class ThemeModeChosen(val mode: ThemeMode, val tap: Int) : SettingsResult

    /** The write of tap number [tap] returned (stored, or failed and logged by the store). */
    data class WriteDone(val tap: Int) : SettingsResult
}
