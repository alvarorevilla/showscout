package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.architecture.domain.result.fold
import com.alvarorevilla.showscout.core.architecture.presentation.BaseMviViewModel
import com.alvarorevilla.showscout.core.architecture.presentation.ImagePreloader
import com.alvarorevilla.showscout.core.architecture.presentation.LOADING_DELAY_MS
import com.alvarorevilla.showscout.core.architecture.presentation.withDelayedLoading
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.core.common.network.reconnections
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSearchFieldDefaults
import com.alvarorevilla.showscout.core.ui.error.Recovery
import com.alvarorevilla.showscout.core.ui.error.toErrorUi
import com.alvarorevilla.showscout.feature.shows.domain.error.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.usecase.GetTopRatedShowsUseCase
import com.alvarorevilla.showscout.feature.shows.domain.usecase.SearchShowsUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.R
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update

private const val KEY_QUERY = "query"
private const val EMPTY_QUERY = ""
private const val DEBOUNCE_MS = 350L

/** Rows on screen without scrolling (and skeleton rows): their posters are loaded before showing. */
internal const val VISIBLE_ROWS = 8

/**
 * Search screen, also the start screen: a blank query shows the top-rated shows. The query is a flow
 * processed by one cancellable pipeline:
 *
 * `merge(restored, debounce(350), submitted) → trim → distinctUntilChanged → combine(retry) →
 * flatMapLatest`
 *
 * `flatMapLatest` cancels the ongoing search (and its HTTP request) when a newer query or a retry
 * arrives, so a slow earlier answer can never overwrite a newer one. Every state change, async
 * results included, goes through [reduce].
 */
@HiltViewModel
class SearchViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val searchShows: SearchShowsUseCase,
    private val getTopRatedShows: GetTopRatedShowsUseCase,
    private val networkMonitor: NetworkMonitor,
    private val imagePreloader: ImagePreloader
) : BaseMviViewModel<SearchState, SearchEvent, SearchEffect>(
    // Restores the typed text after process death; the pipeline then searches it again.
    initialState(savedStateHandle[KEY_QUERY] ?: EMPTY_QUERY)
) {
    /**
     * Raw text as typed, persisted in SavedStateHandle; the pipeline debounces and normalizes it.
     */
    private val query = savedStateHandle.getMutableStateFlow(KEY_QUERY, EMPTY_QUERY)

    /** Keyboard Search: emits the current query at once, bypassing the debounce. */
    private val submitted = MutableSharedFlow<String>(extraBufferCapacity = 1)

    /** Incremented by Retry so an unchanged query runs again despite distinctUntilChanged. */
    private val retry = MutableStateFlow(0)

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    override fun onInitialize() {
        // The starting query (blank on first launch, or restored after process death) runs at once,
        // not after the debounce; distinctUntilChanged drops it when the debounce repeats it.
        val restored = flowOf(query.value)
        val normalized = merge(restored, query.debounce(DEBOUNCE_MS), submitted)
            .map { it.trim() }
            // A submitted query is not searched again when its debounce fires.
            .distinctUntilChanged()
        combine(normalized, retry) { query, _ -> query }
            .flatMapLatest(::searchFlow)
            .onEach(::dispatch)
            .launchIn(viewModelScope)

        // Automatic recovery: back online after a network error → retry once.
        networkMonitor.reconnections()
            .onEach {
                if ((currentState.content as? SearchContent.Error)?.error?.recovery ==
                    Recovery.RetryWhenOnline
                ) {
                    onEvent(SearchEvent.Retry)
                }
            }
            .launchIn(viewModelScope)
    }

    /** Routes events: side effects here, state changes through [reduce]. */
    override fun onEvent(event: SearchEvent) = when (event) {
        is SearchEvent.QueryChanged -> {
            // The field updates at once (capped); only the search waits for the debounce.
            val capped = ScoutSearchFieldDefaults.cap(event.query)
            query.value = capped
            dispatch(SearchEvent.QueryChanged(capped))
        }

        // Keyboard Search: search now. On an error screen the query has not changed, so
        // distinctUntilChanged would ignore it: it acts as Retry instead.
        SearchEvent.Submitted -> if (currentState.content is SearchContent.Error) {
            retry.update { it + 1 }
        } else {
            submitted.tryEmit(query.value)
            Unit
        }

        SearchEvent.Retry -> retry.update { it + 1 }

        is SearchEvent.ShowClicked -> sendEffect(SearchEffect.NavigateToDetail(event.showId))

        SearchEvent.LinkFailed ->
            sendEffect(SearchEffect.ShowMessage(R.string.error_no_app_for_link))

        SearchEvent.QueryTooShort,
        is SearchEvent.TopRatedLoaded,
        SearchEvent.Loading,
        is SearchEvent.Loaded,
        is SearchEvent.Failed
        ->
            dispatch(event)
    }

    /** Pure transition function. */
    override fun reduce(state: SearchState, event: SearchEvent): SearchState = when (event) {
        is SearchEvent.QueryChanged -> state.copy(query = event.query)

        SearchEvent.QueryTooShort -> state.copy(content = SearchContent.TooShort)

        is SearchEvent.TopRatedLoaded ->
            state.copy(content = SearchContent.TopRated(event.shows.map(Show::toUiModel)))

        SearchEvent.Loading -> state.copy(content = SearchContent.Loading)

        is SearchEvent.Loaded -> state.copy(
            content = if (event.shows.isEmpty()) {
                SearchContent.Empty(event.query)
            } else {
                SearchContent.Success(event.shows.map(Show::toUiModel))
            }
        )

        is SearchEvent.Failed -> state.copy(content = SearchContent.Error(event.error.toErrorUi()))

        SearchEvent.Submitted,
        SearchEvent.Retry,
        is SearchEvent.ShowClicked,
        SearchEvent.LinkFailed
        -> state
    }

    /**
     * One load as a cold flow, so `flatMapLatest` can cancel it: the top-rated shows for a blank
     * query, nothing for one character, a search otherwise.
     */
    private fun searchFlow(query: String): Flow<SearchEvent> = when {
        query.isEmpty() -> load({ getTopRatedShows(Unit) }, SearchEvent::TopRatedLoaded)
        query.length < SearchShowsUseCase.MIN_QUERY_LENGTH -> flowOf(SearchEvent.QueryTooShort)
        else -> load({ searchShows(query) }) { shows -> SearchEvent.Loaded(query, shows) }
    }

    /**
     * Runs [request] and, if it succeeds, preloads the posters of the rows on screen, so the
     * skeleton gives way to a complete list. Loading is sent only if both take longer than
     * [LOADING_DELAY_MS]. Errors arrive as `Outcome.Failure`: nothing is caught here.
     */
    private fun load(
        request: suspend () -> ShowOutcome<List<Show>>,
        loaded: (List<Show>) -> SearchEvent
    ): Flow<SearchEvent> = channelFlow {
        val result = withDelayedLoading(onLoading = { send(SearchEvent.Loading) }) {
            request().also { outcome ->
                if (outcome is Outcome.Success) {
                    imagePreloader.preload(
                        outcome.value.take(VISIBLE_ROWS).mapNotNull(Show::posterSmallUrl)
                    )
                }
            }
        }
        send(result.fold(onSuccess = loaded, onFailure = SearchEvent::Failed))
    }
}

/**
 * First state, consistent with the (possibly restored) query: never the top-rated list over a
 * typed query. On first launch or after process death the in-memory cache is empty, so a blank or
 * valid query always needs a request: Loading at once.
 */
private fun initialState(query: String): SearchState {
    val trimmed = query.trim()
    val content = when {
        trimmed.isNotEmpty() && trimmed.length < SearchShowsUseCase.MIN_QUERY_LENGTH ->
            SearchContent.TooShort

        else -> SearchContent.Loading
    }
    return SearchState(query = query, content = content)
}
