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
 * Automatic retry while a screen is observed: at most one [retry] per reconnection, for content
 * waiting for the network then or for the outcome of the load in flight across it. A return to the
 * screen ([isReturning]) retries only content already waiting; the first value is the current
 * state, never a reconnection. See decision "Back-online retry".
 *
 * @param content what the visible content means for the retry, current value first.
 */
suspend fun NetworkMonitor.retryWhenOnline(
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
