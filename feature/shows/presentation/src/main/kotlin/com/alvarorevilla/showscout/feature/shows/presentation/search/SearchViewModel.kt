package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.alvarorevilla.showscout.core.architecture.domain.result.fold
import com.alvarorevilla.showscout.core.architecture.presentation.BaseMviViewModel
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSearchFieldDefaults
import com.alvarorevilla.showscout.core.ui.error.Recovery
import com.alvarorevilla.showscout.core.ui.error.toErrorUi
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.usecase.SearchShowsUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.R
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val KEY_QUERY = "query"
private const val EMPTY_QUERY = ""
private const val DEBOUNCE_MS = 350L
private const val LOADING_DELAY_MS = 150L

/**
 * Search screen. The query is a flow processed by one cancellable pipeline:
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
    private val networkMonitor: NetworkMonitor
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
        // A query restored after process death is searched at once, not after the debounce.
        val restored = listOfNotNull(query.value.takeIf { it.isNotBlank() }).asFlow()
        val normalized = merge(restored, query.debounce(DEBOUNCE_MS), submitted)
            .map { it.trim() }
            // A submitted query is not searched again when its debounce fires.
            .distinctUntilChanged()
        combine(normalized, retry) { query, _ -> query }
            .flatMapLatest(::searchFlow)
            .onEach(::dispatch)
            .launchIn(viewModelScope)

        // Automatic recovery: back online after a network error → retry once.
        // drop(1): the first value is the current state, not a reconnection; reacting to it would
        // repeat a request that just failed while the device was already online.
        networkMonitor.isOnline
            .drop(1)
            .filter { online -> online }
            .onEach {
                val error = (currentState.content as? SearchContent.Error)?.error
                if (error?.recovery == Recovery.RetryWhenOnline) onEvent(SearchEvent.Retry)
            }
            .launchIn(viewModelScope)
    }

    /** Routes events: side effects here, state changes through [reduce]. */
    override fun onEvent(event: SearchEvent) = when (event) {
        is SearchEvent.QueryChanged -> {
            // The field updates at once (capped); only the search waits for the debounce.
            val capped = event.query.take(ScoutSearchFieldDefaults.MAX_LENGTH)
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

        is SearchEvent.Cleared, SearchEvent.Loading, is SearchEvent.Loaded, is SearchEvent.Failed ->
            dispatch(event)
    }

    /** Pure transition function. */
    override fun reduce(state: SearchState, event: SearchEvent): SearchState = when (event) {
        is SearchEvent.QueryChanged -> state.copy(query = event.query)

        is SearchEvent.Cleared -> state.copy(
            content = if (event.query.isEmpty()) SearchContent.Idle else SearchContent.TooShort
        )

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
     * One search as a cold flow, so `flatMapLatest` can cancel it. Loading is sent only if the
     * answer takes longer than [LOADING_DELAY_MS]. Errors arrive as `Outcome.Failure`: nothing is
     * caught here.
     */
    private fun searchFlow(query: String): Flow<SearchEvent> =
        if (query.length < SearchShowsUseCase.MIN_QUERY_LENGTH) {
            flowOf(SearchEvent.Cleared(query))
        } else {
            channelFlow {
                val loading = launch {
                    delay(LOADING_DELAY_MS)
                    send(SearchEvent.Loading)
                }
                val result = searchShows(query)
                loading.cancel()
                send(
                    result.fold(
                        onSuccess = { shows -> SearchEvent.Loaded(query, shows) },
                        onFailure = SearchEvent::Failed
                    )
                )
            }
        }
}

/**
 * First state, consistent with the (possibly restored) query: never the Idle hint over a typed
 * query. After process death the in-memory cache is gone, so a valid query always needs a
 * request: Loading at once.
 */
private fun initialState(query: String): SearchState {
    val trimmed = query.trim()
    val content = when {
        trimmed.isEmpty() -> SearchContent.Idle
        trimmed.length < SearchShowsUseCase.MIN_QUERY_LENGTH -> SearchContent.TooShort
        else -> SearchContent.Loading
    }
    return SearchState(query = query, content = content)
}
