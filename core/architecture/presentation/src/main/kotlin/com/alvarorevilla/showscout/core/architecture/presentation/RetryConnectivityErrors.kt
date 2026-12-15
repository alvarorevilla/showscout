package com.alvarorevilla.showscout.core.architecture.presentation

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.core.common.network.retryWhenOnline
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The automatic retry of every screen, for `BaseMviViewModel.whileObserved`: an error a
 * reconnection can fix ([DataError.isConnectivity], the domain's rule) is retried once per
 * reconnection, through the same path as the Retry button: at the reconnection if it is on screen
 * then, else when it lands while still online (its request was in flight across the
 * reconnection). [visibleError] is the error the screen shows, or `null`, as a stream with the
 * current value first, so an error already replaced by new content is never retried and one that
 * lands later is seen. *Rejected:* each ViewModel wiring `retryWhenOnline` with its own copy of the
 * rule.
 *
 * @param returning `whileObserved`'s `isReturning`: a reconnection missed while nobody observed
 *   the screen is caught up once.
 */
suspend fun NetworkMonitor.retryConnectivityErrors(
    returning: Boolean,
    visibleError: Flow<DataError?>,
    retry: () -> Unit
) = retryWhenOnline(
    returning = returning,
    waitsForNetwork = visibleError.map { error -> error?.isConnectivity == true },
    retry = retry
)
