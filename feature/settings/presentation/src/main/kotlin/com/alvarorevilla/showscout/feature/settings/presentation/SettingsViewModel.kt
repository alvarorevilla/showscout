package com.alvarorevilla.showscout.feature.settings.presentation

import androidx.lifecycle.viewModelScope
import com.alvarorevilla.showscout.core.architecture.presentation.BaseMviViewModel
import com.alvarorevilla.showscout.feature.settings.domain.usecase.ObserveSettingsUseCase
import com.alvarorevilla.showscout.feature.settings.domain.usecase.ToggleLanguageUseCase
import com.alvarorevilla.showscout.feature.settings.domain.usecase.ToggleThemeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * The app's language and theme. Read by `MainActivity` (the theme of the whole app, splash until
 * read) and by [SettingsActions] (the switches).
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val observeSettings: ObserveSettingsUseCase,
    private val toggleLanguage: ToggleLanguageUseCase,
    private val toggleTheme: ToggleThemeUseCase
) : BaseMviViewModel<SettingsState, SettingsEvent, SettingsEffect>(SettingsState()) {

    override fun onInitialize() {
        viewModelScope.launch {
            observeSettings(Unit).onEach { dispatch(SettingsEvent.Loaded(it)) }.launchIn(this)
        }
    }

    override fun onEvent(event: SettingsEvent) = when (event) {
        // Ignored until the settings are read: there is nothing to switch from yet.
        SettingsEvent.ToggleLanguage -> currentState.settings?.let { settings ->
            viewModelScope.launch { toggleLanguage(settings.language) }
            Unit
        } ?: Unit

        is SettingsEvent.ToggleTheme -> {
            viewModelScope.launch { toggleTheme(event.shownDark) }
            Unit
        }

        is SettingsEvent.Loaded -> dispatch(event)
    }

    override fun reduce(state: SettingsState, event: SettingsEvent): SettingsState = when (event) {
        is SettingsEvent.Loaded -> state.copy(settings = event.settings)
        SettingsEvent.ToggleLanguage, is SettingsEvent.ToggleTheme -> state
    }
}
