package com.alvarorevilla.showscout.feature.settings.data.repository

import com.alvarorevilla.showscout.feature.settings.data.source.DataStoreThemeSource
import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.model.ThemeMode
import com.alvarorevilla.showscout.feature.settings.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** [SettingsRepository] over the stored theme. */
internal class SettingsRepositoryImpl @Inject constructor(
    private val themeSource: DataStoreThemeSource
) : SettingsRepository {

    override val settings: Flow<AppSettings> = themeSource.themeMode.map(::AppSettings)

    override suspend fun setThemeMode(mode: ThemeMode) = themeSource.setThemeMode(mode)
}
