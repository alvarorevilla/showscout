package com.alvarorevilla.showscout.core.common.network

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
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
 * Automatic retry while a screen is observed. Each reconnection allows one [retry]:
 * - a reconnection is a change to online after the first value, or, when the user is [returning]
 *   to the screen, a first value online (a reconnection while nobody observed was missed);
 * - the retry runs at once if the visible content [waitsForNetwork] then, else when such content
 *   shows while still online: a request in flight across the reconnection that fails afterwards
 *   with a connectivity error is retried, since no later reconnection may come to retry it;
 * - going offline drops an unused retry: the coming reconnection brings a new one.
 *
 * Not on the first observation: the first value is the current state, not a reconnection, and an
 * error that happened while online must not be repeated just because the screen appeared. At most
 * one retry per reconnection: a retry that fails the same way while online waits for the next
 * reconnection, so a network error under a connection that looks online never loops.
 *
 * One subscription: index 0 is the current state, every later index a change, also when two
 * values reach `combine` at once and only the last is seen. *Rejected:* reading the current state
 * with `first()` and then subscribing again for the reconnections (on a shared monitor the second
 * subscription could land while sharing was stopping, and a restarted upstream's seed looked like
 * a reconnection: a second retry); reading the visible content only at each reconnection (an error
 * landing just after it was never retried, though the screen promised to try again).
 *
 * @param waitsForNetwork whether the visible content waits for the network, current value first.
 */
suspend fun NetworkMonitor.retryWhenOnline(
    returning: Boolean,
    waitsForNetwork: Flow<Boolean>,
    retry: () -> Unit
) {
    var seenIndex = NOT_SEEN
    var retryAllowed = false
    combine(isOnline.withIndex(), waitsForNetwork) { connection, waits -> connection to waits }
        .collect { (connection, waits) ->
            val (index, online) = connection
            val reconnected = index != seenIndex && online && (index > 0 || returning)
            seenIndex = index
            if (reconnected) retryAllowed = true
            if (!online) retryAllowed = false
            if (retryAllowed && waits) {
                retryAllowed = false
                retry()
            }
        }
}

/** No value of `isOnline` seen yet. */
private const val NOT_SEEN = -1
