package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.testing.TestNetworkMonitor
import com.alvarorevilla.showscout.feature.shows.domain.usecase.GetHighlyRatedShowsUseCase
import com.alvarorevilla.showscout.feature.shows.domain.usecase.SearchShowsUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.FakeImagePreloader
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

/**
 * The order in which the ViewModel follows the field, on every main dispatcher and answer speed:
 * queued or eager (`Dispatchers.Main.immediate` on a phone, where a load runs inside the call that
 * asked for it), and an answer that suspends or one that needs no suspension at all (a cached list,
 * posters in memory). A load answering inside the call that started it must still find the state
 * on its query, and keyboard Search after any write must never leave the skeleton for good.
 */
class SearchFollowOrderTest {

    private lateinit var repository: FakeShowRepository
    private lateinit var handle: SavedStateHandle
    private lateinit var viewModel: SearchViewModel
    private lateinit var states: MutableList<SearchState>

    @After
    fun tearDown() = Dispatchers.resetMain()

    /**
     * Runs [scenario] on a fresh ViewModel for each main dispatcher and answer delay; fails with
     * every combination that broke, by name.
     */
    private fun everywhere(saved: String = EMPTY_QUERY, scenario: TestScope.() -> Unit) {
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
                QUERY to Outcome.Success(listOf(aShow(name = SHOW_NAME))),
                NEWER_QUERY to Outcome.Success(listOf(aShow(name = NEWER_SHOW_NAME)))
            )
            searchDelayMsByQuery = mapOf(QUERY to answerMs, NEWER_QUERY to answerMs)
            indexResult = Outcome.Success(listOf(aShow(name = HIGHLY_RATED_NAME)))
            indexDelayMs = answerMs
        }
        handle = SavedStateHandle(mapOf(KEY_QUERY to saved))
        viewModel = SearchViewModel(
            handle,
            SearchShowsUseCase(repository),
            GetHighlyRatedShowsUseCase(repository),
            TestNetworkMonitor(),
            FakeImagePreloader()
        )
        states = mutableListOf()
        // Unconfined: records each state as the screen gets it, none conflated away.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.collect { states += it }
        }
        advanceUntilIdle()
    }

    /** A write to the field, not applied yet: Compose applies it at the next frame. */
    private fun write(text: String) = viewModel.query.setTextAndPlaceCursorAtEnd(text)

    private fun TestScope.writeAndApply(text: String) {
        write(text)
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()
    }

    private fun shownNames(): List<String> = when (val content = viewModel.state.value.content) {
        is SearchContent.Success -> content.shows.map(ShowUiModel::name)
        is SearchContent.HighlyRated -> content.shows.map(ShowUiModel::name)
        else -> emptyList()
    }

    @Test
    fun `GIVEN results WHEN the field is cleared THEN the highly rated list, no detour, once`() =
        everywhere {
            // Given
            writeAndApply(QUERY)
            assertEquals(listOf(SHOW_NAME), shownNames())
            val before = states.size

            // When
            writeAndApply(EMPTY_QUERY)

            // Then: every state after the clear is the blank field's, the list was asked once
            // more than at start, and the saved copy is the field's
            assertEquals(
                listOf(EMPTY_QUERY),
                states.drop(before).map(SearchState::query).distinct()
            )
            assertEquals(listOf(HIGHLY_RATED_NAME), shownNames())
            assertEquals(INDEX_REQUESTS_AFTER_CLEAR, repository.indexRequestCount)
            assertEquals(EMPTY_QUERY, handle[KEY_QUERY])
        }

    @Test
    fun `GIVEN results WHEN cleared and Search comes before the apply THEN the highly rated list`() =
        everywhere {
            // Given
            writeAndApply(QUERY)

            // When
            write(EMPTY_QUERY)
            viewModel.onEvent(SearchEvent.Submitted)
            Snapshot.sendApplyNotifications()
            advanceUntilIdle()

            // Then
            assertIs<SearchContent.HighlyRated>(viewModel.state.value.content)
            assertEquals(INDEX_REQUESTS_AFTER_CLEAR, repository.indexRequestCount)
        }

    @Test
    fun `GIVEN results WHEN blanked by a space and Search before the apply THEN the highly rated list`() =
        everywhere {
            // Given
            writeAndApply(QUERY)

            // When
            write(SPACE)
            viewModel.onEvent(SearchEvent.Submitted)
            Snapshot.sendApplyNotifications()
            advanceUntilIdle()

            // Then
            assertEquals(EMPTY_QUERY, viewModel.state.value.query)
            assertIs<SearchContent.HighlyRated>(viewModel.state.value.content)
        }

    @Test
    fun `GIVEN results WHEN a new text and Search before the apply THEN its results`() =
        everywhere {
            // Given
            writeAndApply(QUERY)

            // When
            write(NEWER_QUERY)
            viewModel.onEvent(SearchEvent.Submitted)
            Snapshot.sendApplyNotifications()
            advanceUntilIdle()

            // Then: searched once, at once, and shown
            assertEquals(listOf(QUERY, NEWER_QUERY), repository.searchedQueries)
            assertEquals(listOf(NEWER_SHOW_NAME), shownNames())
        }

    @Test
    fun `GIVEN a saved text WHEN recreated THEN searched once and shown`() =
        everywhere(saved = QUERY + SPACE) {
            // Then: the restored text, normalized, searched once at start, its results shown
            assertEquals(listOf(QUERY), repository.searchedQueries)
            assertEquals(listOf(SHOW_NAME), shownNames())
            assertEquals(QUERY + SPACE, viewModel.query.text.toString())
        }

    @Test
    fun `GIVEN the highly rated list WHEN Retry THEN loaded again and shown, never stuck`() =
        everywhere {
            // When
            viewModel.onEvent(SearchEvent.RetryClicked)
            advanceUntilIdle()

            // Then
            assertEquals(listOf(HIGHLY_RATED_NAME), shownNames())
            assertEquals(INDEX_REQUESTS_AFTER_CLEAR, repository.indexRequestCount)
        }

    private companion object {
        const val EMPTY_QUERY = ""
        const val SPACE = " "
        const val QUERY = "from"
        const val NEWER_QUERY = "lost"
        const val SHOW_NAME = "FROM"
        const val NEWER_SHOW_NAME = "Lost"
        const val HIGHLY_RATED_NAME = "TOP"

        /** The start screen's load, then one more. */
        const val INDEX_REQUESTS_AFTER_CLEAR = 2

        /** An answer that needs no suspension: the whole load runs inside the call. */
        const val NO_DELAY = 0L
        const val SLOW_MS = 500L
        const val QUEUED = false
        const val EAGER = true
        const val RUN_SEPARATOR = "/"
    }
}
