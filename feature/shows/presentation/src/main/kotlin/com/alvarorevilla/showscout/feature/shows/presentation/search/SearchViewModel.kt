package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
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
import com.alvarorevilla.showscout.feature.shows.domain.ShowOutcome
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

/** Where the field's text is saved in the `SavedStateHandle`, to survive process death. */
internal const val KEY_QUERY = "query"
private const val DEBOUNCE_MS = 350L

/**
 * Rows on screen without scrolling (and skeleton rows): their posters are loaded before showing.
 */
internal const val VISIBLE_ROWS = 8

/**
 * Search screen, also the start screen: a blank query shows the top-rated shows.
 *
 * - Every change of the trimmed text starts a new [Load] at once; `flatMapLatest` cancels the one
 *   in flight, its HTTP request included, at that moment, not when the debounce ends.
 * - Only a typed load waits for the debounce, as its first step, so fast typing sends one
 *   request; the restored query, a keyboard Search and a Retry run at once.
 * - Each result carries its query and [reduce] drops any that is not the field's, so an older
 *   answer never reaches the screen.
 *
 * Every state change goes through [reduce] as a [SearchResult]; the screen sends only
 * [SearchEvent]s. Internal, like its results: only this module's route creates it.
 *
 * Where the query lives:
 * - [query], the field's `TextFieldState`: the source, edited by the field;
 * - `savedStateHandle[KEY_QUERY]`: a copy that survives process death;
 * - [SearchState.query]: a copy for the reducer, which drops results of any other query, and for
 *   the screen, which shows content only while it matches the field;
 * - [requestedLoad]: the trimmed text of the load the screen wants now.
 */
@HiltViewModel
internal class SearchViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val searchShows: SearchShowsUseCase,
    private val getTopRatedShows: GetTopRatedShowsUseCase,
    private val networkMonitor: NetworkMonitor,
    private val imagePreloader: ImagePreloader
) : BaseMviViewModel<SearchState, SearchEvent, SearchResult, SearchEffect>(
    // Restores the typed text after process death; the pipeline then searches it again.
    initialState(savedStateHandle[KEY_QUERY] ?: EMPTY_QUERY)
) {
    /**
     * The search field's text, starting from the restored one. The field edits it directly
     * (state-based text field, so no keystroke is lost in a round trip); the pipeline reads it with
     * `snapshotFlow`. Saved in [savedStateHandle] on every change, so it survives process death.
     */
    val query = TextFieldState(currentState.query)

    /**
     * The load the screen wants now. Replacing it cancels the previous one. The starting query
     * (blank on first launch, or restored after process death) runs at once, without the debounce.
     */
    private val requestedLoad = MutableStateFlow(
        Load(SearchShowsUseCase.normalize(currentState.query), waitsDebounce = false)
    )

    /**
     * The load whose request has started (its debounce is over). It differs from
     * `requestedLoad.value` only while a typed load still waits its debounce. Only touched on the
     * main thread (`viewModelScope`, no `flowOn`), so it needs no synchronization.
     */
    private var started: Load? = null

    /**
     * How many times keyboard Search or Retry read the field ahead of `snapshotFlow`. Read by it
     * together with the text, so a sync always makes it emit again. Without it, a field that goes
     * "from" → "lost" (synced by Search) → "from" within one snapshot apply would look unchanged to
     * `snapshotFlow`, which drops repeats: "lost" would stay requested under "from". Rejected:
     * dropping the repeat check, which would restart a search on every apply.
     */
    private var fieldSyncs by mutableIntStateOf(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun onInitialize() {
        snapshotFlow { query.text.toString() to fieldSyncs }
            .map { (text, _) -> text }
            .onEach(::onQueryChanged)
            .launchIn(viewModelScope)

        requestedLoad
            .flatMapLatest { next ->
                flow {
                    if (next.waitsDebounce) delay(DEBOUNCE_MS)
                    started = next
                    emitAll(resultsFor(next.query))
                }
            }
            .onEach(::dispatch)
            .launchIn(viewModelScope)
    }

    /**
     * Automatic recovery: back online after a network error → retry once, through the same Retry as
     * the button. Only while the screen is observed: nobody gets a request they cannot see. A new
     * text has already replaced the error with its own content, so only the field's query is
     * retried.
     */
    override suspend fun whileObserved(isReturning: Boolean) {
        networkMonitor.retryWhenOnline(
            returning = isReturning,
            shouldRetry = ::errorWaitsForNetwork,
            retry = { onEvent(SearchEvent.Retry) }
        )
    }

    /** Whether the visible error is one a reconnection can fix. */
    private fun errorWaitsForNetwork(): Boolean {
        val error = (currentState.content as? SearchContent.Error)?.error
        return error?.retriesWhenOnline == true
    }

    /** Routes user events: side effects here, state changes through [reduce]. */
    override fun onEvent(event: SearchEvent) {
        when (event) {
            // Keyboard Search: the text in the field, now. Nothing to do if that search already ran
            // and succeeded; on an error it acts as Retry.
            SearchEvent.Submitted -> {
                val text = syncFieldText()
                val debouncePending = requestedLoad.value != started
                val failed = currentState.content is SearchContent.Error
                if (debouncePending || failed) {
                    requestedLoad.value = nextLoad(text, waitsDebounce = false)
                }
            }

            // Runs the field's text again, now, cancelling whatever is in flight.
            SearchEvent.Retry ->
                requestedLoad.value = nextLoad(syncFieldText(), waitsDebounce = false)

            is SearchEvent.ShowClicked -> sendEffect(
                SearchEffect.NavigateToDetail(event.showId, event.name)
            )

            SearchEvent.LinkFailed ->
                sendEffect(SearchEffect.ShowMessage(R.string.error_no_app_for_link))
        }
    }

    /**
     * The field's [text] changed (from `snapshotFlow`, or synced by keyboard Search). The one place
     * that decides whether it is a new search: a trailing or a second inner space keeps the same
     * one, so nothing restarts and the content stays.
     */
    private fun onQueryChanged(text: String) {
        savedStateHandle[KEY_QUERY] = text
        val trimmed = SearchShowsUseCase.normalize(text)
        val isNewSearch = trimmed != requestedLoad.value.query
        // A new search replaces the previous content at once (reducer).
        dispatch(SearchResult.QueryChanged(text, isNewSearch))
        if (isNewSearch) {
            val typed = trimmed.length >= SearchShowsUseCase.MIN_QUERY_LENGTH
            requestedLoad.value = nextLoad(trimmed, waitsDebounce = typed)
        }
    }

    /**
     * Reads the field and handles its text as a change, before `snapshotFlow` sees it: keyboard
     * Search and Retry act on what the field shows, and a text typed just before is still a new
     * search that replaces the content. Counted in [fieldSyncs], so `snapshotFlow` reports the
     * field's text after it even if that text looks unchanged to it.
     */
    private fun syncFieldText(): String {
        fieldSyncs++
        return query.text.toString().also(::onQueryChanged)
    }

    /**
     * The next [Load] for [text], normalized; always a new value (its generation), so a repeat still
     * replaces the last.
     */
    private fun nextLoad(text: String, waitsDebounce: Boolean) = Load(
        SearchShowsUseCase.normalize(text),
        waitsDebounce,
        generation = requestedLoad.value.generation + 1
    )

    /** Pure transition function. Results of a query that is no longer the field's are dropped. */
    override fun reduce(state: SearchState, result: SearchResult): SearchState = when (result) {
        // Strict: a new search never shows the previous one's content, not even while it waits.
        is SearchResult.QueryChanged -> if (result.isNewSearch) {
            val trimmed = SearchShowsUseCase.normalize(result.query)
            state.copy(query = result.query, content = waitingContent(trimmed))
        } else {
            state.copy(query = result.query)
        }

        is SearchResult.TopRatedLoaded -> state.ifCurrent(EMPTY_QUERY) {
            copy(content = SearchContent.TopRated(result.shows.map(Show::toUiModel)))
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
            copy(content = SearchContent.Error(result.error.toErrorUi()))
        }
    }

    /**
     * One load as a cold flow, so `flatMapLatest` can cancel it: the top-rated shows for a blank
     * query, nothing for one character (the reducer already shows why), a search otherwise.
     */
    private fun resultsFor(query: String): Flow<SearchResult> = when {
        query.isEmpty() -> withSkeletonAndPosters(
            query,
            request = { getTopRatedShows(Unit) },
            loaded = SearchResult::TopRatedLoaded
        )

        query.length < SearchShowsUseCase.MIN_QUERY_LENGTH -> emptyFlow()

        else -> withSkeletonAndPosters(
            query,
            request = { searchShows(query) },
            loaded = { shows -> SearchResult.Loaded(query, shows) }
        )
    }

    /**
     * Runs [request] and, if it succeeds, preloads the posters of the rows on screen, so the
     * skeleton gives way to a complete list. Loading is sent only if both take longer than
     * [LOADING_DELAY_MS]. Errors arrive as `Outcome.Failure`: nothing is caught here.
     */
    private fun withSkeletonAndPosters(
        query: String,
        request: suspend () -> ShowOutcome<List<Show>>,
        loaded: (List<Show>) -> SearchResult
    ): Flow<SearchResult> = channelFlow {
        val result = withDelayedLoading(onLoading = { send(SearchResult.Loading(query)) }) {
            request().also { outcome ->
                if (outcome is Outcome.Success) {
                    imagePreloader.preload(
                        outcome.value.take(VISIBLE_ROWS).mapNotNull(Show::posterSmallUrl)
                    )
                }
            }
        }
        send(result.fold(onSuccess = loaded, onFailure = { SearchResult.Failed(query, it) }))
    }

    /**
     * What the screen wants: the trimmed [query] and whether it waits for the debounce first.
     * Every new load gets the next [generation], so two loads are equal only if they are the same
     * load: typing "fro" and back to "from", or a Retry, is always a new value (a `StateFlow` drops
     * repeats).
     */
    private data class Load(val query: String, val waitsDebounce: Boolean, val generation: Int = 0)
}

/**
 * First state, consistent with the (possibly restored) query: never the top-rated list over a
 * typed query. On first launch or after process death the in-memory cache is empty, so a blank or
 * valid query always needs a request: Loading at once.
 */
private fun initialState(query: String) =
    SearchState(query = query, content = waitingContent(SearchShowsUseCase.normalize(query)))

/**
 * What the screen shows under a field holding [fieldText]. The field changes at once; this state
 * follows a few dispatches later, so until it does, its content belongs to the previous text and
 * the screen shows what a new search shows instead: never a result of a previous search.
 */
internal fun SearchState.contentFor(fieldText: CharSequence): SearchContent {
    val fieldQuery = SearchShowsUseCase.normalize(fieldText.toString())
    val stateQuery = SearchShowsUseCase.normalize(query)
    return if (fieldQuery == stateQuery) content else waitingContent(fieldQuery)
}

/** The content while [trimmed]'s answer is pending: why nothing is searched, or the skeleton. */
private fun waitingContent(trimmed: String): SearchContent = when {
    trimmed.isNotEmpty() && trimmed.length < SearchShowsUseCase.MIN_QUERY_LENGTH ->
        SearchContent.TooShort

    else -> SearchContent.Loading
}

/** Applies [change] only if the result belongs to the field's [query]; an older one is dropped. */
private inline fun SearchState.ifCurrent(query: String, change: SearchState.() -> SearchState) =
    if (query == SearchShowsUseCase.normalize(this.query)) change() else this
