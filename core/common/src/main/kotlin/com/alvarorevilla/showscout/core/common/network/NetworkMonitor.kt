package com.alvarorevilla.showscout.core.common.network

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.withIndex

/**
 * Device connectivity as a stream. ViewModels use it to retry automatically after a network
 * failure. Same shape as Now in Android's `NetworkMonitor`; pure Kotlin so presentation can depend
 * on it without Android networking classes. Android implementation: `:core:network`.
 */
interface NetworkMonitor {
    /**
     * `true` while the device has a validated internet connection: the current state first, then
     * only changes (never the same value twice in a row).
     */
    val isOnline: Flow<Boolean>
}

/**
 * Automatic retry while a screen is observed, whenever [shouldRetry] says the visible error waits
 * for the network:
 * - on every reconnection (a change to online after the first value);
 * - immediately, once, when the user is [returning] to the screen and the first value is online: a
 *   reconnection that happened while nobody observed the screen was missed.
 *
 * Not on the first observation: the first value is the current state, not a reconnection, and an
 * error that happened while online must not be repeated just because the screen appeared.
 *
 * One subscription: index 0 is the current state, every later value a change. *Rejected:* reading
 * the current state with `first()` and then subscribing again for the reconnections; on a shared
 * monitor the second subscription could land while sharing was stopping, get the replayed value
 * and then a fresh seed, and that seed looked like a reconnection (a second retry).
 */
suspend fun NetworkMonitor.retryWhenOnline(
    returning: Boolean,
    shouldRetry: () -> Boolean,
    retry: () -> Unit
) = isOnline.withIndex().collect { (index, online) ->
    // The first value is the current state: only a screen the user returns to catches up on it.
    val due = index > 0 || returning
    if (online && due && shouldRetry()) retry()
}
