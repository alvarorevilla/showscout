package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import com.alvarorevilla.showscout.core.testing.MainDispatcherRule
import com.alvarorevilla.showscout.core.testing.TestNetworkMonitor
import com.alvarorevilla.showscout.feature.shows.domain.usecase.GetTopRatedShowsUseCase
import com.alvarorevilla.showscout.feature.shows.domain.usecase.SearchShowsUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.FakeImagePreloader
import com.alvarorevilla.showscout.feature.shows.testing.FakeShowRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import org.junit.Before
import org.junit.Rule

/**
 * Shared by the search ViewModel tests: the fakes, the ViewModel built after `MainDispatcherRule`,
 * helpers to observe it, and the test values. One class per topic extends it.
 */
abstract class SearchViewModelTestBase {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    protected val repository = FakeShowRepository()
    protected val networkMonitor = TestNetworkMonitor(online = true)
    protected val imagePreloader = FakeImagePreloader()
    internal lateinit var viewModel: SearchViewModel

    /**
     * After MainDispatcherRule has replaced Dispatchers.Main, so viewModelScope uses the test one.
     */
    @Before
    fun setUp() {
        viewModel = createViewModel(SavedStateHandle())
    }

    internal fun createViewModel(handle: SavedStateHandle) = SearchViewModel(
        handle,
        SearchShowsUseCase(repository),
        GetTopRatedShowsUseCase(repository),
        networkMonitor,
        imagePreloader
    )

    internal val state get() = viewModel.state.value
    internal val content get() = state.content

    /** Starts the pipeline (it begins on first observation) and records every content. */
    internal fun TestScope.subscribe(): List<SearchContent> {
        val contents = mutableListOf<SearchContent>()
        backgroundScope.launch { viewModel.state.collect { contents += it.content } }
        // Runs the collector now: the pipeline is listening before the test sends events, as it is
        // on screen (a keyboard Search sent with nobody listening would be dropped).
        runCurrent()
        return contents
    }

    /**
     * Types into the field as the user does: the field edits the ViewModel's `TextFieldState`, and
     * the snapshot change is announced, as Compose does on screen, so `snapshotFlow` sees it.
     */
    protected fun type(query: String) {
        viewModel.query.setTextAndPlaceCursorAtEnd(query)
        Snapshot.sendApplyNotifications()
    }

    /** The device goes offline and comes back: one reconnection for the network monitor. */
    internal fun TestScope.reconnect() {
        networkMonitor.setOnline(false)
        runCurrent()
        networkMonitor.setOnline(true)
    }

    /** Like [subscribe], recording whole states (query and content together). */
    internal fun TestScope.subscribeStates(): List<SearchState> {
        val states = mutableListOf<SearchState>()
        backgroundScope.launch { viewModel.state.collect { states += it } }
        runCurrent()
        return states
    }

    internal fun SearchState.shows(): List<String> = when (val body = content) {
        is SearchContent.Success -> body.shows.map(ShowUiModel::name)
        is SearchContent.TopRated -> body.shows.map(ShowUiModel::name)
        else -> emptyList()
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
        const val LETTER = "a"
        const val POSTER = "https://static.tvmaze.com/poster"
        const val TEN = 10
        const val EMOJI = "\uD83D\uDE00"
        const val FIRST_ID = 54723
        const val SECOND_ID = 4771
        const val SERVER_ERROR = 503

        /** The 8 rows on the first screen, pinned: changing `VISIBLE_ROWS` must fail the test. */
        const val FIRST_SCREEN_ROWS = 8

        /** The row without a poster in the preload tests. */
        const val NO_POSTER_ID = 2

        /** From 1 ms before the loading delay to 1 ms after it. */
        const val ACROSS_LOADING_DELAY_MS = 2L
        const val NO_DELAY = 0L

        /** The statement's debounce, pinned here: changing it must be a deliberate decision. */
        const val DEBOUNCE_MS = 350L
        const val TYPING_GAP_MS = 100L
        const val FAST_MS = 100L
        const val SLOW_MS = 2_000L

        /**
         * An answer that takes longer than a typing pause: still running when the user types again.
         */
        const val RUNNING_MS = 200L
        const val SPACE = " "

        /** Past the 5 s `WhileSubscribed` timeout: the state is no longer shared. */
        const val UPSTREAM_STOPPED_MS = 6_000L
    }
}
