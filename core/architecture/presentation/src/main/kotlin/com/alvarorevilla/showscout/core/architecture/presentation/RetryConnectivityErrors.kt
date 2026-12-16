package com.alvarorevilla.showscout.core.architecture.presentation

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.common.network.ContentStatus
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.core.common.network.retryWhenOnline
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Every screen's automatic retry, run from `whileObserved`: [retry] for an error a reconnection can
 * fix. [loadInFlight] needs a stable `equals`. See decision "Retry when online".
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
