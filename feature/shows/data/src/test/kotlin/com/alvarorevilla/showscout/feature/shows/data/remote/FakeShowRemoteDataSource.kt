package com.alvarorevilla.showscout.feature.shows.data.remote

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.feature.shows.domain.error.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import kotlinx.coroutines.delay

/**
 * Controllable remote for repository tests: configurable results, recorded calls, virtual delay.
 * Lives in this module's tests because only the repository test uses it.
 */
internal class FakeShowRemoteDataSource : ShowRemoteDataSource {
    var searchResults: Map<String, ShowOutcome<List<Show>>> = emptyMap()
    var searchResult: ShowOutcome<List<Show>> = Outcome.Success(emptyList())
    var detailResult: ShowOutcome<Show> = Outcome.Failure(DataError.Unknown)
    var indexResult: ShowOutcome<List<Show>> = Outcome.Success(emptyList())

    /** Virtual delay of every search; lets a test cancel a request in flight. */
    var searchDelayMs: Long = 0

    val searchedQueries = mutableListOf<String>()
    val requestedIds = mutableListOf<Int>()
    val requestedPages = mutableListOf<Int>()

    override suspend fun search(query: String): ShowOutcome<List<Show>> {
        searchedQueries += query
        delay(searchDelayMs)
        return searchResults[query] ?: searchResult
    }

    override suspend fun getById(id: Int): ShowOutcome<Show> {
        requestedIds += id
        return detailResult
    }

    override suspend fun getIndex(page: Int): ShowOutcome<List<Show>> {
        requestedPages += page
        return indexResult
    }
}
