package com.alvarorevilla.showscout.feature.shows.presentation.search

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.feature.shows.domain.model.Show

/**
 * Everything that can happen on the search screen. User events come from the UI; internal ones come
 * from the ViewModel (the field's text, the search pipeline), never from the UI. Every case is
 * handled by an exhaustive `when`.
 */
sealed interface SearchEvent {
    // User

    /** Keyboard Search action: search the current query now, skipping the debounce. */
    data object Submitted : SearchEvent

    /** Re-runs the current query even if it has not changed. */
    data object Retry : SearchEvent

    /** Translated into a navigation effect; state does not change. */
    data class ShowClicked(val showId: Int, val name: String) : SearchEvent

    /** No app could open a link (the TVMaze credit); reported instead of crashing. */
    data object LinkFailed : SearchEvent

    // Internal. Each pipeline result belongs to a query (its own, or the blank field for the
    // top-rated list): the reducer drops a result whose query is no longer the field's.

    /** The field's text changed: the ViewModel reads it from its `TextFieldState`. */
    data class QueryChanged(val query: String) : SearchEvent

    /** The blank query's list: the top-rated shows. Applied only while the field is blank. */
    data class TopRatedLoaded(val shows: List<Show>) : SearchEvent

    /** [query]'s answer takes longer than the loading delay: show the skeleton. */
    data class Loading(val query: String) : SearchEvent

    data class Loaded(val query: String, val shows: List<Show>) : SearchEvent

    data class Failed(val query: String, val error: DataError) : SearchEvent
}
