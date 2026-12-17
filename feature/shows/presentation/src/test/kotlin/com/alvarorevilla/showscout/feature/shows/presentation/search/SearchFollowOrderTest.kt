package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.feature.shows.testing.FROM_NAME
import com.alvarorevilla.showscout.feature.shows.testing.FROM_QUERY
import com.alvarorevilla.showscout.feature.shows.testing.FakeShowRepository
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Test

/** A load answering inside its own call finds the state on its query, on any main dispatcher. */
class SearchFollowOrderTest {

    private lateinit var repository: FakeShowRepository
    private lateinit var handle: SavedStateHandle
    private lateinit var viewModel: SearchViewModel
    private val states = mutableListOf<SearchState>()

    @After
    fun tearDown() = Dispatchers.resetMain()

    /**
     * Runs [scenario] on a fresh ViewModel for each main dispatcher and answer delay; fails with
     * every combination that broke, by name.
     */
    private fun everywhere(saved: String = BLANK_QUERY, scenario: TestScope.() -> Unit) {
        val failures = mutableMapOf<String, String?>()
        listOf(QUEUED, EAGER).forEach { eager ->
            listOf(NO_DELAY, SLOW_MS).forEach { answerMs ->
                Dispatchers.setMain(
                    if (eager) UnconfinedTestDispatcher() else StandardTestDispatcher()
                )
                try {
                    runTest {
                        start(answerMs, saved)
                        scenario()
                    }
                } catch (e: AssertionError) {
                    failures[listOf(eager, answerMs).joinToString(RUN_SEPARATOR)] = e.message
                }
                Dispatchers.resetMain()
            }
        }
        assertEquals(emptyMap(), failures)
    }

    private fun TestScope.start(answerMs: Long, saved: String) {
        repository = FakeShowRepository().apply {
            searchResultsByQuery = mapOf(
                FROM_QUERY to Outcome.Success(listOf(aShow(name = FROM_NAME))),
                NEWER_QUERY to Outcome.Success(listOf(aShow(name = NEWER_SHOW_NAME)))
            )
            searchDelayMsByQuery = mapOf(FROM_QUERY to answerMs, NEWER_QUERY to answerMs)
            indexResult = Outcome.Success(listOf(aShow(name = HIGHLY_RATED_NAME)))
            indexDelayMs = answerMs
        }
        handle = SavedStateHandle(mapOf(KEY_QUERY to saved))
        viewModel = searchViewModel(repository, handle)
        states.clear()
        // Unconfined: records each state as the screen gets it, none conflated away.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.collect { states += it }
        }
        advanceUntilIdle()
    }

    /** A write to the field, not applied yet: Compose applies it at the next frame. */
    private fun write(text: String) = viewModel.searchField.setTextAndPlaceCursorAtEnd(text)

    private fun TestScope.writeAndApply(text: String) {
        write(text)
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()
    }

    private fun shownNames(): List<String> = viewModel.state.value.content.shownNames()

    @Test
    fun `GIVEN results WHEN the field is cleared THEN the highly rated list, no detour, once`() =
        everywhere {
            // Given
            writeAndApply(FROM_QUERY)
            val shownBefore = shownNames()
            val before = states.size

            // When
            writeAndApply(BLANK_QUERY)

            // Then: every later state and the saved copy are the blank field's; one more list load
            assertEquals(listOf(FROM_NAME), shownBefore)
            assertEquals(
                listOf(BLANK_QUERY),
                states.drop(before).map(SearchState::query).distinct()
            )
            assertEquals(listOf(HIGHLY_RATED_NAME), shownNames())
            assertEquals(INDEX_REQUESTS_AFTER_RELOAD, repository.indexRequestCount)
            assertEquals(BLANK_QUERY, handle[KEY_QUERY])
        }

    @Test
    fun `GIVEN results WHEN cleared and Search before the apply THEN the highly rated list`() =
        everywhere {
            // Given
            writeAndApply(FROM_QUERY)

            // When
            write(BLANK_QUERY)
            viewModel.onEvent(SearchEvent.Submitted)
            Snapshot.sendApplyNotifications()
            advanceUntilIdle()

            // Then
            assertIs<SearchContent.HighlyRated>(viewModel.state.value.content)
            assertEquals(INDEX_REQUESTS_AFTER_RELOAD, repository.indexRequestCount)
        }

    @Test
    fun `GIVEN results WHEN a space and Search before the apply THEN the highly rated list`() =
        everywhere {
            // Given
            writeAndApply(FROM_QUERY)

            // When
            write(BLANK_TEXT)
            viewModel.onEvent(SearchEvent.Submitted)
            Snapshot.sendApplyNotifications()
            advanceUntilIdle()

            // Then
            assertEquals(BLANK_QUERY, viewModel.state.value.query)
            assertIs<SearchContent.HighlyRated>(viewModel.state.value.content)
        }

    @Test
    fun `GIVEN results WHEN a new text and Search before the apply THEN its results`() =
        everywhere {
            // Given
            writeAndApply(FROM_QUERY)

            // When
            write(NEWER_QUERY)
            viewModel.onEvent(SearchEvent.Submitted)
            Snapshot.sendApplyNotifications()
            advanceUntilIdle()

            // Then: searched once, at once, and shown
            assertEquals(listOf(FROM_QUERY, NEWER_QUERY), repository.searchedQueries)
            assertEquals(listOf(NEWER_SHOW_NAME), shownNames())
        }

    @Test
    fun `GIVEN a saved text WHEN recreated THEN searched once and shown`() =
        everywhere(saved = FROM_QUERY + TRAILING_SPACE) {
            // Then: the restored text, normalized, searched once at start, its results shown
            assertEquals(listOf(FROM_QUERY), repository.searchedQueries)
            assertEquals(listOf(FROM_NAME), shownNames())
            assertEquals(FROM_QUERY + TRAILING_SPACE, viewModel.searchField.text.toString())
        }

    @Test
    fun `GIVEN the highly rated list WHEN Retry THEN loaded again and shown, never stuck`() =
        everywhere {
            // When
            viewModel.onEvent(SearchEvent.RetryClicked)
            advanceUntilIdle()

            // Then
            assertEquals(listOf(HIGHLY_RATED_NAME), shownNames())
            assertEquals(INDEX_REQUESTS_AFTER_RELOAD, repository.indexRequestCount)
        }

    private companion object {
        const val BLANK_TEXT = "  "
        const val TRAILING_SPACE = " "
        const val NEWER_QUERY = "lost"
        const val NEWER_SHOW_NAME = "Lost"
        const val HIGHLY_RATED_NAME = "TOP"

        /** The start screen's load, then one more. */
        const val INDEX_REQUESTS_AFTER_RELOAD = 2

        /** An answer that needs no suspension: the whole load runs inside the call. */
        const val NO_DELAY = 0L
        const val SLOW_MS = 500L
        const val QUEUED = false
        const val EAGER = true
        const val RUN_SEPARATOR = "/"
    }
}
