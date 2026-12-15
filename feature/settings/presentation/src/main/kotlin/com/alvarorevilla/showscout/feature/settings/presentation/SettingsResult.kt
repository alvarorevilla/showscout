package com.alvarorevilla.showscout.feature.settings.presentation

import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.model.ThemeMode

/**
 * What changes the settings state, dispatched only by `SettingsViewModel` and read only by its
 * reducer. Apart from [SettingsEvent], so the switch cannot send one.
 */
internal sealed interface SettingsResult {
    /** New settings from the repository. */
    data class Loaded(val settings: AppSettings) : SettingsResult

    /** The mode the user chose with tap number [tap], shown before the disk write ends. */
    data class ThemeModeChosen(val mode: ThemeMode, val tap: Int) : SettingsResult

    /** The write of tap number [tap] returned (stored, or failed and logged by the store). */
    data class WriteDone(val tap: Int) : SettingsResult
}
