package com.alvarorevilla.showscout.feature.shows.data.remote

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.feature.shows.domain.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import kotlinx.coroutines.delay

/**
 * Controllable remote for repository tests: configurable results, recorded calls, virtual delay.
 * Lives in this module's tests because only the repository test uses it.
 */
internal class FakeShowRemoteDataSource : ShowRemoteDataSource {
    var searchResultsByQuery: Map<String, ShowOutcome<List<Show>>> = emptyMap()
    var defaultSearchResult: ShowOutcome<List<Show>> = Outcome.Success(emptyList())
    var detailResult: ShowOutcome<Show> = Outcome.Failure(DataError.Unknown)
    var indexResult: ShowOutcome<List<Show>> = Outcome.Success(emptyList())

    /** Virtual delay of every search; lets a test cancel a request in flight. */
    var searchDelayMs: Long = NO_DELAY

    val searchedQueries: List<String>
        get() = recordedSearchedQueries.toList()
    private val recordedSearchedQueries = mutableListOf<String>()
    val requestedIds: List<Int>
        get() = recordedRequestedIds.toList()
    private val recordedRequestedIds = mutableListOf<Int>()

    /** How many times [getShowIndex] was called. */
    var indexRequestCount = 0
        private set

    override suspend fun searchShows(query: String): ShowOutcome<List<Show>> {
        recordedSearchedQueries += query
        delay(searchDelayMs)
        return searchResultsByQuery[query] ?: defaultSearchResult
    }

    override suspend fun getShowById(id: Int): ShowOutcome<Show> {
        recordedRequestedIds += id
        return detailResult
    }

    override suspend fun getShowIndex(): ShowOutcome<List<Show>> {
        indexRequestCount++
        return indexResult
    }

    private companion object {
        const val NO_DELAY = 0L
    }
}
