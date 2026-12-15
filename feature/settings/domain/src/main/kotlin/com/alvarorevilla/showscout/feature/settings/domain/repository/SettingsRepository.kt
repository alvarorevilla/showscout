package com.alvarorevilla.showscout.feature.settings.domain.repository

import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/** Port of the settings feature, implemented by the data layer (`SettingsRepositoryImpl`). */
public interface SettingsRepository {
    /** The current settings, then every change. */
    public val settings: Flow<AppSettings>

    /** Stores the theme mode; Light or Dark no longer follows the system. */
    public suspend fun setThemeMode(mode: ThemeMode)
}
