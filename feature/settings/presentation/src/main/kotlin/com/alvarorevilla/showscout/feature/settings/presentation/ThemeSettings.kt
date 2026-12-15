package com.alvarorevilla.showscout.feature.settings.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import kotlinx.coroutines.flow.StateFlow

/**
 * The one entry point of settings for `:app`: the settings the app shows and the theme switch.
 * The ViewModel, its state, events and results stay internal, so the app cannot send a result or
 * read the pending choice. *Rejected:* a public ViewModel, which made its state, event and result
 * types public too (they are its supertype's arguments).
 */
public class ThemeSettings internal constructor(private val viewModel: SettingsViewModel) {

    /**
     * What the app shows: the stored settings with a pending choice on top, `null` until read.
     * Collecting it starts reading the store.
     */
    public val settings: StateFlow<AppSettings?> get() = viewModel.settings

    /**
     * The theme switch for the search screen's top bar; [darkTheme] is the theme on screen. It
     * draws the internal top-level `ThemeSwitch` with this ViewModel's events: one name for one
     * switch. The call names its package, so it can only reach the top-level function, never this
     * member. *Rejected:* the bare name, which reaches the internal one only through overload
     * resolution on the `onEvent` argument; a second name for the internal switch.
     */
    @Composable
    public fun ThemeSwitch(darkTheme: Boolean, modifier: Modifier = Modifier) {
        com.alvarorevilla.showscout.feature.settings.presentation.ThemeSwitch(
            darkTheme = darkTheme,
            onEvent = viewModel::onEvent,
            modifier = modifier
        )
    }

    public companion object {
        /**
         * The settings of [owner] (the activity), created on first use with its Hilt ViewModel
         * factory, so they survive rotation.
         */
        public fun of(owner: ViewModelStoreOwner): Lazy<ThemeSettings> = lazy {
            ThemeSettings(ViewModelProvider(owner)[SettingsViewModel::class.java])
        }
    }
}
