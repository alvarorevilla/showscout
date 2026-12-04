package com.alvarorevilla.showscout.feature.settings.domain.testing

import com.alvarorevilla.showscout.feature.settings.domain.model.AppLanguage
import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** In-memory [SettingsRepository]: what is set is what [settings] emits next. */
class FakeSettingsRepository(
    initial: AppSettings = AppSettings(AppLanguage.English, darkTheme = null)
) : SettingsRepository {
    private val state = MutableStateFlow(initial)

    override val settings: StateFlow<AppSettings> = state

    override suspend fun setLanguage(language: AppLanguage) = state.update {
        it.copy(language = language)
    }

    override suspend fun setDarkTheme(dark: Boolean) = state.update { it.copy(darkTheme = dark) }
}
