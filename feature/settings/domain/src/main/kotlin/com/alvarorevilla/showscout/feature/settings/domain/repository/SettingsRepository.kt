package com.alvarorevilla.showscout.feature.settings.domain.repository

import com.alvarorevilla.showscout.feature.settings.domain.model.AppLanguage
import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow

/** Port of the settings feature, implemented by the data layer (`SettingsRepositoryImpl`). */
interface SettingsRepository {
    /** The current settings, then every change. */
    val settings: Flow<AppSettings>

    /** Shows the app in [language] from now on, also after a restart. */
    suspend fun setLanguage(language: AppLanguage)

    /** Stores the theme, so it no longer follows the system. */
    suspend fun setDarkTheme(dark: Boolean)
}
