package com.alvarorevilla.showscout.core.common.network

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.withIndex

/**
 * Device connectivity as a stream. ViewModels use it to retry automatically after a network
 * failure. Same shape as Now in Android's `NetworkMonitor`; pure Kotlin so presentation can depend
 * on it without Android networking classes. Android implementation: `:core:network`.
 */
public interface NetworkMonitor {
    /**
     * `true` while the device has a validated internet connection: the current state first, then
     * only changes (never the same value twice in a row).
     */
    public val isOnline: Flow<Boolean>
}

/**
 * Automatic retry while a screen is observed: one [retry] per reconnection at most, for content a
 * reconnection can fix.
 * - A reconnection (a change to online after the first value) retries at once if the [content]
 *   is [ContentStatus.WaitingForNetwork]. If a load is in flight then ([ContentStatus.Loading]),
 *   the retry belongs to that exact load's outcome: the first content after it that is not that
 *   load uses it if it waits for the network, else drops it, so another load started before the
 *   outcome (a new search typed, a cleared field) drops it too.
 * - A return to the screen ([isReturning]) while online is caught up once, but only for content
 *   that already waits for the network: a reconnection nobody observed may have been missed. It
 *   never keeps a retry for later content.
 * - Going offline drops any retry: the coming reconnection brings a new one.
 *
 * Not on the first observation: the first value is the current state, not a reconnection, and an
 * error that happened while online must not be repeated just because the screen appeared or a
 * reconnection happened earlier. At most one retry per reconnection: a retry that fails the same
 * way while online waits for the next reconnection, so a network error under a connection that
 * looks online never loops. A Retry tapped just before a reconnection, while its error still shows
 * (the skeleton waits 150 ms), can start a second request: `LatestAttemptRunner.replace()` cancels
 * the first in the same call, so only one answer is delivered, and no retry is kept for later
 * since the content was an error, not a load, at the reconnection.
 *
 * One subscription: index 0 is the current state, every later index a change, also when two
 * values reach `combine` at once and only the last is seen. *Rejected:* reading the current state
 * with `first()` and then subscribing again for the reconnections (on a shared monitor the second
 * subscription could land while sharing was stopping, and a restarted upstream's seed looked like
 * a reconnection: a second retry); reading the visible content only at each reconnection (an error
 * of a request in flight across it, landing just after, was never retried, though the screen
 * promised to try again); a retry kept from a reconnection or a return until any error used it (an
 * error minutes later, while online, was repeated).
 *
 * @param content what the visible content means for the retry, current value first.
 */
public suspend fun NetworkMonitor.retryWhenOnline(
    isReturning: Boolean,
    content: Flow<ContentStatus>,
    retry: () -> Unit
) {
    var seenIndex = NOT_SEEN
    // The load in flight at the last reconnection, whose outcome may use its retry; null if none.
    var retryForLoad: ContentStatus.Loading? = null
    combine(isOnline.withIndex(), content) { connection, status -> connection to status }
        .collect { (connection, status) ->
            val (index, online) = connection
            if (index != seenIndex) {
                seenIndex = index
                // A new connection value: any retry kept for a load ends here (offline drops it).
                retryForLoad = null
                if (online && (index > 0 || isReturning)) {
                    if (status == ContentStatus.WaitingForNetwork) retry()
                    // Only a reconnection keeps a retry for the load in flight, never a return.
                    if (index > 0) retryForLoad = status as? ContentStatus.Loading
                }
            } else if (retryForLoad != null && status != retryForLoad) {
                // Its outcome, or another load: either way the kept retry ends here.
                retryForLoad = null
                if (status == ContentStatus.WaitingForNetwork) retry()
            }
        }
}

/** No value of `isOnline` seen yet. */
private const val NOT_SEEN = -1
