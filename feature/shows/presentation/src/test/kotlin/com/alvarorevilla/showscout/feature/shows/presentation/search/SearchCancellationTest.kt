package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.architecture.presentation.LOADING_DELAY_MS
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * The cancellation requirement, in one place: a new text or a Retry cancels the request
 * in flight at once (asserted on the repository's `cancelledQueries`, not inferred from the state);
 * keyboard Search and a reconnection run the field's text, never an older one; and the reducer
 * drops any result that is not the field's, so an older answer never reaches the screen.
 */
class SearchCancellationTest : SearchViewModelTestBase() {
    @Test
    fun `GIVEN a slow search WHEN a newer query arrives THEN only newer results`() = runTest {
        // Given
        repository.searchDelayMsByQuery = mapOf(QUERY to SLOW_MS)
        repository.searchResultsByQuery = mapOf(
            QUERY to Outcome.Success(listOf(aShow(name = SHOW_NAME))),
            NEWER_QUERY to Outcome.Success(listOf(aShow(name = NEWER_SHOW_NAME)))
        )
        val contents = subscribe()
        type(QUERY)
        advanceTimeBy(DEBOUNCE_MS + LOADING_DELAY_MS + 1)

        // When
        type(NEWER_QUERY)
        advanceUntilIdle()

        // Then: the old search started, was cancelled, and its result never reached the screen
        assertEquals(listOf(QUERY, NEWER_QUERY), repository.searchedQueries)
        assertEquals(listOf(QUERY), repository.cancelledQueries)
        assertEquals(NEWER_SHOW_NAME, assertIs<SearchContent.Success>(content).shows.single().name)
        val successes = contents.filterIsInstance<SearchContent.Success>()
        val shownNames = successes.map { it.shows.single().name }
        assertTrue(SHOW_NAME !in shownNames)
    }

    @Test
    fun `GIVEN a typed query WHEN keyboard Search THEN searched at once and only once`() = runTest {
        // Given
        repository.defaultSearchResult = Outcome.Success(listOf(aShow()))
        subscribe()
        type(QUERY)

        // When
        viewModel.onEvent(SearchEvent.Submitted)
        runCurrent()
        val immediately = repository.searchedQueries.toList()
        advanceUntilIdle()

        // Then: the debounce firing later does not search it again
        assertEquals(listOf(QUERY), immediately)
        assertEquals(listOf(QUERY), repository.searchedQueries)
    }

    @Test
    fun `GIVEN a slow retry WHEN Retry again THEN only the last attempt counts`() = runTest {
        // Given
        repository.defaultSearchResult = Outcome.Failure(DataError.Network)
        subscribe()
        type(QUERY)
        advanceUntilIdle()
        repository.searchDelayMsByQuery = mapOf(QUERY to SLOW_MS)
        repository.defaultSearchResult = Outcome.Success(listOf(aShow()))
        viewModel.onEvent(SearchEvent.RetryClicked)
        advanceTimeBy(FAST_MS)

        // When
        viewModel.onEvent(SearchEvent.RetryClicked)
        advanceTimeBy(SLOW_MS - 1)
        runCurrent()
        val whileSecondRuns = content
        advanceUntilIdle()

        // Then: the first retry was cancelled; its answer would have arrived by now
        assertEquals(listOf(QUERY), repository.cancelledQueries)
        assertEquals(SearchContent.Loading, whileSecondRuns)
        assertEquals(listOf(QUERY, QUERY, QUERY), repository.searchedQueries)
        assertIs<SearchContent.Success>(content)
    }

    @Test
    fun `GIVEN a slow highly rated load WHEN a query is typed THEN only the search results show`() =
        runTest {
            // Given
            repository.indexDelayMs = SLOW_MS
            repository.indexResult = Outcome.Success(listOf(aShow(id = SECOND_ID)))
            repository.defaultSearchResult = Outcome.Success(listOf(aShow(id = FIRST_ID)))
            val contents = subscribe()

            // When
            type(QUERY)
            advanceUntilIdle()

            // Then: the load was cancelled; its list never reached the screen
            assertEquals(1, repository.cancelledIndexRequestCount)
            val ids = assertIs<SearchContent.Success>(content).shows.map(ShowUiModel::id)
            assertEquals(listOf(FIRST_ID), ids)
            assertTrue(contents.none { it is SearchContent.HighlyRated })
        }

    @Test
    fun `GIVEN a slow search WHEN the field is cleared THEN only the highly rated list shows`() =
        runTest {
            // Given
            repository.searchDelayMsByQuery = mapOf(QUERY to SLOW_MS)
            repository.defaultSearchResult = Outcome.Success(listOf(aShow(id = FIRST_ID)))
            repository.indexResult = Outcome.Success(listOf(aShow(id = SECOND_ID)))
            val contents = subscribe()
            type(QUERY)
            advanceTimeBy(DEBOUNCE_MS + LOADING_DELAY_MS + 1)

            // When
            type(EMPTY_QUERY)
            advanceUntilIdle()

            // Then: the search was cancelled; its results never reached the screen
            val ids = assertIs<SearchContent.HighlyRated>(content).shows.map(ShowUiModel::id)
            assertEquals(listOf(SECOND_ID), ids)
            assertTrue(contents.none { it is SearchContent.Success })
        }

    @Test
    fun `GIVEN slow posters WHEN a newer query arrives THEN the wait is cancelled, new results`() =
        runTest {
            // Given
            repository.searchResultsByQuery = mapOf(
                QUERY to Outcome.Success(listOf(aShow(name = SHOW_NAME, posterSmallUrl = POSTER))),
                NEWER_QUERY to Outcome.Success(listOf(aShow(name = NEWER_SHOW_NAME)))
            )
            val contents = subscribe()
            advanceUntilIdle()
            imagePreloader.delayMs = SLOW_MS
            type(QUERY)
            advanceTimeBy(DEBOUNCE_MS + FAST_MS)

            // When
            imagePreloader.delayMs = NO_DELAY
            type(NEWER_QUERY)
            advanceUntilIdle()

            // Then: the older results never reached the screen
            assertEquals(
                NEWER_SHOW_NAME,
                assertIs<SearchContent.Success>(content).shows.single().name
            )
            val shownNames = contents.filterIsInstance<SearchContent.Success>()
                .map { it.shows.single().name }
            assertTrue(SHOW_NAME !in shownNames)
        }

    @Test
    fun `GIVEN a running search WHEN the text changes THEN cancelled at once, never shown`() =
        runTest {
            // Given: "from" is being searched and answers 200 ms after its debounce
            repository.searchDelayMsByQuery = mapOf(QUERY to RUNNING_MS)
            repository.searchResultsByQuery = mapOf(
                QUERY to Outcome.Success(listOf(aShow(name = SHOW_NAME))),
                NEWER_QUERY to Outcome.Success(listOf(aShow(name = NEWER_SHOW_NAME)))
            )
            val states = subscribeStates()
            type(QUERY)
            advanceTimeBy(DEBOUNCE_MS + TYPING_GAP_MS)

            // When: a new text while "from" is still running, before its own debounce ends
            type(NEWER_QUERY)
            runCurrent()

            // Then: "from" was cancelled by the keystroke, and its results never showed
            assertEquals(listOf(QUERY), repository.cancelledQueries)
            advanceUntilIdle()
            assertTrue(states.none { it.shows().contains(SHOW_NAME) })
            assertEquals(listOf(NEWER_SHOW_NAME), state.shows())
        }

    @Test
    fun `GIVEN the highly rated list loading WHEN a query is typed THEN the list never shows`() =
        runTest {
            // Given
            repository.indexDelayMs = RUNNING_MS
            repository.indexResult = Outcome.Success(listOf(aShow(id = SECOND_ID)))
            repository.defaultSearchResult = Outcome.Success(listOf(aShow(id = FIRST_ID)))
            val states = subscribeStates()

            // When: typed before the list arrives
            advanceTimeBy(TYPING_GAP_MS)
            type(QUERY)
            advanceUntilIdle()

            // Then
            assertEquals(1, repository.cancelledIndexRequestCount)
            assertTrue(states.none { it.query == QUERY && it.content is SearchContent.HighlyRated })
            assertIs<SearchContent.Success>(content)
        }

    @Test
    fun `GIVEN an error WHEN a new query is typed and searched THEN only the new one, at once`() =
        runTest {
            // Given
            repository.searchResultsByQuery = mapOf(QUERY to Outcome.Failure(DataError.Network))
            subscribe()
            type(QUERY)
            advanceUntilIdle()

            // When: Search before the new text's debounce
            type(NEWER_QUERY)
            viewModel.onEvent(SearchEvent.Submitted)
            runCurrent()

            // Then: the new text is searched now; the failed one is not re-run
            assertEquals(listOf(QUERY, NEWER_QUERY), repository.searchedQueries)
            advanceUntilIdle()
            assertEquals(listOf(QUERY, NEWER_QUERY), repository.searchedQueries)
        }

    @Test
    fun `GIVEN an error and a new text waiting WHEN back online THEN the old query is not run`() =
        runTest {
            // Given
            repository.searchResultsByQuery = mapOf(QUERY to Outcome.Failure(DataError.Network))
            subscribe()
            type(QUERY)
            advanceUntilIdle()
            type(NEWER_QUERY)
            runCurrent()

            // When: the connection returns during the new text's debounce
            networkMonitor.reconnect(this)
            advanceUntilIdle()

            // Then
            assertEquals(listOf(QUERY, NEWER_QUERY), repository.searchedQueries)
        }

    @Test
    fun `GIVEN an error and a text not yet followed WHEN Retry THEN the new text at once`() =
        runTest {
            // Given: the field changed, but its snapshot has not reached the ViewModel yet
            repository.searchResultsByQuery = mapOf(QUERY to Outcome.Failure(DataError.Network))
            subscribe()
            type(QUERY)
            advanceUntilIdle()
            type(NEWER_QUERY)

            // When
            viewModel.onEvent(SearchEvent.RetryClicked)
            runCurrent()

            // Then: Retry reads the field, and runs it without the debounce
            assertEquals(listOf(QUERY, NEWER_QUERY), repository.searchedQueries)
        }

    @Test
    fun `GIVEN an error and a text not yet followed WHEN Retry THEN the failed one never reruns`() =
        runTest {
            // Given: the field changed, but its snapshot has not reached the ViewModel yet
            repository.searchResultsByQuery = mapOf(QUERY to Outcome.Failure(DataError.Network))
            subscribe()
            type(QUERY)
            advanceUntilIdle()
            type(NEWER_QUERY)

            // When
            viewModel.onEvent(SearchEvent.RetryClicked)
            advanceUntilIdle()

            // Then
            assertEquals(listOf(QUERY, NEWER_QUERY), repository.searchedQueries)
        }

    @Test
    fun `GIVEN an error and a slow text not yet followed WHEN Retry THEN Loading, then results`() =
        runTest {
            // Given: the field changed, but its snapshot has not reached the ViewModel yet
            repository.searchResultsByQuery = mapOf(
                QUERY to Outcome.Failure(DataError.Network),
                NEWER_QUERY to Outcome.Success(listOf(aShow(name = NEWER_SHOW_NAME)))
            )
            repository.searchDelayMsByQuery = mapOf(NEWER_QUERY to SLOW_MS)
            subscribe()
            type(QUERY)
            advanceUntilIdle()
            type(NEWER_QUERY)

            // When
            viewModel.onEvent(SearchEvent.RetryClicked)
            runCurrent()
            val whileWaiting = content
            advanceUntilIdle()

            // Then: the error never stays under the new text
            assertEquals(SearchContent.Loading, whileWaiting)
            val shown = assertIs<SearchContent.Success>(content).shows.single().name
            assertEquals(NEWER_SHOW_NAME, shown)
        }

    @Test
    fun `GIVEN results WHEN another query is typed THEN they disappear at once`() = runTest {
        // Given
        repository.defaultSearchResult = Outcome.Success(listOf(aShow(name = SHOW_NAME)))
        subscribe()
        type(QUERY)
        advanceUntilIdle()

        // When: no time passes, nothing searched yet
        type(NEWER_QUERY)
        runCurrent()

        // Then
        assertEquals(SearchContent.Loading, content)
    }

    @Test
    fun `GIVEN results WHEN cut to one character THEN they disappear at once`() = runTest {
        // Given
        repository.defaultSearchResult = Outcome.Success(listOf(aShow(name = SHOW_NAME)))
        subscribe()
        type(QUERY)
        advanceUntilIdle()

        // When
        type(ONE_CHARACTER)
        runCurrent()

        // Then
        assertEquals(SearchContent.TooShort, content)
    }

    @Test
    fun `GIVEN results WHEN a trailing space is typed THEN nothing restarts`() = runTest {
        // Given
        repository.defaultSearchResult = Outcome.Success(listOf(aShow(name = SHOW_NAME)))
        subscribe()
        type(QUERY)
        advanceUntilIdle()

        // When
        type(QUERY + SPACE)
        advanceUntilIdle()

        // Then
        assertEquals(listOf(QUERY), repository.searchedQueries)
        assertEquals(listOf(SHOW_NAME), state.shows())
    }

    @Test
    fun `GIVEN a new text WHEN an older result arrives THEN the reducer drops it`() = runTest {
        // Given: "from" is answered at the very instant "lost" is typed. Time stops just before the
        // answer runs; the typing is queued behind it, so the answer is already buffered on its way
        // to the reducer when `flatMapLatest` cancels the search, as can happen on a device.
        repository.searchDelayMsByQuery = mapOf(QUERY to SLOW_MS)
        repository.searchResultsByQuery =
            mapOf(QUERY to Outcome.Success(listOf(aShow(name = SHOW_NAME))))
        val states = subscribeStates()
        advanceUntilIdle()
        type(QUERY)
        advanceTimeBy(DEBOUNCE_MS + SLOW_MS)

        // When
        launch { type(NEWER_QUERY) }
        advanceUntilIdle()

        // Then: "from" answered (it was not cancelled), yet its shows never reached the screen
        assertTrue(QUERY !in repository.cancelledQueries)
        assertTrue(states.none { it.shows() == listOf(SHOW_NAME) })
        assertEquals(NEWER_QUERY, state.query)
    }

    @Test
    fun `GIVEN a new text WHEN an older failure arrives THEN it is never shown`() = runTest {
        // Given: "from" fails at the very instant "lost" is typed, as in the test above
        repository.searchDelayMsByQuery = mapOf(QUERY to SLOW_MS)
        repository.searchResultsByQuery = mapOf(
            QUERY to Outcome.Failure(DataError.Network),
            NEWER_QUERY to Outcome.Success(listOf(aShow(name = NEWER_SHOW_NAME)))
        )
        val states = subscribeStates()
        advanceUntilIdle()
        type(QUERY)
        advanceTimeBy(DEBOUNCE_MS + SLOW_MS)

        // When
        launch { type(NEWER_QUERY) }
        advanceUntilIdle()

        // Then: "from" failed (it was not cancelled), yet no error reached the screen
        assertTrue(QUERY !in repository.cancelledQueries)
        assertTrue(states.none { it.content is SearchContent.Error })
        assertEquals(listOf(NEWER_SHOW_NAME), state.shows())
    }

    @Test
    fun `GIVEN a text typed before its apply WHEN an older answer arrives THEN never shown`() =
        runTest {
            // Given: "from" answers at the instant "lost" is typed; each state is checked as it is
            // emitted, against the field at that moment
            repository.searchDelayMsByQuery = mapOf(QUERY to SLOW_MS)
            repository.searchResultsByQuery =
                mapOf(QUERY to Outcome.Success(listOf(aShow(name = SHOW_NAME))))
            val mismatches = mutableListOf<String>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.state.collect { emitted ->
                    val field = viewModel.searchField.text.toString()
                    if (emitted.shows() == listOf(SHOW_NAME) && field != QUERY) mismatches += field
                }
            }
            advanceUntilIdle()
            type(QUERY)
            advanceTimeBy(DEBOUNCE_MS + SLOW_MS)

            // When: the field already holds "lost", but its snapshot apply has not been sent yet
            // (Compose sends it at the next frame), and the answer to "from" arrives now
            viewModel.searchField.setTextAndPlaceCursorAtEnd(NEWER_QUERY)
            runCurrent()
            Snapshot.sendApplyNotifications()
            advanceUntilIdle()

            // Then: the answer is read with the field, so it is dropped, never shown under "lost"
            assertEquals(emptyList(), mismatches)
            assertEquals(NEWER_QUERY, state.query)
        }

    @Test
    fun `GIVEN results WHEN keyboard Search on the same text THEN no new request`() = runTest {
        // Given
        repository.defaultSearchResult = Outcome.Success(listOf(aShow(name = SHOW_NAME)))
        subscribe()
        type(QUERY)
        advanceUntilIdle()

        // When
        viewModel.onEvent(SearchEvent.Submitted)
        advanceUntilIdle()

        // Then
        assertEquals(listOf(QUERY), repository.searchedQueries)
        assertEquals(listOf(SHOW_NAME), state.shows())
    }

    @Test
    fun `GIVEN results WHEN a second inner space is typed THEN nothing restarts`() = runTest {
        // Given
        repository.defaultSearchResult = Outcome.Success(listOf(aShow(name = SHOW_NAME)))
        subscribe()
        type(TWO_WORDS)
        advanceUntilIdle()

        // When: the same search once normalized (`SearchQuery` collapses the spaces)
        type(TWO_WORDS_SPACED)
        runCurrent()

        // Then: no skeleton flash, no new request
        assertEquals(listOf(SHOW_NAME), state.shows())
        advanceUntilIdle()
        assertEquals(listOf(TWO_WORDS), repository.searchedQueries)
    }

    @Test
    fun `GIVEN a Retry WHEN a trailing space is typed THEN nothing restarts`() = runTest {
        // Given
        repository.defaultSearchResult = Outcome.Failure(DataError.Network)
        subscribe()
        type(QUERY)
        advanceUntilIdle()
        repository.defaultSearchResult = Outcome.Success(listOf(aShow(name = SHOW_NAME)))
        viewModel.onEvent(SearchEvent.RetryClicked)
        advanceUntilIdle()

        // When
        type(QUERY + SPACE)
        advanceUntilIdle()

        // Then
        assertEquals(listOf(QUERY, QUERY), repository.searchedQueries)
        assertEquals(listOf(SHOW_NAME), state.shows())
    }

    @Test
    fun `GIVEN results WHEN the text goes back to it and Search is pressed THEN searched now`() =
        runTest {
            // Given: "from" searched, then edited to "fro" and back
            repository.defaultSearchResult = Outcome.Success(listOf(aShow(name = SHOW_NAME)))
            subscribe()
            type(QUERY)
            advanceUntilIdle()
            type(QUERY.dropLast(1))
            runCurrent()
            type(QUERY)
            runCurrent()

            // When: Search during the new debounce
            viewModel.onEvent(SearchEvent.Submitted)
            runCurrent()

            // Then: a new load of the same text, not mistaken for the one that already ran
            assertEquals(listOf(QUERY, QUERY), repository.searchedQueries)
        }

    @Test
    fun `GIVEN results WHEN the text goes and comes back in two frames THEN its results again`() =
        runTest {
            // Given
            repository.defaultSearchResult = Outcome.Success(listOf(aShow(name = SHOW_NAME)))
            subscribe()
            type(QUERY)
            advanceUntilIdle()

            // When: two keystrokes the pipeline sees one by one, ending on the text already loaded
            type(QUERY.dropLast(1))
            runCurrent()
            type(QUERY)
            advanceUntilIdle()

            // Then: the results of that text come back; the skeleton of the edit does not stay
            assertEquals(listOf(SHOW_NAME), state.shows())
        }

    @Test
    fun `GIVEN Search on a new text WHEN the old one is back in one frame THEN it is searched`() =
        runTest {
            // Given: "from" searched and shown; "lost" typed and sent by keyboard Search at once
            repository.searchResultsByQuery = mapOf(
                QUERY to Outcome.Success(listOf(aShow(name = SHOW_NAME))),
                NEWER_QUERY to Outcome.Success(listOf(aShow(name = NEWER_SHOW_NAME)))
            )
            subscribe()
            type(QUERY)
            advanceUntilIdle()
            type(NEWER_QUERY)
            viewModel.onEvent(SearchEvent.Submitted)

            // When: back to "from" before the next snapshot apply, so the field's reader never
            // sees "lost": its last text and the new one are both "from"
            viewModel.searchField.setTextAndPlaceCursorAtEnd(QUERY)
            Snapshot.sendApplyNotifications()
            advanceUntilIdle()

            // Then: "from" is searched again (last) and its results show; no skeleton left under
            // it. "lost" may never start: "from" replaces it before its load is collected.
            assertEquals(QUERY, repository.searchedQueries.last())
            assertEquals(2, repository.searchedQueries.count { it == QUERY })
            assertEquals(QUERY, state.query)
            assertEquals(listOf(SHOW_NAME), state.shows())
        }
}
