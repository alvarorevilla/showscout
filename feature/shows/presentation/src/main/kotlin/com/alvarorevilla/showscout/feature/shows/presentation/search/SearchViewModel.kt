package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.architecture.domain.result.fold
import com.alvarorevilla.showscout.core.architecture.presentation.BaseMviViewModel
import com.alvarorevilla.showscout.core.architecture.presentation.ImagePreloader
import com.alvarorevilla.showscout.core.architecture.presentation.LOADING_DELAY_MS
import com.alvarorevilla.showscout.core.architecture.presentation.withDelayedLoading
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.core.common.network.retryWhenOnline
import com.alvarorevilla.showscout.core.ui.error.toErrorUi
import com.alvarorevilla.showscout.feature.shows.domain.error.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.usecase.GetTopRatedShowsUseCase
import com.alvarorevilla.showscout.feature.shows.domain.usecase.SearchShowsUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.R
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

private const val KEY_QUERY = "query"
private const val EMPTY_QUERY = ""
private const val DEBOUNCE_MS = 350L

/** Rows on screen without scrolling (and skeleton rows): their posters are loaded before showing. */
internal const val VISIBLE_ROWS = 8

/**
 * Search screen, also the start screen: a blank query shows the top-rated shows.
 *
 * Every change of the trimmed text starts a new [Load] at once, and `flatMapLatest` cancels the one
 * in flight (and its HTTP request) at that moment, not when the debounce ends. A typed load waits the
 * 350 ms debounce as its first step, so fast typing still sends one request; the restored query, a
 * keyboard Search and a Retry skip it. Each result carries its query and [reduce] drops any that is
 * not the field's, so an older answer can never reach the screen. Every state change, async results
 * included, goes through [reduce].
 */
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val searchShows: SearchShowsUseCase,
    private val getTopRatedShows: GetTopRatedShowsUseCase,
    private val networkMonitor: NetworkMonitor,
    private val imagePreloader: ImagePreloader
) : BaseMviViewModel<SearchState, SearchEvent, SearchEffect>(
    // Restores the typed text after process death; the pipeline then searches it again.
    initialState(savedStateHandle[KEY_QUERY] ?: EMPTY_QUERY)
) {
    /**
     * The search field's text. The field edits it directly (state-based text field, so no keystroke is
     * lost in a round trip); the pipeline reads it with `snapshotFlow`. Saved in [savedStateHandle] on
     * every change, so it survives process death.
     */
    val query = TextFieldState(savedStateHandle[KEY_QUERY] ?: EMPTY_QUERY)

    /**
     * The load the screen wants now. Replacing it cancels the previous one. The starting query
     * (blank on first launch, or restored after process death) runs at once, without the debounce.
     */
    private val load =
        MutableStateFlow(
            Load(SearchShowsUseCase.normalize(query.text.toString()), debounced = false)
        )

    /**
     * The load whose request has started (its debounce is over): the rest are still waiting. Only
     * touched on the main thread (`viewModelScope`, no `flowOn`), so it needs no synchronization.
     */
    private var started: Load? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun onInitialize() {
        snapshotFlow { query.text.toString() }
            .onEach { text -> onEvent(SearchEvent.QueryChanged(text)) }
            .launchIn(viewModelScope)

        load
            .flatMapLatest { next ->
                flow {
                    if (next.debounced) delay(DEBOUNCE_MS)
                    started = next
                    emitAll(searchFlow(next.query))
                }
            }
            .onEach(::dispatch)
            .launchIn(viewModelScope)
    }

    /**
     * Automatic recovery: back online after a network error → retry once, through the same Retry as
     * the button. Only while the screen is observed: nobody gets a request they cannot see. A new
     * text has already replaced the error with its own content, so only the field's query is retried.
     */
    override suspend fun whileObserved() {
        val returning = observedBefore
        observedBefore = true
        networkMonitor.retryWhenOnline(
            returning,
            shouldRetry = {
                (currentState.content as? SearchContent.Error)?.error?.retriesWhenOnline ==
                    true
            },
            retry = { onEvent(SearchEvent.Retry) }
        )
    }

    /** Whether the screen was observed before: coming back to it may need the missed retry. */
    private var observedBefore = false

    /** Routes events: side effects here, state changes through [reduce]. */
    override fun onEvent(event: SearchEvent) {
        when (event) {
            // The field's text changed (from `snapshotFlow`, or synced by keyboard Search).
            is SearchEvent.QueryChanged -> {
                savedStateHandle[KEY_QUERY] = event.query
                // The previous content goes at once (reducer).
                dispatch(event)
                val trimmed = SearchShowsUseCase.normalize(event.query)
                // A trailing or a second inner space keeps the same search: nothing restarts.
                if (trimmed != load.value.query) {
                    load.value = Load(
                        trimmed,
                        debounced = trimmed.length >= SearchShowsUseCase.MIN_QUERY_LENGTH,
                        generation = load.value.generation + 1
                    )
                }
            }

            // Keyboard Search: the text in the field, now. Nothing to do if that search already ran and
            // succeeded; on an error it acts as Retry.
            SearchEvent.Submitted -> {
                // Synced first, so it searches what the field shows even before `snapshotFlow` emits.
                onEvent(SearchEvent.QueryChanged(query.text.toString()))
                val current = load.value
                val waiting = current != started
                val failed = currentState.content is SearchContent.Error
                if (waiting || failed) restart()
            }

            SearchEvent.Retry -> restart()

            is SearchEvent.ShowClicked -> sendEffect(
                SearchEffect.NavigateToDetail(event.showId, event.name)
            )

            SearchEvent.LinkFailed ->
                sendEffect(SearchEffect.ShowMessage(R.string.error_no_app_for_link))

            is SearchEvent.TopRatedLoaded,
            is SearchEvent.Loading,
            is SearchEvent.Loaded,
            is SearchEvent.Failed
            ->
                dispatch(event)
        }
    }

    /** Runs the field's query again, now, cancelling whatever is in flight. */
    private fun restart() {
        load.value = Load(
            SearchShowsUseCase.normalize(query.text.toString()),
            debounced = false,
            generation = load.value.generation + 1
        )
    }

    /** Pure transition function. Results of a query that is no longer the field's are dropped. */
    override fun reduce(state: SearchState, event: SearchEvent): SearchState = when (event) {
        is SearchEvent.QueryChanged -> {
            val trimmed = SearchShowsUseCase.normalize(event.query)
            // Strict: a new search never shows the previous one's content, not even while it waits.
            if (trimmed == SearchShowsUseCase.normalize(state.query)) {
                state.copy(query = event.query)
            } else {
                state.copy(query = event.query, content = waitingContent(trimmed))
            }
        }

        is SearchEvent.TopRatedLoaded -> state.ifCurrent(EMPTY_QUERY) {
            copy(content = SearchContent.TopRated(event.shows.map(Show::toUiModel)))
        }

        is SearchEvent.Loading -> state.ifCurrent(event.query) {
            copy(content = SearchContent.Loading)
        }

        is SearchEvent.Loaded -> state.ifCurrent(event.query) {
            copy(
                content = if (event.shows.isEmpty()) {
                    SearchContent.Empty(event.query)
                } else {
                    SearchContent.Success(event.shows.map(Show::toUiModel))
                }
            )
        }

        is SearchEvent.Failed -> state.ifCurrent(event.query) {
            copy(content = SearchContent.Error(event.error.toErrorUi()))
        }

        SearchEvent.Submitted,
        SearchEvent.Retry,
        is SearchEvent.ShowClicked,
        SearchEvent.LinkFailed
        -> state
    }

    /**
     * One load as a cold flow, so `flatMapLatest` can cancel it: the top-rated shows for a blank
     * query, nothing for one character (the reducer already shows why), a search otherwise.
     */
    private fun searchFlow(query: String): Flow<SearchEvent> = when {
        query.isEmpty() -> load(query, { getTopRatedShows(Unit) }, SearchEvent::TopRatedLoaded)
        query.length < SearchShowsUseCase.MIN_QUERY_LENGTH -> emptyFlow()
        else -> load(query, { searchShows(query) }) { shows -> SearchEvent.Loaded(query, shows) }
    }

    /**
     * Runs [request] and, if it succeeds, preloads the posters of the rows on screen, so the
     * skeleton gives way to a complete list. Loading is sent only if both take longer than
     * [LOADING_DELAY_MS]. Errors arrive as `Outcome.Failure`: nothing is caught here.
     */
    private fun load(
        query: String,
        request: suspend () -> ShowOutcome<List<Show>>,
        loaded: (List<Show>) -> SearchEvent
    ): Flow<SearchEvent> = channelFlow {
        val result = withDelayedLoading(onLoading = { send(SearchEvent.Loading(query)) }) {
            request().also { outcome ->
                if (outcome is Outcome.Success) {
                    imagePreloader.preload(
                        outcome.value.take(VISIBLE_ROWS).mapNotNull(Show::posterSmallUrl)
                    )
                }
            }
        }
        send(result.fold(onSuccess = loaded, onFailure = { SearchEvent.Failed(query, it) }))
    }

    /**
     * What the screen wants: the trimmed [query] and whether it waits the debounce first. Every new
     * load gets the next [generation], so two loads are equal only if they are the same load: typing
     * "fro" and back to "from", or a Retry, is always a new value (a `StateFlow` drops repeats).
     */
    private data class Load(val query: String, val debounced: Boolean, val generation: Int = 0)
}

/**
 * First state, consistent with the (possibly restored) query: never the top-rated list over a
 * typed query. On first launch or after process death the in-memory cache is empty, so a blank or
 * valid query always needs a request: Loading at once.
 */
private fun initialState(query: String) =
    SearchState(query = query, content = waitingContent(SearchShowsUseCase.normalize(query)))

/** The content while [trimmed]'s answer is pending: why nothing is searched, or the skeleton. */
private fun waitingContent(trimmed: String): SearchContent = when {
    trimmed.isNotEmpty() && trimmed.length < SearchShowsUseCase.MIN_QUERY_LENGTH ->
        SearchContent.TooShort

    else -> SearchContent.Loading
}

/** Applies [change] only if the result belongs to the field's [query]; an older one is dropped. */
private inline fun SearchState.ifCurrent(query: String, change: SearchState.() -> SearchState) =
    if (query == SearchShowsUseCase.normalize(this.query)) change() else this
