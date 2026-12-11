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

    /** Taps counted so far; only the last tap's write may end the shown choice. */
    private var taps = 0

    override fun onEvent(event: SettingsEvent) {
        when (event) {
            // Shown at once (the reducer), stored after: the screen does not wait for the disk
            // write. Writes run in order in the store; the reducer knows which one was the last.
            is SettingsEvent.SetDarkTheme -> {
                val tap = ++taps
                dispatch(SettingsResult.DarkThemeChosen(event.dark, tap))
                viewModelScope.launch {
                    setDarkTheme(event.dark)
                    dispatch(SettingsResult.WriteDone(tap))
                }
            }
        }
    }

    override fun reduce(state: SettingsState, result: SettingsResult): SettingsState =
        when (result) {
            is SettingsResult.Loaded -> state.copy(stored = result.settings).settled()

            is SettingsResult.DarkThemeChosen ->
                state.copy(chosenDark = result.dark, latestTap = result.tap)

            is SettingsResult.WriteDone ->
                state.copy(writtenTap = maxOf(state.writtenTap, result.tap)).settled()
        }

    /**
     * The choice stops being shown over the store only once the last tap's write has returned and
     * the store holds it; an earlier write landing in between, or a failed one, keeps it.
     */
    private fun SettingsState.settled(): SettingsState {
        val confirmed = writtenTap == latestTap && stored?.darkTheme == chosenDark
        return if (chosenDark != null && confirmed) copy(chosenDark = null) else this
    }
}
