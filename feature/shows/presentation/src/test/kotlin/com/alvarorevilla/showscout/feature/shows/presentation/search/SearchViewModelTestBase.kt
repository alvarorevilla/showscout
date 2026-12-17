package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import com.alvarorevilla.showscout.core.architecture.presentation.loading.ImagePreloader
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.core.testing.MainDispatcherRule
import com.alvarorevilla.showscout.core.testing.TestNetworkMonitor
import com.alvarorevilla.showscout.core.testing.collectStates
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import com.alvarorevilla.showscout.feature.shows.domain.usecase.GetHighlyRatedShowsUseCase
import com.alvarorevilla.showscout.feature.shows.domain.usecase.SearchShowsUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.FakeImagePreloader
import com.alvarorevilla.showscout.feature.shows.presentation.search.models.ShowUiModel
import com.alvarorevilla.showscout.feature.shows.testing.FakeShowRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import org.junit.Before
import org.junit.Rule

/** The one way the search tests build the ViewModel: online and preloading at once by default. */
internal fun searchViewModel(
    repository: ShowRepository,
    handle: SavedStateHandle = SavedStateHandle(),
    networkMonitor: NetworkMonitor = TestNetworkMonitor(),
    imagePreloader: ImagePreloader = FakeImagePreloader()
) = SearchViewModel(
    handle,
    SearchShowsUseCase(repository),
    GetHighlyRatedShowsUseCase(repository),
    networkMonitor,
    imagePreloader
)

/** The names of the rows on screen: search results or the highly rated list. */
internal fun SearchContent.shownNames(): List<String> = when (this) {
    is SearchContent.Success -> shows.map(ShowUiModel::name)
    is SearchContent.HighlyRated -> shows.map(ShowUiModel::name)
    else -> emptyList()
}

/** The fakes, ViewModel, helpers and values shared by the search ViewModel tests. */
abstract class SearchViewModelTestBase {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    protected val repository = FakeShowRepository()
    protected val networkMonitor = TestNetworkMonitor(online = true)
    protected val imagePreloader = FakeImagePreloader()
    internal lateinit var viewModel: SearchViewModel

    /** Runs after `MainDispatcherRule`, so `viewModelScope` uses the test dispatcher. */
    @Before
    fun setUp() {
        viewModel = createViewModel(SavedStateHandle())
    }

    internal fun createViewModel(handle: SavedStateHandle) =
        searchViewModel(repository, handle, networkMonitor, imagePreloader)

    internal val state get() = viewModel.state.value
    internal val content get() = state.content

    /** Starts the pipeline, which begins on first observation, and records every content. */
    internal fun TestScope.subscribe(): List<SearchContent> =
        collectStates(viewModel.state) { it.content }

    /** Edits the field and announces the snapshot change, as Compose does, for `snapshotFlow`. */
    protected fun type(query: String) {
        viewModel.searchField.setTextAndPlaceCursorAtEnd(query)
        Snapshot.sendApplyNotifications()
    }

    internal fun TestScope.subscribeStates(): List<SearchState> = collectStates(viewModel.state)

    /** [query] searched while the screen watched, then the screen left past the 5 s timeout. */
    protected fun TestScope.searchThenLeave(query: String) {
        val screen = launch { viewModel.state.collect {} }
        runCurrent()
        type(query)
        advanceUntilIdle()
        screen.cancel()
        advanceTimeBy(UPSTREAM_STOPPED_MS)
    }

    /** The connection drops (at 100 ms) and returns (at 200 ms) while the first load runs. */
    protected fun TestScope.reconnectDuringTheLoad() {
        advanceTimeBy(FAST_MS)
        networkMonitor.setOnline(false)
        runCurrent()
        advanceTimeBy(FAST_MS)
        networkMonitor.setOnline(true)
        runCurrent()
    }

    protected companion object {
        const val TWO_WORDS = "the office"
        const val TWO_WORDS_SPACED = "the  office"
        const val QUERY = "from"
        const val PARTIAL_QUERY = "fr"
        const val NEWER_QUERY = "lost"
        const val BLANK_QUERY = "  "
        const val ONE_CHARACTER = "f"
        const val NO_RESULTS_QUERY = "zzzz"
        const val SHOW_NAME = "FROM"
        const val NEWER_SHOW_NAME = "Lost"
        const val POSTER = "https://static.tvmaze.com/poster"
        const val FIRST_ID = 54723
        const val SECOND_ID = 4771
        const val SERVER_ERROR = 503

        /** TVMaze answers a search with at most 10 shows. */
        const val MAX_RESULTS = 10

        /** The 8 rows on the first screen, pinned: changing `VISIBLE_ROWS` must fail the test. */
        const val FIRST_SCREEN_ROWS = 8

        const val NO_POSTER_ID = 2

        /** From 1 ms before the loading delay to 1 ms after it. */
        const val ACROSS_LOADING_DELAY_MS = 2L
        const val NO_DELAY = 0L

        /** The 350 ms debounce, pinned here: changing it must fail these tests. */
        const val DEBOUNCE_MS = 350L
        const val TYPING_GAP_MS = 100L
        const val FAST_MS = 100L
        const val SLOW_MS = 2_000L

        /** Still running when the user types again. */
        const val RUNNING_MS = 200L

        /** Still running when the connection drops (at 100 ms) and returns (at 200 ms). */
        const val IN_FLIGHT_MS = 500L
        const val TRAILING_SPACE = " "

        /** Past the 5 s `WhileSubscribed` timeout: the state is no longer shared. */
        const val UPSTREAM_STOPPED_MS = 6_000L
    }
}
