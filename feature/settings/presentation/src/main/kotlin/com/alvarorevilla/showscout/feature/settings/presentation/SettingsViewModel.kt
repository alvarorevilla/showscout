package com.alvarorevilla.showscout.feature.settings.presentation

import androidx.lifecycle.viewModelScope
import com.alvarorevilla.showscout.core.architecture.presentation.BaseMviViewModel
import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.usecase.ObserveSettingsUseCase
import com.alvarorevilla.showscout.feature.settings.domain.usecase.SetThemeModeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * The app's theme, reached through [ThemeSettings]: `MainActivity` applies it to the whole app
 * (splash until read) and shows [ThemeSwitch]. No effects (`Nothing`): the
 * app redraws with the new theme.
 */
@HiltViewModel
internal class SettingsViewModel @Inject constructor(
    private val observeSettings: ObserveSettingsUseCase,
    private val setThemeMode: SetThemeModeUseCase
) : BaseMviViewModel<SettingsState, SettingsEvent, SettingsResult, Nothing>(SettingsState()) {

    /**
     * What the app shows ([SettingsState.settings]), kept while observed like [state], so it
     * survives a rotation without a new read.
     */
    val settings: StateFlow<AppSettings?> = state
        .map { it.settings }
        .stateWhileObserved(initialValue = null)

    /** Taps counted so far; only the last tap's write may end the shown choice. */
    private var taps = 0

    override fun onInitialize() {
        viewModelScope.launch {
            observeSettings().collect { dispatch(SettingsResult.Loaded(it)) }
        }
    }

    override fun onEvent(event: SettingsEvent) {
        when (event) {
            // Shown at once (the reducer), stored after: the screen does not wait for the disk
            // write. Writes run in order in the store; the reducer knows which one was the last.
            is SettingsEvent.SetThemeMode -> {
                val tap = ++taps
                dispatch(SettingsResult.ThemeModeChosen(event.mode, tap))
                viewModelScope.launch {
                    setThemeMode(event.mode)
                    dispatch(SettingsResult.WriteDone(tap))
                }
            }
        }
    }

    override fun reduce(state: SettingsState, result: SettingsResult): SettingsState =
        when (result) {
            is SettingsResult.Loaded -> state.copy(stored = result.settings).settled()

            is SettingsResult.ThemeModeChosen ->
                state.copy(chosenMode = result.mode, latestTap = result.tap)

            is SettingsResult.WriteDone ->
                state.copy(writtenTap = maxOf(state.writtenTap, result.tap)).settled()
        }

    /**
     * The choice stops being shown over the store only once the last tap's write has returned and
     * the store holds it; an earlier write landing in between, or a failed one, keeps it.
     */
    private fun SettingsState.settled(): SettingsState {
        val confirmed = writtenTap == latestTap && stored?.themeMode == chosenMode
        return if (chosenMode != null && confirmed) copy(chosenMode = null) else this
    }
}
