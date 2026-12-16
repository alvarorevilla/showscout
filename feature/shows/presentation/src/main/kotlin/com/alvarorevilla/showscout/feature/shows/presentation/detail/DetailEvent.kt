package com.alvarorevilla.showscout.feature.shows.presentation.detail

/** What the user does on the detail screen. */
internal sealed interface DetailEvent {
    data object RetryClicked : DetailEvent

    /** Top bar back, or the Back action of a `NotFound` error. */
    data object BackClicked : DetailEvent

    /** No app could open a link: a message instead of a crash. */
    data object LinkFailed : DetailEvent
}
