package com.alvarorevilla.showscout.feature.shows.testing

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.testing.recordingCancellation
import com.alvarorevilla.showscout.feature.shows.domain.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.SearchQuery
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import kotlinx.coroutines.delay

/** Records every call and returns configured results after virtual, cancelable delays. */
class FakeShowRepository : ShowRepository {
    /** For any query without an entry in [searchResultsByQuery]. */
    var defaultSearchResult: ShowOutcome<List<Show>> = Outcome.Success(emptyList())

    var searchResultsByQuery: Map<String, ShowOutcome<List<Show>>> = emptyMap()

    /** A failure by default, so a test that forgets to set it notices. */
    var detailResult: ShowOutcome<Show> = Outcome.Failure(DataError.Unknown)

    var indexResult: ShowOutcome<List<Show>> = Outcome.Success(emptyList())

    var indexDelayMs: Long = NO_DELAY

    var indexRequestCount: Int = 0
        private set

    var cancelledIndexRequestCount: Int = 0
        private set

    var detailDelayMs: Long = NO_DELAY

    var searchDelayMsByQuery: Map<String, Long> = emptyMap()

    val searchedQueries: List<String>
        get() = recordedSearchedQueries.toList()
    private val recordedSearchedQueries = mutableListOf<String>()

    val cancelledQueries: List<String>
        get() = recordedCancelledQueries.toList()
    private val recordedCancelledQueries = mutableListOf<String>()

    val requestedIds: List<Int>
        get() = recordedRequestedIds.toList()
    private val recordedRequestedIds = mutableListOf<Int>()

    val cancelledIds: List<Int>
        get() = recordedCancelledIds.toList()
    private val recordedCancelledIds = mutableListOf<Int>()

    override suspend fun search(query: SearchQuery): ShowOutcome<List<Show>> {
        val text = query.value
        recordedSearchedQueries += text
        recordingCancellation(onCancelled = { recordedCancelledQueries += text }) {
            delay(searchDelayMsByQuery[text] ?: NO_DELAY)
        }
        return searchResultsByQuery[text] ?: defaultSearchResult
    }

    override suspend fun getById(id: Int): ShowOutcome<Show> {
        recordedRequestedIds += id
        recordingCancellation(onCancelled = { recordedCancelledIds += id }) { delay(detailDelayMs) }
        return detailResult
    }

    override suspend fun getIndex(): ShowOutcome<List<Show>> {
        indexRequestCount++
        recordingCancellation(onCancelled = {
            cancelledIndexRequestCount++
        }) { delay(indexDelayMs) }
        return indexResult
    }

    private companion object {
        const val NO_DELAY = 0L
    }
}
