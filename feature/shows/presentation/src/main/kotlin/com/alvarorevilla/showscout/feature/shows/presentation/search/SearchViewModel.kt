package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.alvarorevilla.showscout.core.architecture.domain.usecase.invoke
import com.alvarorevilla.showscout.core.architecture.presentation.connectivity.retryConnectivityErrors
import com.alvarorevilla.showscout.core.architecture.presentation.loading.ImagePreloader
import com.alvarorevilla.showscout.core.architecture.presentation.loading.loadWithSkeleton
import com.alvarorevilla.showscout.core.architecture.presentation.mvi.BaseMviViewModel
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.feature.shows.domain.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.SearchQuery
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.usecase.GetHighlyRatedShowsUseCase
import com.alvarorevilla.showscout.feature.shows.domain.usecase.SearchShowsUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.R
import com.alvarorevilla.showscout.feature.shows.presentation.search.models.toUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/** The field's text in the `SavedStateHandle`, so it survives process death. */
internal const val KEY_QUERY = "query"

/** Rows on screen without scrolling: their posters load before the list shows. */
internal const val VISIBLE_ROWS = 8

/**
 * Search screen, also the start screen (a blank query shows the highly rated shows). [searchField]
 * owns the text; [followField] derives the saved copy, the state and the load. See decision "Search
 * text owner".
 */
@HiltViewModel
internal class SearchViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val searchShows: SearchShowsUseCase,
    private val getHighlyRatedShows: GetHighlyRatedShowsUseCase,
    private val networkMonitor: NetworkMonitor,
    private val imagePreloader: ImagePreloader
) : BaseMviViewModel<SearchState, SearchEvent, SearchResult, SearchEffect>(
    initialState(savedStateHandle[KEY_QUERY] ?: BLANK_QUERY)
) {
    /** The field's text, its only owner; `SearchState.query` is its normalized copy. */
    val searchField = TextFieldState(savedStateHandle[KEY_QUERY] ?: BLANK_QUERY)

    private val planner = SearchLoadPlanner(initialQuery = currentState.query)

    private val fieldText: String get() = searchField.text.toString()

    override fun onInitialize() {
        // Every committed write, whatever made it: typing, Clear, undo, restore.
        snapshotFlow { FieldWrite(fieldText) }
            .onEach { write -> followField(write.text) }
            .launchIn(viewModelScope)

        planner.results(::resultsFor)
            .onEach(::onResult)
            .launchIn(viewModelScope)
    }

    /** Back online after a connectivity error runs [retry]. See decision "Back-online retry". */
    override suspend fun whileObserved(isReturning: Boolean) = coroutineScope {
        launch { followConnectivity() }
        networkMonitor.retryConnectivityErrors(
            isReturning = isReturning,
            visibleContent = reducedState,
            errorOf = { state -> (state.content as? SearchContent.Error)?.cause },
            loadInFlight = { state ->
                state.query.takeIf { state.content == SearchContent.Loading }
            },
            retry = ::retry
        )
    }

    /** Keeps `isOffline` in the state. See decision "Automatic-retry note". */
    private suspend fun followConnectivity() = networkMonitor.isOnline
        // onResult follows the field first, so no state emitted here pairs content with older text
        .collect { isOnline -> onResult(SearchResult.ConnectivityChanged(isOnline)) }

    override fun onEvent(event: SearchEvent) {
        when (event) {
            // On an error it acts as Retry; a search that already started is not sent again.
            SearchEvent.Submitted -> {
                followField(fieldText)
                if (currentState.content is SearchContent.Error) {
                    planner.retry()
                } else {
                    planner.submit()
                }
            }

            SearchEvent.RetryClicked -> retry()

            is SearchEvent.ShowClicked -> sendEffect(
                SearchEffect.NavigateToDetail(event.showId, event.name)
            )

            SearchEvent.LinkFailed -> sendEffect(
                SearchEffect.DisplayMessage(R.string.error_no_app_for_link)
            )
        }
    }

    /** Saves [text] and, for a new normalized query, moves the state first, then plans the load. */
    private fun followField(text: String) {
        savedStateHandle[KEY_QUERY] = text
        val query = SearchQuery.normalize(text)
        if (query == currentState.query) return
        dispatch(SearchResult.QueryChanged(query))
        planner.type(query)
    }

    private fun onResult(result: SearchResult) {
        // hardening: a text typed while the answer was on its way becomes the query first.
        // Safe inside the collector: a new search cancels only the running load, not this
        // collector, and ifCurrent then drops this result of the old query.
        followField(fieldText)
        dispatch(result)
    }

    /** Loads the field's text again now; the Retry button and the automatic retry. */
    private fun retry() {
        followField(fieldText)
        planner.retry()
    }

    override fun reduce(state: SearchState, result: SearchResult): SearchState = when (result) {
        is SearchResult.QueryChanged ->
            state.copy(query = result.query, content = waitingContent(result.query))

        is SearchResult.HighlyRatedLoaded -> state.ifCurrent(BLANK_QUERY) {
            copy(content = SearchContent.HighlyRated(result.shows.map(Show::toUiModel)))
        }

        is SearchResult.Loading -> state.ifCurrent(result.query) {
            copy(content = SearchContent.Loading)
        }

        is SearchResult.Loaded -> state.ifCurrent(result.query) {
            copy(
                content = if (result.shows.isEmpty()) {
                    SearchContent.Empty(result.query)
                } else {
                    SearchContent.Success(result.shows.map(Show::toUiModel))
                }
            )
        }

        is SearchResult.Failed -> state.ifCurrent(result.query) {
            copy(content = SearchContent.Error(result.error))
        }

        is SearchResult.ConnectivityChanged -> state.copy(isOffline = !result.isOnline)
    }

    /** One load as a cold flow, so the planner can cancel it. */
    private fun resultsFor(query: String): Flow<SearchResult> =
        when (val parsed = SearchQuery.parse(query)) {
            SearchQuery.Parsed.Blank -> load(
                query,
                request = { getHighlyRatedShows() },
                loaded = SearchResult::HighlyRatedLoaded
            )

            SearchQuery.Parsed.TooShort -> emptyFlow()

            is SearchQuery.Parsed.Valid -> load(
                query,
                request = { searchShows(parsed.query) },
                loaded = { shows -> SearchResult.Loaded(query, shows) }
            )
        }

    private fun load(
        query: String,
        request: suspend () -> ShowOutcome<List<Show>>,
        loaded: (List<Show>) -> SearchResult
    ): Flow<SearchResult> = imagePreloader.loadWithSkeleton(
        request = request,
        imagesOf = { shows -> shows.take(VISIBLE_ROWS).mapNotNull(Show::posterSmallUrl) },
        loading = SearchResult.Loading(query),
        onSuccess = loaded,
        onFailure = { error -> SearchResult.Failed(query, error) }
    )

    /**
     * Never equal to another, so `snapshotFlow` reports every write. See decision "Field writes
     * and the snapshotFlow".
     */
    private class FieldWrite(val text: String)
}

/** The first state for the (possibly restored) text: never the highly rated list over a query. */
private fun initialState(text: String): SearchState {
    val query = SearchQuery.normalize(text)
    return SearchState(query = query, content = waitingContent(query))
}

// hardening: change applies only for the state's query; another query's result is dropped.
private inline fun SearchState.ifCurrent(query: String, change: SearchState.() -> SearchState) =
    if (query == this.query) change() else this
