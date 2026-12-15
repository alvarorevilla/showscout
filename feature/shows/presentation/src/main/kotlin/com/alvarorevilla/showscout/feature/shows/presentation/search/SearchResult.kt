package com.alvarorevilla.showscout.feature.shows.presentation.search

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.feature.shows.domain.model.Show

/**
 * What changes the search state, dispatched only by `SearchViewModel` (the field's text, the search
 * pipeline) and read only by its reducer. Internal and apart from [SearchEvent], so the screen
 * cannot send one and no public signature carries the domain [Show] or [DataError]. Each pipeline
 * result belongs to a query (its own, or the blank field for the highly rated list): the reducer
 * drops a result whose query is no longer the state's.
 */
internal sealed interface SearchResult {
    /**
     * The field holds a new search, [query] (normalized): its content replaces the previous one at
     * once. Dispatched only for a new search, so the same search with other spaces changes nothing.
     */
    data class QueryChanged(val query: String) : SearchResult

    /** The blank query's list: the highly rated shows. Applied only while the field is blank. */
    data class HighlyRatedLoaded(val shows: List<Show>) : SearchResult

    /** [query]'s answer takes longer than the loading delay: show the skeleton. */
    data class Loading(val query: String) : SearchResult

    /** [query]'s answer: Empty when [shows] is empty, Success otherwise. */
    data class Loaded(val query: String, val shows: List<Show>) : SearchResult

    data class Failed(val query: String, val error: DataError) : SearchResult

    /**
     * The network monitor's value while observed: the error's note follows it. The one result
     * that belongs to no query, so the reducer always applies it.
     */
    data class ConnectivityChanged(val isOnline: Boolean) : SearchResult
}
