package com.alvarorevilla.showscout.core.architecture.presentation

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.core.common.network.retryWhenOnline

/**
 * The automatic retry of every screen, for `BaseMviViewModel.whileObserved`: back online after an
 * error a reconnection can fix ([DataError.isConnectivity], the domain's rule), [retry] once,
 * through the same path as the Retry button. [visibleError] is the error the screen shows now, or
 * `null`; it is read at each reconnection, so an error already replaced by new content is never
 * retried. *Rejected:* each ViewModel wiring `retryWhenOnline` with its own copy of the rule.
 *
 * @param returning `whileObserved`'s `isReturning`: a reconnection missed while nobody observed
 *   the screen is caught up once.
 */
suspend fun NetworkMonitor.retryConnectivityErrors(
    returning: Boolean,
    visibleError: () -> DataError?,
    retry: () -> Unit
) = retryWhenOnline(
    returning = returning,
    shouldRetry = { visibleError()?.isConnectivity == true },
    retry = retry
)
