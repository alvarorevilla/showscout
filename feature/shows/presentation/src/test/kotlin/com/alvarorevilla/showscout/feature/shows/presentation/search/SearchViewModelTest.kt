package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.architecture.presentation.LOADING_DELAY_MS
import com.alvarorevilla.showscout.core.ui.error.toErrorUi
import com.alvarorevilla.showscout.feature.shows.presentation.R
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * Spec A1–A8: the search pipeline with virtual time. The repository is a fake with per-query
 * results and delays, so cancellation and timing are observable without real waits.
 */
class SearchViewModelTest : SearchViewModelTestBase() {
    @Test
    fun `GIVEN fast typing WHEN the debounce elapses THEN only the last query runs`() = runTest {
        // Given
        subscribe()
        type(PARTIAL_QUERY)
        advanceTimeBy(TYPING_GAP_MS)

        // When
        type(QUERY)
        advanceTimeBy(DEBOUNCE_MS - 1)
        runCurrent()
        val beforeDebounce = repository.searchedQueries.toList()
        advanceUntilIdle()

        // Then
        assertEquals(emptyList(), beforeDebounce)
        assertEquals(listOf(QUERY), repository.searchedQueries)
    }

    @Test
    fun `GIVEN typing WHEN the text changes THEN it is saved for process death`() = runTest {
        // Given
        val handle = SavedStateHandle()
        viewModel = createViewModel(handle)
        subscribe()

        // When
        type(QUERY)
        runCurrent()

        // Then
        assertEquals(QUERY, handle.get<String>(KEY_QUERY))
    }

    @Test
    fun `GIVEN a blank query WHEN searched THEN the top-rated list and no search`() = runTest {
        // Given
        repository.searchResult = Outcome.Success(listOf(aShow()))
        repository.indexResult = Outcome.Success(listOf(aShow(id = SECOND_ID)))
        subscribe()
        type(QUERY)
        advanceUntilIdle()

        // When
        type(BLANK_QUERY)
        advanceUntilIdle()

        // Then
        assertEquals(
            listOf(SECOND_ID),
            assertIs<SearchContent.TopRated>(content).shows.map {
                it.id
            }
        )
        assertEquals(listOf(QUERY), repository.searchedQueries)
    }

    @Test
    fun `GIVEN one character WHEN searched THEN TooShort and no request`() = runTest {
        // Given
        subscribe()

        // When
        type(ONE_CHARACTER)
        advanceUntilIdle()

        // Then
        assertEquals(SearchContent.TooShort, content)
        assertEquals(emptyList(), repository.searchedQueries)
    }

    @Test
    fun `GIVEN no results WHEN searched THEN Empty`() = runTest {
        // Given
        repository.searchResult = Outcome.Success(emptyList())
        subscribe()

        // When
        type(NO_RESULTS_QUERY)
        advanceUntilIdle()

        // Then
        assertEquals(SearchContent.Empty(NO_RESULTS_QUERY), content)
    }

    @Test
    fun `GIVEN a failure WHEN searched THEN Error with its message and recovery`() = runTest {
        // Given
        repository.searchResult = Outcome.Failure(DataError.Server(SERVER_ERROR))
        subscribe()

        // When
        type(QUERY)
        advanceUntilIdle()

        // Then
        assertEquals(SearchContent.Error(DataError.Server(SERVER_ERROR).toErrorUi()), content)
    }

    @Test
    fun `GIVEN results WHEN searched THEN Success with rows in order`() = runTest {
        // Given
        val shows = listOf(aShow(id = FIRST_ID), aShow(id = SECOND_ID))
        repository.searchResult = Outcome.Success(shows)
        subscribe()

        // When
        type(QUERY)
        advanceUntilIdle()

        // Then
        val ids = assertIs<SearchContent.Success>(content).shows.map { it.id }
        assertEquals(listOf(FIRST_ID, SECOND_ID), ids)
    }

    @Test
    fun `GIVEN a fast answer WHEN Retry THEN Loading is never shown`() = runTest {
        // Given: an error on screen
        repository.searchResult = Outcome.Failure(DataError.Server(SERVER_ERROR))
        val contents = subscribe()
        type(QUERY)
        advanceUntilIdle()
        repository.searchResult = Outcome.Success(listOf(aShow()))
        repository.searchDelayMs = mapOf(QUERY to FAST_MS)
        val beforeRetry = contents.size

        // When
        viewModel.onEvent(SearchEvent.Retry)
        advanceUntilIdle()

        // Then: the error gives way to the results, without a skeleton flash
        assertFalse(SearchContent.Loading in contents.drop(beforeRetry))
        assertIs<SearchContent.Success>(content)
    }

    @Test
    fun `GIVEN a slow answer WHEN Retry THEN the error stays 150 ms, then Loading, then Success`() =
        runTest {
            // Given
            repository.searchResult = Outcome.Failure(DataError.Server(SERVER_ERROR))
            subscribe()
            type(QUERY)
            advanceUntilIdle()
            repository.searchResult = Outcome.Success(listOf(aShow()))
            repository.searchDelayMs = mapOf(QUERY to SLOW_MS)

            // When
            viewModel.onEvent(SearchEvent.Retry)
            advanceTimeBy(LOADING_DELAY_MS - 1)
            runCurrent()
            val justBefore = content
            advanceTimeBy(2)
            runCurrent()
            val justAfter = content
            advanceUntilIdle()

            // Then
            assertIs<SearchContent.Error>(justBefore)
            assertEquals(SearchContent.Loading, justAfter)
            assertIs<SearchContent.Success>(content)
        }

    @Test
    fun `GIVEN an error WHEN keyboard Search on the same query THEN it retries`() = runTest {
        // Given
        repository.searchResult = Outcome.Failure(DataError.Network)
        subscribe()
        type(QUERY)
        advanceUntilIdle()
        repository.searchResult = Outcome.Success(listOf(aShow()))

        // When
        viewModel.onEvent(SearchEvent.Submitted)
        advanceUntilIdle()

        // Then
        assertEquals(listOf(QUERY, QUERY), repository.searchedQueries)
        assertIs<SearchContent.Success>(content)
    }

    @Test
    fun `GIVEN a failure WHEN Retry THEN the same query is searched again`() = runTest {
        // Given
        repository.searchResult = Outcome.Failure(DataError.Network)
        subscribe()
        type(QUERY)
        advanceUntilIdle()
        repository.searchResult = Outcome.Success(listOf(aShow()))

        // When
        viewModel.onEvent(SearchEvent.Retry)
        advanceUntilIdle()

        // Then
        assertEquals(listOf(QUERY, QUERY), repository.searchedQueries)
        assertIs<SearchContent.Success>(content)
    }

    @Test
    fun `GIVEN a network error WHEN back online THEN it retries by itself`() = runTest {
        // Given
        repository.searchResult = Outcome.Failure(DataError.Network)
        subscribe()
        type(QUERY)
        advanceUntilIdle()
        repository.searchResult = Outcome.Success(listOf(aShow()))

        // When
        networkMonitor.setOnline(false)
        runCurrent()
        networkMonitor.setOnline(true)
        advanceUntilIdle()

        // Then
        assertEquals(listOf(QUERY, QUERY), repository.searchedQueries)
        assertIs<SearchContent.Success>(content)
    }

    @Test
    fun `GIVEN a network error and no observer WHEN the connection returns THEN no request`() =
        runTest {
            // Given: the screen saw the error, then left more than 5 s ago (state no longer shared)
            repository.searchResult = Outcome.Failure(DataError.Network)
            val screen = launch { viewModel.state.collect {} }
            runCurrent()
            type(QUERY)
            advanceUntilIdle()
            screen.cancel()
            advanceTimeBy(UPSTREAM_STOPPED_MS)
            repository.searchResult = Outcome.Success(listOf(aShow()))

            // When
            networkMonitor.setOnline(false)
            runCurrent()
            networkMonitor.setOnline(true)
            advanceUntilIdle()

            // Then
            assertEquals(listOf(QUERY), repository.searchedQueries)
        }

    @Test
    fun `GIVEN a network error and the connection back while away WHEN observed again THEN one retry`() =
        runTest {
            // Given: the error seen, the screen left, and the connection back while nobody watched
            repository.searchResult = Outcome.Failure(DataError.Network)
            val screen = launch { viewModel.state.collect {} }
            runCurrent()
            type(QUERY)
            advanceUntilIdle()
            screen.cancel()
            advanceTimeBy(UPSTREAM_STOPPED_MS)
            networkMonitor.setOnline(false)
            runCurrent()
            networkMonitor.setOnline(true)
            runCurrent()
            repository.searchResult = Outcome.Success(listOf(aShow()))

            // When: the user comes back
            subscribe()
            advanceUntilIdle()

            // Then: the screen's promise ("we'll try again when you're back online") is kept
            assertEquals(listOf(QUERY, QUERY), repository.searchedQueries)
            assertIs<SearchContent.Success>(content)
        }

    @Test
    fun `GIVEN a network error while online WHEN nothing changes THEN no extra request`() =
        runTest {
            // Given: the error happens before the monitor's first value (the current state) arrives
            repository.searchResult = Outcome.Failure(DataError.Network)
            viewModel = createViewModel(SavedStateHandle(mapOf(KEY_QUERY to QUERY)))

            // When
            subscribe()
            advanceUntilIdle()

            // Then
            assertEquals(listOf(QUERY), repository.searchedQueries)
        }

    @Test
    fun `GIVEN a server error WHEN the device is back online THEN no automatic retry`() = runTest {
        // Given
        repository.searchResult = Outcome.Failure(DataError.Server(SERVER_ERROR))
        subscribe()
        type(QUERY)
        advanceUntilIdle()

        // When
        networkMonitor.setOnline(false)
        runCurrent()
        networkMonitor.setOnline(true)
        advanceUntilIdle()

        // Then
        assertEquals(listOf(QUERY), repository.searchedQueries)
    }

    @Test
    fun `GIVEN a saved query WHEN recreated THEN it starts loading, never the top-rated list`() =
        runTest {
            // When
            viewModel = createViewModel(SavedStateHandle(mapOf(KEY_QUERY to QUERY)))

            // Then: the in-memory cache died with the process, so a request is certain
            assertEquals(SearchContent.Loading, content)
        }

    @Test
    fun `GIVEN a saved one-character query WHEN recreated THEN TooShort`() = runTest {
        // When
        viewModel = createViewModel(SavedStateHandle(mapOf(KEY_QUERY to ONE_CHARACTER)))

        // Then
        assertEquals(SearchContent.TooShort, content)
    }

    @Test
    fun `GIVEN a saved query WHEN recreated THEN shown and searched at once, only once`() =
        runTest {
            // Given
            repository.searchResult = Outcome.Success(listOf(aShow()))
            viewModel = createViewModel(SavedStateHandle(mapOf(KEY_QUERY to QUERY)))

            // When
            subscribe()
            val immediately = repository.searchedQueries.toList()
            advanceUntilIdle()

            // Then: no 350 ms of top-rated list over a query the user already typed
            assertEquals(QUERY, viewModel.query.text.toString())
            assertEquals(QUERY, state.query)
            assertEquals(listOf(QUERY), immediately)
            assertEquals(listOf(QUERY), repository.searchedQueries)
        }

    @Test
    fun `GIVEN first launch WHEN created THEN Loading, the index is the only request`() = runTest {
        // Then: no cache yet, so a request is certain (spec R4)
        assertEquals(SearchContent.Loading, content)

        // When
        subscribe()
        advanceUntilIdle()

        // Then
        assertEquals(1, repository.indexRequests)
        assertEquals(emptyList(), repository.searchedQueries)
    }

    @Test
    fun `GIVEN first launch WHEN started THEN the top-rated list at once, no debounce`() = runTest {
        // Given
        repository.indexResult =
            Outcome.Success(listOf(aShow(id = FIRST_ID), aShow(id = SECOND_ID)))

        // When
        subscribe()

        // Then: already there, before any debounce could elapse
        assertEquals(
            listOf(FIRST_ID, SECOND_ID),
            assertIs<SearchContent.TopRated>(content).shows.map {
                it.id
            }
        )
    }

    @Test
    fun `GIVEN search results WHEN the field is cleared THEN the top-rated list again`() = runTest {
        // Given
        repository.indexResult = Outcome.Success(listOf(aShow(id = SECOND_ID)))
        repository.searchResult = Outcome.Success(listOf(aShow(id = FIRST_ID)))
        subscribe()
        type(QUERY)
        advanceUntilIdle()

        // When
        type(EMPTY_QUERY)
        advanceUntilIdle()

        // Then
        assertEquals(
            listOf(SECOND_ID),
            assertIs<SearchContent.TopRated>(content).shows.map {
                it.id
            }
        )
    }

    @Test
    fun `GIVEN a failed top-rated load WHEN Retry THEN loaded again`() = runTest {
        // Given
        repository.indexResult = Outcome.Failure(DataError.Server(SERVER_ERROR))
        subscribe()
        advanceUntilIdle()
        assertEquals(SearchContent.Error(DataError.Server(SERVER_ERROR).toErrorUi()), content)
        repository.indexResult = Outcome.Success(listOf(aShow()))

        // When
        viewModel.onEvent(SearchEvent.Retry)
        advanceUntilIdle()

        // Then
        assertEquals(2, repository.indexRequests)
        assertIs<SearchContent.TopRated>(content)
    }

    @Test
    fun `GIVEN a top-rated network error WHEN back online THEN it loads by itself`() = runTest {
        // Given
        repository.indexResult = Outcome.Failure(DataError.Network)
        subscribe()
        advanceUntilIdle()
        repository.indexResult = Outcome.Success(listOf(aShow()))

        // When
        networkMonitor.setOnline(false)
        runCurrent()
        networkMonitor.setOnline(true)
        advanceUntilIdle()

        // Then
        assertEquals(2, repository.indexRequests)
        assertIs<SearchContent.TopRated>(content)
    }

    @Test
    fun `GIVEN typing WHEN the text changes THEN the skeleton at once, until its answer`() =
        runTest {
            // Given
            repository.searchDelayMs = mapOf(QUERY to SLOW_MS)
            repository.searchResult = Outcome.Success(listOf(aShow()))
            subscribe()
            advanceUntilIdle()

            // When
            type(QUERY)
            runCurrent()
            val atOnce = content
            advanceUntilIdle()

            // Then
            assertEquals(SearchContent.Loading, atOnce)
            assertIs<SearchContent.Success>(content)
        }

    @Test
    fun `GIVEN results WHEN the field is cleared THEN the skeleton at once, then the top-rated list`() =
        runTest {
            // Given
            repository.searchResult = Outcome.Success(listOf(aShow()))
            subscribe()
            advanceUntilIdle()
            type(QUERY)
            advanceUntilIdle()
            repository.indexDelayMs = SLOW_MS

            // When
            type(EMPTY_QUERY)
            runCurrent()
            val atOnce = content
            advanceUntilIdle()

            // Then
            assertEquals(SearchContent.Loading, atOnce)
            assertIs<SearchContent.TopRated>(content)
        }

    @Test
    fun `GIVEN a top-rated error WHEN keyboard Search THEN it retries`() = runTest {
        // Given
        repository.indexResult = Outcome.Failure(DataError.Network)
        subscribe()
        advanceUntilIdle()
        repository.indexResult = Outcome.Success(listOf(aShow()))

        // When
        viewModel.onEvent(SearchEvent.Submitted)
        advanceUntilIdle()

        // Then
        assertEquals(2, repository.indexRequests)
        assertIs<SearchContent.TopRated>(content)
    }

    @Test
    fun `GIVEN a saved blank query WHEN recreated THEN Loading, then the top-rated list`() =
        runTest {
            // Given
            repository.indexResult = Outcome.Success(listOf(aShow(id = SECOND_ID)))
            viewModel = createViewModel(SavedStateHandle(mapOf(KEY_QUERY to BLANK_QUERY)))
            assertEquals(SearchContent.Loading, content)

            // When
            subscribe()

            // Then
            assertEquals(
                listOf(SECOND_ID),
                assertIs<SearchContent.TopRated>(content).shows.map {
                    it.id
                }
            )
            assertEquals(emptyList(), repository.searchedQueries)
        }

    @Test
    fun `GIVEN results with posters WHEN they arrive THEN Loading until the posters are ready`() =
        runTest {
            // Given
            repository.searchResult = Outcome.Success(listOf(aShow(posterSmallUrl = POSTER)))
            subscribe()
            advanceUntilIdle()
            imagePreloader.batches.clear()
            imagePreloader.delayMs = SLOW_MS

            // When
            type(QUERY)
            advanceTimeBy(DEBOUNCE_MS + SLOW_MS - 1)
            runCurrent()
            val whilePreloading = content
            advanceUntilIdle()

            // Then
            assertEquals(SearchContent.Loading, whilePreloading)
            assertIs<SearchContent.Success>(content)
            assertEquals(listOf(listOf(POSTER)), imagePreloader.batches)
        }

    @Test
    fun `GIVEN many results WHEN they arrive THEN only the posters of the first 8 rows`() =
        runTest {
            // Given: 10 rows, the second without a poster
            val shows = (1..TEN).map { id ->
                aShow(
                    id = id,
                    posterSmallUrl = (POSTER + id).takeIf {
                        id !=
                            2
                    }
                )
            }
            repository.searchResult = Outcome.Success(shows)
            subscribe()
            advanceUntilIdle()
            imagePreloader.batches.clear()

            // When
            type(QUERY)
            advanceUntilIdle()

            // Then
            val expected = (1..VISIBLE_ROWS).filter { it != 2 }.map { POSTER + it }
            assertEquals(listOf(expected), imagePreloader.batches)
        }

    @Test
    fun `GIVEN a failed search WHEN it arrives THEN nothing is preloaded`() = runTest {
        // Given
        repository.searchResult = Outcome.Failure(DataError.Network)
        subscribe()
        advanceUntilIdle()
        imagePreloader.batches.clear()

        // When
        type(QUERY)
        advanceUntilIdle()

        // Then
        assertEquals(emptyList(), imagePreloader.batches)
    }

    @Test
    fun `GIVEN the top-rated list WHEN it arrives THEN its posters are preloaded too`() = runTest {
        // Given
        repository.indexResult = Outcome.Success(listOf(aShow(posterSmallUrl = POSTER)))

        // When
        subscribe()
        advanceUntilIdle()

        // Then
        assertEquals(listOf(listOf(POSTER)), imagePreloader.batches)
    }

    @Test
    fun `GIVEN results WHEN a show is clicked THEN one NavigateToDetail effect`() = runTest {
        viewModel.effect.test {
            // When
            viewModel.onEvent(SearchEvent.ShowClicked(FIRST_ID, SHOW_NAME))

            // Then
            assertEquals(SearchEffect.NavigateToDetail(FIRST_ID, SHOW_NAME), awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `GIVEN a link no app can open WHEN reported THEN a message effect`() = runTest {
        viewModel.effect.test {
            // When
            viewModel.onEvent(SearchEvent.LinkFailed)

            // Then
            assertEquals(SearchEffect.ShowMessage(R.string.error_no_app_for_link), awaitItem())
        }
    }
}
