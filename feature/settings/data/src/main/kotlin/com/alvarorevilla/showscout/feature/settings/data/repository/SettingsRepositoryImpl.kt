package com.alvarorevilla.showscout.feature.settings.data.repository

import com.alvarorevilla.showscout.feature.settings.data.source.DataStoreThemeSource
import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.model.ThemeMode
import com.alvarorevilla.showscout.feature.settings.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * [SettingsRepository] over the stored theme. It implements its port only: `BaseRepository`'s one
 * policy, `cacheFirst`, reads a cache before a source and returns an `Outcome`, and settings has
 * neither (DataStore keeps the value in memory; preference errors are logged, decision "Preference
 * errors"). *Rejected:* extending `BaseRepository` anyway (a parent that changes nothing, and a
 * dependency on `:core:architecture:data` for it).
 */
internal class SettingsRepositoryImpl @Inject constructor(
    private val themeSource: DataStoreThemeSource
) : SettingsRepository {

    override val settings: Flow<AppSettings> = themeSource.themeMode.map(::AppSettings)

    override suspend fun setThemeMode(mode: ThemeMode) = themeSource.setThemeMode(mode)
}
