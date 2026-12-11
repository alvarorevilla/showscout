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
) : BaseMviViewModel<SettingsState, SettingsEvent, SettingsResult, SettingsEffect>(
    SettingsState()
) {

    override fun onInitialize() {
        viewModelScope.launch {
            observeSettings().collect { dispatch(SettingsResult.Loaded(it)) }
        }
    }

    override fun onEvent(event: SettingsEvent) {
        when (event) {
            // Shown at once (the reducer), stored after: the screen does not wait for the disk
            // write.
            is SettingsEvent.SetDarkTheme -> {
                dispatch(SettingsResult.DarkThemeChosen(event.dark))
                viewModelScope.launch { setDarkTheme(event.dark) }
            }
        }
    }

    override fun reduce(state: SettingsState, result: SettingsResult): SettingsState =
        when (result) {
            // While a choice waits for the store, the store's value is shown with that choice: an
            // earlier write landing in between would flash the previous theme. A write that fails
            // never confirms, so the choice stays for the session (decision "Preference errors").
            is SettingsResult.Loaded -> when (state.pendingDark) {
                null -> state.copy(settings = result.settings)

                result.settings.darkTheme ->
                    state.copy(settings = result.settings, pendingDark = null)

                else ->
                    state.copy(settings = result.settings.copy(darkTheme = state.pendingDark))
            }

            is SettingsResult.DarkThemeChosen -> state.copy(
                settings = state.settings?.copy(darkTheme = result.dark),
                pendingDark = result.dark
            )
        }
}
