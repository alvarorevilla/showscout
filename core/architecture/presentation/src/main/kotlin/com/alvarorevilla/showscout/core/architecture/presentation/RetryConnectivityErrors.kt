package com.alvarorevilla.showscout.core.architecture.presentation

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.common.network.ContentStatus
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.core.common.network.retryWhenOnline
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * The automatic retry of every screen, for `BaseMviViewModel.whileObserved`: an error a
 * reconnection can fix ([DataError.isConnectivity], the domain's rule) is retried once per
 * reconnection, through the same path as the Retry button: at the reconnection if it is on screen
 * then, or when it is the outcome of the load in flight across the reconnection. Any other outcome
 * of that load, or another load started before it, drops the retry, so an error that happens later
 * while online is never repeated.
 *
 * [visibleContent] is what the screen shows, as a stream with the current value first, so an
 * error already replaced by new content is never retried and one that lands later is seen;
 * [errorOf] and [loadInFlight] read it. *Rejected:* each ViewModel wiring `retryWhenOnline` with
 * its own copy of the rule; the visible error alone, which could not tell a load in flight (whose
 * outcome may use the retry) from settled content (which drops it); a separate `isLoading` and load
 * key, one more parameter for what one nullable identity already says.
 *
 * @param isReturning `whileObserved`'s `isReturning`: a connectivity error on screen when the user
 *   comes back online is retried once (a reconnection while nobody observed may have been missed).
 * @param errorOf the error [visibleContent] shows, or `null`.
 * @param loadInFlight the identity of the load in flight in [visibleContent], or `null` if none
 *   loads. It needs a stable `equals` (a string, `Unit`): search passes its query, so a reload of
 *   the same text keeps the retry; detail passes a constant, since a load there is never replaced
 *   by another one while it runs.
 * @param onConnectivityChanged every value of [NetworkMonitor.isOnline] while observed, current
 *   first, for the screen state: the note that a network error retries by itself is true only
 *   while offline, since only a reconnection retries it. Its own subscription, apart from the
 *   retry's: a repeated value only repeats a state, it never retries. *Rejected:* the note for
 *   every network error, which promised a retry that never came for a connection that failed
 *   while the device reported online.
 */
suspend fun <C> NetworkMonitor.retryConnectivityErrors(
    isReturning: Boolean,
    visibleContent: Flow<C>,
    errorOf: (C) -> DataError?,
    loadInFlight: (C) -> Any?,
    onConnectivityChanged: (isOnline: Boolean) -> Unit,
    retry: () -> Unit
) = coroutineScope {
    launch { isOnline.collect(onConnectivityChanged) }
    retryWhenOnline(
        isReturning = isReturning,
        content = visibleContent.map { content ->
            val load = loadInFlight(content)
            when {
                errorOf(content)?.isConnectivity == true -> ContentStatus.WaitingForNetwork
                load != null -> ContentStatus.Loading(load)
                else -> ContentStatus.Settled
            }
        },
        retry = retry
    )
}
