package com.alvarorevilla.showscout.feature.shows.presentation.search

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.feature.shows.domain.model.Show

/**
 * What changes the search state, dispatched only by `SearchViewModel`. Each belongs to a query but
 * [ConnectivityChanged]. See decision "Internal results".
 */
internal sealed interface SearchResult {
    data class QueryChanged(val query: String) : SearchResult

    data class HighlyRatedLoaded(val shows: List<Show>) : SearchResult

    data class Loading(val query: String) : SearchResult

    data class Loaded(val query: String, val shows: List<Show>) : SearchResult

    data class Failed(val query: String, val error: DataError) : SearchResult

    data class ConnectivityChanged(val isOnline: Boolean) : SearchResult
}
