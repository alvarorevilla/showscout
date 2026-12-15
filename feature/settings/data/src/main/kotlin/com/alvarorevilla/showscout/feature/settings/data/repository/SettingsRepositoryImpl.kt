package com.alvarorevilla.showscout.feature.settings.data.repository

import com.alvarorevilla.showscout.core.architecture.data.repository.BaseRepository
import com.alvarorevilla.showscout.feature.settings.data.source.DataStoreThemeSource
import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.model.ThemeMode
import com.alvarorevilla.showscout.feature.settings.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * [SettingsRepository] over the stored theme. It extends [BaseRepository] like every repository,
 * so a policy added to the base reaches it too; it reads no cache first, since DataStore already
 * keeps the value in memory. *Rejected:* an exception to the rule for settings (one more case to
 * remember, and the base would no longer describe every repository).
 */
internal class SettingsRepositoryImpl @Inject constructor(
    private val themeSource: DataStoreThemeSource
) : BaseRepository(),
    SettingsRepository {

    override val settings: Flow<AppSettings> = themeSource.themeMode.map(::AppSettings)

    override suspend fun setThemeMode(mode: ThemeMode) = themeSource.setThemeMode(mode)
}
