package com.alvarorevilla.showscout.feature.settings.presentation

import androidx.lifecycle.viewModelScope
import com.alvarorevilla.showscout.core.architecture.presentation.BaseMviViewModel
import com.alvarorevilla.showscout.feature.settings.domain.usecase.ObserveSettingsUseCase
import com.alvarorevilla.showscout.feature.settings.domain.usecase.SetDarkThemeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/**
 * The app's theme. Read by `MainActivity`, which applies it to the whole app (splash until read)
 * and hands it to [SettingsActions], the theme switch.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val observeSettings: ObserveSettingsUseCase,
    private val setDarkTheme: SetDarkThemeUseCase
) : BaseMviViewModel<SettingsState, SettingsEvent, SettingsEffect>(SettingsState()) {

    override fun onInitialize() {
        viewModelScope.launch {
            observeSettings(Unit).collect { dispatch(SettingsEvent.Loaded(it)) }
        }
    }

    override fun onEvent(event: SettingsEvent) = when (event) {
        // Shown at once (the reducer), stored after: the screen does not wait for the disk write.
        is SettingsEvent.SetDarkTheme -> {
            dispatch(event)
            viewModelScope.launch { setDarkTheme(event.dark) }
            Unit
        }

        is SettingsEvent.Loaded -> dispatch(event)
    }

    override fun reduce(state: SettingsState, event: SettingsEvent): SettingsState = when (event) {
        is SettingsEvent.Loaded -> state.copy(settings = event.settings)

        is SettingsEvent.SetDarkTheme -> state.copy(
            settings = state.settings?.copy(darkTheme = event.dark)
        )
    }
}
