package com.alvarorevilla.showscout.feature.shows.presentation.detail

/**
 * What the user does on the detail screen: the only input the UI can send. The load's results are
 * [DetailResult], which only the ViewModel dispatches. Handled by an exhaustive `when`.
 */
internal sealed interface DetailEvent {
    /** The Retry button of an error: loads the show again. */
    data object RetryClicked : DetailEvent

    /** Top bar back, or the Back action of a `NotFound` error. */
    data object BackClicked : DetailEvent

    /** No app could open an external link; reported instead of crashing. */
    data object LinkFailed : DetailEvent
}
