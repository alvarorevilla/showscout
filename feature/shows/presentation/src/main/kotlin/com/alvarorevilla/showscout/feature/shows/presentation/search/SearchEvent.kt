package com.alvarorevilla.showscout.feature.shows.presentation.search

/**
 * What the user does on the search screen: the only input the UI can send. Typing is not an event
 * (the field edits the ViewModel's `TextFieldState`), and the pipeline's results are
 * [SearchResult], which only the ViewModel dispatches. Every case is handled by an exhaustive
 * `when`.
 */
internal sealed interface SearchEvent {
    /** Keyboard Search action: search the current query now, skipping the debounce. */
    data object Submitted : SearchEvent

    /** Re-runs the current query even if it has not changed. */
    data object RetryClicked : SearchEvent

    /** Translated into a navigation effect; state does not change. */
    data class ShowClicked(val showId: Int, val name: String) : SearchEvent

    /** No app could open a link (the TVMaze credit); reported instead of crashing. */
    data object LinkFailed : SearchEvent
}
