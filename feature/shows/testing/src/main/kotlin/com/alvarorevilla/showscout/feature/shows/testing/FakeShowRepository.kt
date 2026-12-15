package com.alvarorevilla.showscout.feature.shows.testing

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.feature.shows.domain.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.SearchQuery
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/**
 * [ShowRepository] for domain and presentation tests: records every call and returns configured
 * results. Delays use `delay`, so they run on virtual time and can be cancelled. No business logic.
 */
public class FakeShowRepository : ShowRepository {
    /** Result for any query without an entry in [searchResultsByQuery]. Neutral by default. */
    public var defaultSearchResult: ShowOutcome<List<Show>> = Outcome.Success(emptyList())

    /** Per-query results (keyed by the query's text), for tests with several queries. */
    public var searchResultsByQuery: Map<String, ShowOutcome<List<Show>>> = emptyMap()

    /** A failure by default, so a test that forgets to set it notices. */
    public var detailResult: ShowOutcome<Show> = Outcome.Failure(DataError.Unknown)

    /** Result of [getIndex]. Empty success by default. */
    public var indexResult: ShowOutcome<List<Show>> = Outcome.Success(emptyList())

    /** Virtual delay of every index request, in milliseconds (Loading and cancellation tests). */
    public var indexDelayMs: Long = NO_DELAY

    /** How many times [getIndex] was called. */
    public var indexRequestCount: Int = 0
        private set

    /** How many [getIndex] calls were cancelled before answering (asserted, not inferred). */
    public var cancelledIndexRequestCount: Int = 0
        private set

    /** Virtual delay of every detail request, in milliseconds (Loading and cancellation tests). */
    public var detailDelayMs: Long = NO_DELAY

    /** Virtual delay per query, in milliseconds. */
    public var searchDelayMsByQuery: Map<String, Long> = emptyMap()

    /** Texts of the queries received by [search], in order. */
    public val searchedQueries: List<String>
        get() = recordedSearchedQueries.toList()
    private val recordedSearchedQueries = mutableListOf<String>()

    /** Queries whose [search] was cancelled before answering, in order (asserted, not inferred). */
    public val cancelledQueries: List<String>
        get() = recordedCancelledQueries.toList()
    private val recordedCancelledQueries = mutableListOf<String>()

    /** Ids received by [getById], in order. */
    public val requestedIds: List<Int>
        get() = recordedRequestedIds.toList()
    private val recordedRequestedIds = mutableListOf<Int>()

    /** Ids whose [getById] was cancelled before answering, in order (asserted, not inferred). */
    public val cancelledIds: List<Int>
        get() = recordedCancelledIds.toList()
    private val recordedCancelledIds = mutableListOf<Int>()

    override suspend fun search(query: SearchQuery): ShowOutcome<List<Show>> {
        val text = query.value
        recordedSearchedQueries += text
        try {
            delay(searchDelayMsByQuery[text] ?: NO_DELAY)
        } catch (cancelled: CancellationException) {
            recordedCancelledQueries += text
            throw cancelled
        }
        return searchResultsByQuery[text] ?: defaultSearchResult
    }

    override suspend fun getById(id: Int): ShowOutcome<Show> {
        recordedRequestedIds += id
        try {
            delay(detailDelayMs)
        } catch (cancelled: CancellationException) {
            recordedCancelledIds += id
            throw cancelled
        }
        return detailResult
    }

    override suspend fun getIndex(): ShowOutcome<List<Show>> {
        indexRequestCount++
        try {
            delay(indexDelayMs)
        } catch (cancelled: CancellationException) {
            cancelledIndexRequestCount++
            throw cancelled
        }
        return indexResult
    }

    private companion object {
        const val NO_DELAY = 0L
    }
}
