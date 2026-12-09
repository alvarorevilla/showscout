package com.alvarorevilla.showscout.feature.shows.presentation.search

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.feature.shows.domain.model.Show

/**
 * Everything that can happen on the search screen. User events come from the UI; internal ones
 * come from the search pipeline, never from the UI. Every case is handled by an exhaustive `when`.
 */
sealed interface SearchEvent {
    // User
    data class QueryChanged(val query: String) : SearchEvent

    /** Keyboard Search action: search the current query now, skipping the debounce. */
    data object Submitted : SearchEvent

    /** Re-runs the current query even if it has not changed. */
    data object Retry : SearchEvent

    /** Translated into a navigation effect; state does not change. */
    data class ShowClicked(val showId: Int, val name: String) : SearchEvent

    /** No app could open a link (the TVMaze credit); reported instead of crashing. */
    data object LinkFailed : SearchEvent

    // Internal results of the pipeline

    /** One character: below the minimum length, nothing is searched. */
    data object QueryTooShort : SearchEvent

    /** The blank query's list: the top-rated shows. */
    data class TopRatedLoaded(val shows: List<Show>) : SearchEvent

    data object Loading : SearchEvent

    data class Loaded(val query: String, val shows: List<Show>) : SearchEvent

    data class Failed(val error: DataError) : SearchEvent
}
