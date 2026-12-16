package com.alvarorevilla.showscout.core.architecture.presentation

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.common.network.ContentStatus
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.core.common.network.retryWhenOnline
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The automatic retry of every screen, for `BaseMviViewModel.whileObserved`: an error a
 * reconnection can fix ([DataError.isConnectivity], the domain's rule) is retried through the same
 * path as the Retry button, by [retryWhenOnline]'s rules. See decision "Retry when online".
 *
 * @param isReturning true when the user comes back to the screen (from `whileObserved`).
 * @param visibleContent what the screen shows, as a stream with the current value first.
 * @param errorOf the error [visibleContent] shows, or `null`.
 * @param loadInFlight the identity of the load in flight in [visibleContent], or `null` if none
 *   loads. It needs a stable `equals`: search passes its query, detail a constant.
 */
suspend fun <C> NetworkMonitor.retryConnectivityErrors(
    isReturning: Boolean,
    visibleContent: Flow<C>,
    errorOf: (C) -> DataError?,
    loadInFlight: (C) -> Any?,
    retry: () -> Unit
): Unit = retryWhenOnline(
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
