package com.alvarorevilla.showscout.feature.shows.presentation.detail

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.feature.shows.domain.model.Show

/** Everything that can happen on the detail screen; handled by exhaustive `when`. */
sealed interface DetailEvent {
    // User
    data object Retry : DetailEvent

    /** Top bar back, or the Back action of a `NotFound` error. */
    data object BackClicked : DetailEvent

    /** No app could open an external link; reported instead of crashing. */
    data object LinkFailed : DetailEvent

    // Internal results of the load
    data object Loading : DetailEvent

    data class Loaded(val show: Show) : DetailEvent

    data class Failed(val error: DataError) : DetailEvent
}
