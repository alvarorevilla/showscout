package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.testing.MainDispatcherRule
import com.alvarorevilla.showscout.feature.shows.testing.FROM_NAME
import com.alvarorevilla.showscout.feature.shows.testing.FROM_QUERY
import com.alvarorevilla.showscout.feature.shows.testing.FakeShowRepository
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import kotlin.test.assertEquals
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

/** A quick return to the shown text on an eager main dispatcher, as on a phone. */
class SearchImmediateMainTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(UnconfinedTestDispatcher())

    private val repository = FakeShowRepository().apply {
        searchResultsByQuery = mapOf(
            FROM_QUERY to Outcome.Success(listOf(aShow(name = FROM_NAME))),
            NEWER_QUERY to Outcome.Success(listOf(aShow(name = NEWER_SHOW_NAME)))
        )
    }

    /** Built on first use, after the rule has replaced `Dispatchers.Main`. */
    private val viewModel by lazy { searchViewModel(repository) }

    @Test
    fun `GIVEN Search on a new text WHEN the old one is back before the apply THEN searched`() =
        runTest {
            // Given: "from" searched and shown
            backgroundScope.launch { viewModel.state.collect {} }
            viewModel.searchField.setTextAndPlaceCursorAtEnd(FROM_QUERY)
            Snapshot.sendApplyNotifications()
            advanceUntilIdle()

            // When: "lost" typed and searched, then back to "from", before the next snapshot apply
            viewModel.searchField.setTextAndPlaceCursorAtEnd(NEWER_QUERY)
            viewModel.onEvent(SearchEvent.Submitted)
            viewModel.searchField.setTextAndPlaceCursorAtEnd(FROM_QUERY)
            Snapshot.sendApplyNotifications()
            advanceUntilIdle()

            // Then: "from" is the state's query again, searched last, and its results show
            assertEquals(FROM_QUERY, viewModel.state.value.query)
            assertEquals(FROM_QUERY, repository.searchedQueries.last())
            assertEquals(listOf(FROM_NAME), viewModel.state.value.content.shownNames())
        }

    private companion object {
        const val NEWER_QUERY = "lost"
        const val NEWER_SHOW_NAME = "Lost"
    }
}
