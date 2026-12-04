package com.alvarorevilla.showscout.feature.settings.data.repository

import com.alvarorevilla.showscout.feature.settings.data.source.AppCompatLanguageSource
import com.alvarorevilla.showscout.feature.settings.data.source.DataStoreThemeSource
import com.alvarorevilla.showscout.feature.settings.domain.model.AppLanguage
import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** [SettingsRepository] over its two sources: the system's per-app language and the stored theme. */
internal class SettingsRepositoryImpl @Inject constructor(
    private val languageSource: AppCompatLanguageSource,
    private val themeSource: DataStoreThemeSource
) : SettingsRepository {

    override val settings: Flow<AppSettings> =
        combine(languageSource.language, themeSource.darkTheme, ::AppSettings)

    override suspend fun setLanguage(language: AppLanguage) = languageSource.setLanguage(language)

    override suspend fun setDarkTheme(dark: Boolean) = themeSource.setDarkTheme(dark)
}
