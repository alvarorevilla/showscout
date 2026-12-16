package com.alvarorevilla.showscout.feature.shows.presentation.search

/** What the user does on the search screen; typing edits the ViewModel's `TextFieldState`. */
internal sealed interface SearchEvent {
    /** Keyboard Search: skips the debounce. */
    data object Submitted : SearchEvent

    data object RetryClicked : SearchEvent

    data class ShowClicked(val showId: Int, val name: String) : SearchEvent

    /** No app could open a link: a message instead of a crash. */
    data object LinkFailed : SearchEvent
}
