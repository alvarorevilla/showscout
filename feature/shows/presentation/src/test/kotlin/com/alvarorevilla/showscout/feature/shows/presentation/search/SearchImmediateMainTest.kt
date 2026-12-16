package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.testing.MainDispatcherRule
import com.alvarorevilla.showscout.core.testing.TestNetworkMonitor
import com.alvarorevilla.showscout.feature.shows.domain.usecase.GetHighlyRatedShowsUseCase
import com.alvarorevilla.showscout.feature.shows.domain.usecase.SearchShowsUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.FakeImagePreloader
import com.alvarorevilla.showscout.feature.shows.testing.FakeShowRepository
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import kotlin.test.assertEquals
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

/**
 * The quick-return case with an eager main dispatcher, as `Dispatchers.Main.immediate` is on a
 * phone: the pipeline runs inside each call instead of at the next dispatch, so the order of
 * reads differs from the queued dispatcher of the other search tests.
 */
class SearchImmediateMainTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(UnconfinedTestDispatcher())

    private val repository = FakeShowRepository().apply {
        searchResultsByQuery = mapOf(
            QUERY to Outcome.Success(listOf(aShow(name = SHOW_NAME))),
            NEWER_QUERY to Outcome.Success(listOf(aShow(name = NEWER_SHOW_NAME)))
        )
    }

    /** Built on first use, after the rule has replaced `Dispatchers.Main`. */
    private val viewModel by lazy {
        SearchViewModel(
            SavedStateHandle(),
            SearchShowsUseCase(repository),
            GetHighlyRatedShowsUseCase(repository),
            TestNetworkMonitor(),
            FakeImagePreloader()
        )
    }

    @Test
    fun `GIVEN Search on a new text WHEN the old one is back before the apply THEN searched`() =
        runTest {
            // Given: "from" searched and shown
            backgroundScope.launch { viewModel.state.collect {} }
            viewModel.searchField.setTextAndPlaceCursorAtEnd(QUERY)
            Snapshot.sendApplyNotifications()
            advanceUntilIdle()

            // When: "lost" typed and sent by keyboard Search, then back to "from", all before the
            // next snapshot apply
            viewModel.searchField.setTextAndPlaceCursorAtEnd(NEWER_QUERY)
            viewModel.onEvent(SearchEvent.Submitted)
            viewModel.searchField.setTextAndPlaceCursorAtEnd(QUERY)
            Snapshot.sendApplyNotifications()
            advanceUntilIdle()

            // Then: "from" is the state's query again, searched last, and its results show
            assertEquals(QUERY, viewModel.state.value.query)
            assertEquals(QUERY, repository.searchedQueries.last())
            val shown = viewModel.state.value.content as? SearchContent.Success
            assertEquals(listOf(SHOW_NAME), shown?.shows?.map(ShowUiModel::name))
        }

    private companion object {
        const val QUERY = "from"
        const val NEWER_QUERY = "lost"
        const val SHOW_NAME = "FROM"
        const val NEWER_SHOW_NAME = "Lost"
    }
}
