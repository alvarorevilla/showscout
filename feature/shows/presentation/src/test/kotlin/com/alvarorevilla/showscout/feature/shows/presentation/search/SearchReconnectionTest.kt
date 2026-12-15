package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.lifecycle.SavedStateHandle
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * A reconnection, or a return to the screen, retries only what it can fix: the error on screen
 * then, or the outcome of the search in flight across it. Once the content settles otherwise, or
 * another search starts before that outcome (a new text, a cleared field), a network error that
 * happens later while online is not repeated by itself.
 */
class SearchReconnectionTest : SearchViewModelTestBase() {

    @Test
    fun `GIVEN results across a reconnection WHEN a later search fails online THEN no retry`() =
        runTest {
            // Given: results on screen, then the connection drops and returns
            repository.searchResultsByQuery = mapOf(
                QUERY to Outcome.Success(listOf(aShow())),
                NEWER_QUERY to Outcome.Failure(DataError.Network)
            )
            subscribe()
            type(QUERY)
            advanceUntilIdle()
            networkMonitor.reconnect(this)
            advanceUntilIdle()

            // When: a later search fails with a network error, still online
            type(NEWER_QUERY)
            advanceUntilIdle()

            // Then: searched once; the error waits for the next reconnection or a tap
            assertEquals(listOf(QUERY, NEWER_QUERY), repository.searchedQueries)
            assertEquals(SearchContent.Error(DataError.Network), content)
        }

    @Test
    fun `GIVEN a search succeeding across a reconnection WHEN a later one fails THEN no retry`() =
        runTest {
            // Given: the connection drops and returns while the search runs, and it succeeds
            repository.searchResultsByQuery = mapOf(
                QUERY to Outcome.Success(listOf(aShow())),
                NEWER_QUERY to Outcome.Failure(DataError.Network)
            )
            repository.searchDelayMsByQuery = mapOf(QUERY to IN_FLIGHT_MS)
            viewModel = createViewModel(SavedStateHandle(mapOf(KEY_QUERY to QUERY)))
            subscribe()
            advanceTimeBy(FAST_MS)
            networkMonitor.setOnline(false)
            runCurrent()
            advanceTimeBy(FAST_MS)
            networkMonitor.setOnline(true)
            advanceUntilIdle()

            // When: a later search fails with a network error, still online
            type(NEWER_QUERY)
            advanceUntilIdle()

            // Then: the reconnection's retry belonged to the first search's outcome only
            assertEquals(listOf(QUERY, NEWER_QUERY), repository.searchedQueries)
        }

    @Test
    fun `GIVEN a return to results online WHEN a later search fails online THEN no retry`() =
        runTest {
            // Given: results seen, the screen left past the 5 s timeout and back, never offline
            repository.searchResultsByQuery = mapOf(
                QUERY to Outcome.Success(listOf(aShow())),
                NEWER_QUERY to Outcome.Failure(DataError.Network)
            )
            val screen = launch { viewModel.state.collect {} }
            runCurrent()
            type(QUERY)
            advanceUntilIdle()
            screen.cancel()
            advanceTimeBy(UPSTREAM_STOPPED_MS)
            subscribe()
            advanceUntilIdle()

            // When: a later search fails with a network error, still online
            type(NEWER_QUERY)
            advanceUntilIdle()

            // Then: a return is no reconnection for an error that happens afterwards
            assertEquals(listOf(QUERY, NEWER_QUERY), repository.searchedQueries)
        }

    @Test
    fun `GIVEN a search across a reconnection WHEN a new one typed fails online THEN no retry`() =
        runTest {
            // Given: the connection drops and returns while the first search runs
            repository.searchResultsByQuery = mapOf(
                QUERY to Outcome.Success(listOf(aShow())),
                NEWER_QUERY to Outcome.Failure(DataError.Network)
            )
            repository.searchDelayMsByQuery = mapOf(QUERY to IN_FLIGHT_MS)
            viewModel = createViewModel(SavedStateHandle(mapOf(KEY_QUERY to QUERY)))
            subscribe()
            reconnectDuringTheLoad()

            // When: a new search is typed before the answer, and fails with a network error
            type(NEWER_QUERY)
            advanceUntilIdle()

            // Then: the reconnection's retry belonged to the first search only
            assertEquals(listOf(QUERY, NEWER_QUERY), repository.searchedQueries)
            assertEquals(SearchContent.Error(DataError.Network), content)
        }

    @Test
    fun `GIVEN a search across a reconnection WHEN the field is cleared and fails THEN no retry`() =
        runTest {
            // Given: the connection drops and returns while the search runs
            repository.searchResultsByQuery = mapOf(QUERY to Outcome.Success(listOf(aShow())))
            repository.searchDelayMsByQuery = mapOf(QUERY to IN_FLIGHT_MS)
            repository.indexResult = Outcome.Failure(DataError.Network)
            viewModel = createViewModel(SavedStateHandle(mapOf(KEY_QUERY to QUERY)))
            subscribe()
            reconnectDuringTheLoad()

            // When: the field is cleared before the answer, and the start list fails online
            type(EMPTY_QUERY)
            advanceUntilIdle()

            // Then: the start list was loaded once; its error waits for a reconnection or a tap
            assertEquals(1, repository.indexRequestCount)
            assertEquals(SearchContent.Error(DataError.Network), content)
        }

    @Test
    fun `GIVEN offline WHEN a search fails on the network THEN the state says offline`() = runTest {
        // Given
        networkMonitor.setOnline(false)
        repository.defaultSearchResult = Outcome.Failure(DataError.Network)
        subscribe()

        // When
        type(QUERY)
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
        type(QUERY)
        advanceUntilIdle()

        // Then: the state followed the monitor; no reconnection is coming now, so the screen
        // must not promise a retry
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
            type(QUERY)
            advanceUntilIdle()
            assertTrue(state.isOffline)

            // When
            networkMonitor.setOnline(true)
            advanceUntilIdle()

            // Then
            assertFalse(state.isOffline)
        }

    @Test
    fun `GIVEN a monitor that stops after offline WHEN a search fails THEN not offline`() =
        runTest {
            // Given: the system refused the connectivity callback; no reconnection can be seen
            viewModel = createViewModel(SavedStateHandle(), monitor = StoppedOfflineMonitor)
            repository.defaultSearchResult = Outcome.Failure(DataError.Network)
            subscribe()

            // When
            type(QUERY)
            advanceUntilIdle()

            // Then: no automatic retry is coming, so the screen must not promise one
            assertEquals(SearchContent.Error(DataError.Network), content)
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
        type(QUERY)
        advanceUntilIdle()

        // Then
        assertTrue(state.isOffline)
    }

    /** The connection drops (at 100 ms) and returns (at 200 ms) while the first load runs. */
    private fun TestScope.reconnectDuringTheLoad() {
        advanceTimeBy(FAST_MS)
        networkMonitor.setOnline(false)
        runCurrent()
        advanceTimeBy(FAST_MS)
        networkMonitor.setOnline(true)
        runCurrent()
    }

    private companion object {
        /** Offline once, then its flow completes: the monitor without a system callback. */
        val StoppedOfflineMonitor = object : NetworkMonitor {
            override val isOnline: Flow<Boolean> = flowOf(false)
        }
    }
}
