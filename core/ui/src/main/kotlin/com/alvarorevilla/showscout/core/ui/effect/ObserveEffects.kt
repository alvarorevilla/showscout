package com.alvarorevilla.showscout.core.ui.effect

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Collects a ViewModel's one-off [effects] in the route, only while the screen is at least
 * STARTED: an effect is never handled in the background (navigating from a stopped screen) and,
 * being kept in the ViewModel's channel until then, never lost.
 *
 * `Dispatchers.Main.immediate`: an effect taken from the channel is handled in the same frame,
 * before a STOP could cancel the collector mid-delivery. The one documented exception to the
 * injected-dispatchers rule: this is UI code bound to the main thread, not a testable data path.
 *
 * Contracts: [effects] must be one stable, non-replaying flow (the ViewModel's `effect`, a
 * `receiveAsFlow()` of its channel); a replaying `SharedFlow` would deliver again after every
 * restart. A suspending [onEffect] (e.g. showing a snackbar) is cancelled if the screen stops
 * while it runs.
 */
@Composable
fun <F> ObserveEffects(effects: Flow<F>, onEffect: suspend (F) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnEffect by rememberUpdatedState(onEffect)
    LaunchedEffect(effects, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            withContext(Dispatchers.Main.immediate) {
                effects.collect { currentOnEffect(it) }
            }
        }
    }
}
