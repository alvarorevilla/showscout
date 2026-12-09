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
        // The system redraws the texts when the language is applied; nothing to show before.
        is SettingsEvent.ToggleLanguage -> {
            viewModelScope.launch { toggleLanguage(event.shown) }
            Unit
        }

        // Shown at once (the reducer), stored after: the screen does not wait for the disk write.
        is SettingsEvent.ToggleTheme -> {
            dispatch(event)
            viewModelScope.launch { toggleTheme(event.shownDark) }
            Unit
        }

        is SettingsEvent.Loaded -> dispatch(event)
    }

    override fun reduce(state: SettingsState, event: SettingsEvent): SettingsState = when (event) {
        is SettingsEvent.Loaded -> state.copy(settings = event.settings)

        is SettingsEvent.ToggleTheme -> state.copy(
            settings = state.settings?.copy(darkTheme = !event.shownDark)
        )

        is SettingsEvent.ToggleLanguage -> state
    }
}
