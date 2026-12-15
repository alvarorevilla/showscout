package com.alvarorevilla.showscout.feature.shows.data.repository

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.feature.shows.data.cache.ShowDetailCacheDataSource
import com.alvarorevilla.showscout.feature.shows.data.cache.ShowIndexCacheDataSource
import com.alvarorevilla.showscout.feature.shows.data.cache.ShowSearchCacheDataSource
import com.alvarorevilla.showscout.feature.shows.data.remote.FakeShowRemoteDataSource
import com.alvarorevilla.showscout.feature.shows.testing.aSearchQuery
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * The cache-first policy wired with the real cache data sources. Only the remote is faked (it is
 * the network boundary); time is a [TestTimeSource], so the TTL costs no real wait.
 */
class ShowRepositoryImplTest {

    private val timeSource = TestTimeSource()
    private val remote = FakeShowRemoteDataSource()
    private val repository = ShowRepositoryImpl(
        remote = remote,
        searchCache = ShowSearchCacheDataSource(timeSource),
        detailCache = ShowDetailCacheDataSource(timeSource),
        indexCache = ShowIndexCacheDataSource(timeSource)
    )

    @Test
    fun `GIVEN a cached query just before the TTL WHEN searching THEN cached value, no network`() =
        runTest {
            // Given
            remote.defaultSearchResult = Outcome.Success(listOf(aShow(name = OLD_NAME)))
            repository.search(aSearchQuery(QUERY))
            remote.defaultSearchResult = Outcome.Success(listOf(aShow(name = NEW_NAME)))
            timeSource += TTL - MARGIN

            // When
            val result = repository.search(aSearchQuery(QUERY))

            // Then
            assertEquals(Outcome.Success(listOf(aShow(name = OLD_NAME))), result)
            assertEquals(listOf(QUERY), remote.searchedQueries)
        }

    @Test
    fun `GIVEN a cached query exactly at the TTL WHEN searching THEN fetched again and replaced`() =
        runTest {
            // Given
            remote.defaultSearchResult = Outcome.Success(listOf(aShow(name = OLD_NAME)))
            repository.search(aSearchQuery(QUERY))
            timeSource += TTL
            remote.defaultSearchResult = Outcome.Success(listOf(aShow(name = NEW_NAME)))

            // When
            val refreshed = repository.search(aSearchQuery(QUERY))
            val cached = repository.search(aSearchQuery(QUERY))

            // Then
            assertEquals(Outcome.Success(listOf(aShow(name = NEW_NAME))), refreshed)
            assertEquals(refreshed, cached)
            assertEquals(listOf(QUERY, QUERY), remote.searchedQueries)
        }

    @Test
    fun `GIVEN a failed search WHEN searching again THEN the remote is called again`() = runTest {
        // Given
        remote.defaultSearchResult = Outcome.Failure(DataError.Network)
        repository.search(aSearchQuery(QUERY))
        remote.defaultSearchResult = Outcome.Success(listOf(aShow()))

        // When
        val result = repository.search(aSearchQuery(QUERY))

        // Then
        assertEquals(Outcome.Success(listOf(aShow())), result)
        assertEquals(listOf(QUERY, QUERY), remote.searchedQueries)
    }

    @Test
    fun `GIVEN FROM cached WHEN searching from THEN cache hit, the request kept as received`() =
        runTest {
            // Given: the query arrives normalized by the use case; only the casing differs
            remote.defaultSearchResult = Outcome.Success(listOf(aShow()))
            repository.search(aSearchQuery(QUERY))

            // When
            val result = repository.search(aSearchQuery(OTHER_CASING_QUERY))

            // Then
            assertEquals(Outcome.Success(listOf(aShow())), result)
            assertEquals(listOf(QUERY), remote.searchedQueries)
        }

    @Test
    fun `GIVEN a padded text WHEN its query is searched THEN the remote gets it normalized, cased`() =
        runTest {
            // When: the query type normalized it; the repository only lowercases the cache key
            repository.search(aSearchQuery(UNTRIMMED_QUERY))

            // Then
            assertEquals(listOf(QUERY), remote.searchedQueries)
        }

    @Test
    fun `GIVEN two different queries WHEN searching both twice THEN each keeps its own result`() =
        runTest {
            // Given
            remote.searchResultsByQuery = mapOf(
                QUERY to Outcome.Success(listOf(aShow(id = FIRST_ID))),
                OTHER_QUERY to Outcome.Success(listOf(aShow(id = SECOND_ID)))
            )

            // When
            repository.search(aSearchQuery(QUERY))
            repository.search(aSearchQuery(OTHER_QUERY))
            val first = repository.search(aSearchQuery(QUERY))
            val second = repository.search(aSearchQuery(OTHER_QUERY))

            // Then
            assertEquals(Outcome.Success(listOf(aShow(id = FIRST_ID))), first)
            assertEquals(Outcome.Success(listOf(aShow(id = SECOND_ID))), second)
            assertEquals(listOf(QUERY, OTHER_QUERY), remote.searchedQueries)
        }

    @Test
    fun `GIVEN a cached detail WHEN getting it again THEN no network`() = runTest {
        // Given
        remote.detailResult = Outcome.Success(aShow(id = FIRST_ID))
        repository.getById(FIRST_ID)
        timeSource += TTL - MARGIN

        // When
        val result = repository.getById(FIRST_ID)

        // Then
        assertEquals(Outcome.Success(aShow(id = FIRST_ID)), result)
        assertEquals(listOf(FIRST_ID), remote.requestedIds)
    }

    @Test
    fun `GIVEN an expired detail WHEN getting it THEN fetched again`() = runTest {
        // Given
        remote.detailResult = Outcome.Success(aShow(id = FIRST_ID))
        repository.getById(FIRST_ID)
        timeSource += TTL

        // When
        repository.getById(FIRST_ID)

        // Then
        assertEquals(listOf(FIRST_ID, FIRST_ID), remote.requestedIds)
    }

    @Test
    fun `GIVEN a failed detail WHEN getting it again THEN the remote is called again`() = runTest {
        // Given
        remote.detailResult = Outcome.Failure(DataError.NotFound)
        repository.getById(FIRST_ID)

        // When
        repository.getById(FIRST_ID)

        // Then
        assertEquals(listOf(FIRST_ID, FIRST_ID), remote.requestedIds)
    }

    @Test
    fun `GIVEN a search with a show WHEN getting that show THEN the detail cache is separate`() =
        runTest {
            // Given
            remote.defaultSearchResult = Outcome.Success(listOf(aShow(id = FIRST_ID)))
            remote.detailResult = Outcome.Success(aShow(id = FIRST_ID))
            repository.search(aSearchQuery(QUERY))

            // When
            repository.getById(FIRST_ID)

            // Then
            assertEquals(listOf(FIRST_ID), remote.requestedIds)
        }

    @Test
    fun `GIVEN a cached index just before the TTL WHEN loading it THEN cached value, no network`() =
        runTest {
            // Given
            remote.indexResult = Outcome.Success(listOf(aShow(name = OLD_NAME)))
            repository.getIndex()
            remote.indexResult = Outcome.Success(listOf(aShow(name = NEW_NAME)))
            timeSource += TTL - MARGIN

            // When
            val result = repository.getIndex()

            // Then
            assertEquals(Outcome.Success(listOf(aShow(name = OLD_NAME))), result)
            assertEquals(1, remote.indexRequestCount)
        }

    @Test
    fun `GIVEN a cached index at the TTL WHEN loading it THEN fetched again`() = runTest {
        // Given
        remote.indexResult = Outcome.Success(listOf(aShow(name = OLD_NAME)))
        repository.getIndex()
        remote.indexResult = Outcome.Success(listOf(aShow(name = NEW_NAME)))
        timeSource += TTL

        // When
        val result = repository.getIndex()

        // Then
        assertEquals(Outcome.Success(listOf(aShow(name = NEW_NAME))), result)
        assertEquals(2, remote.indexRequestCount)
    }

    @Test
    fun `GIVEN an empty index page WHEN loading it again THEN the remote is called again`() =
        runTest {
            // Given
            remote.indexResult = Outcome.Success(emptyList())
            repository.getIndex()

            // When
            repository.getIndex()

            // Then
            assertEquals(2, remote.indexRequestCount)
        }

    @Test
    fun `GIVEN a failed index WHEN loading it again THEN the remote is called again`() = runTest {
        // Given
        remote.indexResult = Outcome.Failure(DataError.Network)
        repository.getIndex()

        // When
        repository.getIndex()

        // Then
        assertEquals(2, remote.indexRequestCount)
    }

    @Test
    fun `GIVEN a slow search WHEN it is cancelled THEN the cancellation reaches the caller`() =
        runTest {
            // Given
            remote.defaultSearchResult = Outcome.Success(listOf(aShow()))
            remote.searchDelayMs = SLOW_MS
            var cancellationReachedCaller = false
            val job = launch {
                try {
                    repository.search(aSearchQuery(QUERY))
                } catch (e: CancellationException) {
                    cancellationReachedCaller = true
                    throw e
                }
            }
            advanceTimeBy(HALF_WAY_MS)

            // When
            job.cancel()
            runCurrent()

            // Then: not swallowed into a Failure. Guards the repository: wrapping the fetch in a
            // try/catch (or runCatching) that turns exceptions into a Failure makes this fail.
            assertTrue(cancellationReachedCaller)
        }

    @Test
    fun `GIVEN a cancelled search WHEN searching again THEN the remote is called again`() =
        runTest {
            // Given
            remote.defaultSearchResult = Outcome.Success(listOf(aShow()))
            remote.searchDelayMs = SLOW_MS
            val job = launch { repository.search(aSearchQuery(QUERY)) }
            advanceTimeBy(HALF_WAY_MS)
            job.cancel()
            runCurrent()
            remote.searchDelayMs = 0

            // When
            repository.search(aSearchQuery(QUERY))

            // Then: nothing was cached by the cancelled request
            assertEquals(listOf(QUERY, QUERY), remote.searchedQueries)
        }

    @Test
    fun `GIVEN two identical searches at once WHEN both run THEN two requests, both succeed, one entry`() =
        runTest {
            // Given: no request sharing; the cache Mutex guards the map, not the fetch, so two
            // misses at the same moment both go to the network (TVMaze answers both the same)
            remote.defaultSearchResult = Outcome.Success(listOf(aShow()))
            remote.searchDelayMs = SLOW_MS

            // When
            val first = async { repository.search(aSearchQuery(QUERY)) }
            val second = async { repository.search(aSearchQuery(QUERY)) }
            val results = listOf(first.await(), second.await())

            // Then: a third search is served by the one entry both stored
            assertEquals(listOf(Outcome.Success(listOf(aShow()))), results.distinct())
            assertEquals(listOf(QUERY, QUERY), remote.searchedQueries)
            assertEquals(Outcome.Success(listOf(aShow())), repository.search(aSearchQuery(QUERY)))
            assertEquals(listOf(QUERY, QUERY), remote.searchedQueries)
        }

    private companion object {
        /**
         * The 5 minutes, pinned here rather than read from `cacheTtl`: changing the cache's
         * lifetime must fail these tests.
         */
        val TTL = 5.minutes

        /** How far before the TTL a read still hits the cache. */
        val MARGIN = 1.seconds
        const val QUERY = "FROM"
        const val OTHER_CASING_QUERY = "from"
        const val UNTRIMMED_QUERY = " FROM"
        const val OTHER_QUERY = "Lost"
        const val OLD_NAME = "Old"
        const val NEW_NAME = "New"
        const val FIRST_ID = 1
        const val SECOND_ID = 2
        const val SLOW_MS = 2_000L
        const val HALF_WAY_MS = SLOW_MS / 2
    }
}
