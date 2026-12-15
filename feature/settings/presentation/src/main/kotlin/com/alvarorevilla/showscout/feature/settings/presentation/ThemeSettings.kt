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
class ThemeSettings internal constructor(private val viewModel: SettingsViewModel) {

    /**
     * What the app shows: the stored settings with a pending choice on top, `null` until read.
     * Collecting it starts reading the store.
     */
    val settings: StateFlow<AppSettings?> get() = viewModel.settings

    /**
     * The theme switch for the search screen's top bar; [darkTheme] is the theme on screen. It
     * draws the internal `ThemeSwitch` with this ViewModel's events: one name for one switch, and
     * the named `onEvent` argument, which this function does not take, picks the internal one.
     */
    @Composable
    fun ThemeSwitch(darkTheme: Boolean, modifier: Modifier = Modifier) {
        ThemeSwitch(darkTheme = darkTheme, onEvent = viewModel::onEvent, modifier = modifier)
    }

    companion object {
        /**
         * The settings of [owner] (the activity), created on first use with its Hilt ViewModel
         * factory, so they survive rotation.
         */
        fun of(owner: ViewModelStoreOwner): Lazy<ThemeSettings> = lazy {
            ThemeSettings(ViewModelProvider(owner)[SettingsViewModel::class.java])
        }
    }
}
