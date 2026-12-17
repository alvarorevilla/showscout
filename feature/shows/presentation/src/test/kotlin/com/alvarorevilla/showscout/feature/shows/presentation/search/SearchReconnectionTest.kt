package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.lifecycle.SavedStateHandle
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.feature.shows.testing.FROM_QUERY
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** A reconnection or a return retries only the error on screen or the search in flight then. */
class SearchReconnectionTest : SearchViewModelTestBase() {

    @Test
    fun `GIVEN results across a reconnection WHEN a later search fails online THEN no retry`() =
        runTest {
            // Given: results on screen, then the connection drops and returns
            repository.searchResultsByQuery = mapOf(
                FROM_QUERY to Outcome.Success(listOf(aShow())),
                NEWER_QUERY to Outcome.Failure(DataError.Network)
            )
            subscribe()
            type(FROM_QUERY)
            advanceUntilIdle()
            networkMonitor.reconnect(this)
            advanceUntilIdle()

            // When: a later search fails with a network error, still online
            type(NEWER_QUERY)
            advanceUntilIdle()

            // Then: searched once; the error waits for the next reconnection or a tap
            assertEquals(listOf(FROM_QUERY, NEWER_QUERY), repository.searchedQueries)
            assertEquals(SearchContent.Error(DataError.Network), content)
        }

    @Test
    fun `GIVEN a search succeeding across a reconnection WHEN a later one fails THEN no retry`() =
        runTest {
            // Given: the connection drops and returns while the search runs, and it succeeds
            repository.searchResultsByQuery = mapOf(
                FROM_QUERY to Outcome.Success(listOf(aShow())),
                NEWER_QUERY to Outcome.Failure(DataError.Network)
            )
            repository.searchDelayMsByQuery = mapOf(FROM_QUERY to IN_FLIGHT_MS)
            viewModel = createViewModel(SavedStateHandle(mapOf(KEY_QUERY to FROM_QUERY)))
            subscribe()
            reconnectDuringTheLoad()
            advanceUntilIdle()

            // When: a later search fails with a network error, still online
            type(NEWER_QUERY)
            advanceUntilIdle()

            // Then: the reconnection's retry belonged to the first search's outcome only
            assertEquals(listOf(FROM_QUERY, NEWER_QUERY), repository.searchedQueries)
        }

    @Test
    fun `GIVEN a return to results online WHEN a later search fails online THEN no retry`() =
        runTest {
            // Given: results seen, the screen left past the 5 s timeout and back, never offline
            repository.searchResultsByQuery = mapOf(
                FROM_QUERY to Outcome.Success(listOf(aShow())),
                NEWER_QUERY to Outcome.Failure(DataError.Network)
            )
            searchThenLeave(FROM_QUERY)
            subscribe()
            advanceUntilIdle()

            // When: a later search fails with a network error, still online
            type(NEWER_QUERY)
            advanceUntilIdle()

            // Then: a return is no reconnection for an error that happens afterwards
            assertEquals(listOf(FROM_QUERY, NEWER_QUERY), repository.searchedQueries)
        }

    @Test
    fun `GIVEN a search across a reconnection WHEN a new one typed fails online THEN no retry`() =
        runTest {
            // Given: the connection drops and returns while the first search runs
            repository.searchResultsByQuery = mapOf(
                FROM_QUERY to Outcome.Success(listOf(aShow())),
                NEWER_QUERY to Outcome.Failure(DataError.Network)
            )
            repository.searchDelayMsByQuery = mapOf(FROM_QUERY to IN_FLIGHT_MS)
            viewModel = createViewModel(SavedStateHandle(mapOf(KEY_QUERY to FROM_QUERY)))
            subscribe()
            reconnectDuringTheLoad()

            // When: a new search is typed before the answer, and fails with a network error
            type(NEWER_QUERY)
            advanceUntilIdle()

            // Then: the reconnection's retry belonged to the first search only
            assertEquals(listOf(FROM_QUERY, NEWER_QUERY), repository.searchedQueries)
            assertEquals(SearchContent.Error(DataError.Network), content)
        }

    @Test
    fun `GIVEN a search across a reconnection WHEN the field is cleared and fails THEN no retry`() =
        runTest {
            // Given: the connection drops and returns while the search runs
            repository.searchResultsByQuery = mapOf(FROM_QUERY to Outcome.Success(listOf(aShow())))
            repository.searchDelayMsByQuery = mapOf(FROM_QUERY to IN_FLIGHT_MS)
            repository.indexResult = Outcome.Failure(DataError.Network)
            viewModel = createViewModel(SavedStateHandle(mapOf(KEY_QUERY to FROM_QUERY)))
            subscribe()
            reconnectDuringTheLoad()

            // When: the field is cleared before the answer, and the start list fails online
            type(BLANK_QUERY)
            advanceUntilIdle()

            // Then: the start list was loaded once; its error waits for a reconnection or a tap
            assertEquals(1, repository.indexRequestCount)
            assertEquals(SearchContent.Error(DataError.Network), content)
        }

    @Test
    fun `GIVEN a server error across a reconnection WHEN Retry fails online THEN 2 requests`() =
        runTest {
            // Given: a server error on screen, then the connection drops and returns
            repository.defaultSearchResult = Outcome.Failure(DataError.Server(SERVER_ERROR))
            subscribe()
            type(FROM_QUERY)
            advanceUntilIdle()
            networkMonitor.reconnect(this)
            advanceUntilIdle()

            // When: Retry fails with a network error, still online
            repository.defaultSearchResult = Outcome.Failure(DataError.Network)
            viewModel.onEvent(SearchEvent.RetryClicked)
            advanceUntilIdle()

            // Then: the reconnection kept no retry for the settled error, so it is not repeated
            assertEquals(listOf(FROM_QUERY, FROM_QUERY), repository.searchedQueries)
            assertEquals(SearchContent.Error(DataError.Network), content)
        }

    @Test
    fun `GIVEN offline WHEN a search fails on the network THEN the state says offline`() = runTest {
        // Given
        networkMonitor.setOnline(false)
        repository.defaultSearchResult = Outcome.Failure(DataError.Network)
        subscribe()

        // When
        type(FROM_QUERY)
        advanceUntilIdle()

        // Then: the reconnection will retry, so the screen may say so
        assertEquals(SearchContent.Error(DataError.Network), content)
        assertTrue(state.isOffline)
    }

    @Test
    fun `GIVEN online WHEN a search fails on the network THEN the state says online`() = runTest {
        // Given: offline when the screen appears, online before the search fails
        networkMonitor.setOnline(false)
        repository.defaultSearchResult = Outcome.Failure(DataError.Network)
        subscribe()
        runCurrent()
        val whileOffline = state.isOffline
        networkMonitor.setOnline(true)

        // When
        type(FROM_QUERY)
        advanceUntilIdle()

        // Then: no reconnection is coming now, so the screen must not promise a retry
        assertTrue(whileOffline)
        assertEquals(SearchContent.Error(DataError.Network), content)
        assertFalse(state.isOffline)
    }

    @Test
    fun `GIVEN a network error while offline WHEN back online THEN the state says online`() =
        runTest {
            // Given
            networkMonitor.setOnline(false)
            repository.defaultSearchResult = Outcome.Failure(DataError.Network)
            subscribe()
            type(FROM_QUERY)
            advanceUntilIdle()
            val whileOffline = state.isOffline

            // When
            networkMonitor.setOnline(true)
            advanceUntilIdle()

            // Then
            assertTrue(whileOffline)
            assertFalse(state.isOffline)
        }

    @Test
    fun `GIVEN offline WHEN a new search is typed THEN the state still says offline`() = runTest {
        // Given
        networkMonitor.setOnline(false)
        repository.defaultSearchResult = Outcome.Failure(DataError.Network)
        subscribe()
        advanceUntilIdle()

        // When: a new search replaces the state's query and content
        type(FROM_QUERY)
        advanceUntilIdle()

        // Then
        assertTrue(state.isOffline)
    }
}
