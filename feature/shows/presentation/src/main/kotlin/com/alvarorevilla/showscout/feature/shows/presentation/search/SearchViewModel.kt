package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.alvarorevilla.showscout.core.architecture.domain.usecase.invoke
import com.alvarorevilla.showscout.core.architecture.presentation.BaseMviViewModel
import com.alvarorevilla.showscout.core.architecture.presentation.ImagePreloader
import com.alvarorevilla.showscout.core.architecture.presentation.loadWithSkeleton
import com.alvarorevilla.showscout.core.architecture.presentation.retryConnectivityErrors
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.feature.shows.domain.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.SearchQuery
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.usecase.GetHighlyRatedShowsUseCase
import com.alvarorevilla.showscout.feature.shows.domain.usecase.SearchShowsUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.common.linkFailedEffect
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/** Where the field's text is saved in the `SavedStateHandle`, to survive process death. */
internal const val KEY_QUERY = "query"

/**
 * Rows on screen without scrolling (and skeleton rows): their posters are loaded before showing.
 */
internal const val VISIBLE_ROWS = 8

/**
 * Search screen, also the start screen: a blank query shows the highly rated shows.
 *
 * One owner of the text: the field's [query]. Everything else is derived from its committed text
 * by one command, [followField], which updates, in order, the saved copy (process death), the
 * state (through [reduce], for a new search) and the [SearchLoadPlanner] (what is loaded). It runs
 * after every write to the field, whatever made it (typing, paste, the clear button, undo, a
 * programmatic text), through one `snapshotFlow`, and before keyboard Search, Retry and every
 * result, so each of them acts on the text the user sees, never on an older copy. Nothing runs
 * inside an edit: the field's input transformation only caps the length.
 *
 * The state follows the field at the snapshot apply, which can be a frame after the field shows a
 * write; the screen closes that frame itself (`SearchState.contentFor`), so it never draws another
 * text's content. The planner runs the loads (debounce for typed text only, `flatMapLatest`
 * cancellation down to the HTTP call, an answer delivered only while its load is the requested
 * one); [reduce] also drops a result of another query. The screen sends only [SearchEvent]s.
 * Internal, like its results: only this module's route creates it.
 *
 * *Rejected:* following each user edit from the field's `InputTransformation`, an API meant to
 * change or reject input: it runs before the edit commits (a load answering inside it read the old
 * text), also on cursor moves, and never for the clear button, undo or a programmatic write; and
 * the text copied into the state, the saved handle and the loads, kept in step by a counter.
 */
@HiltViewModel
internal class SearchViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val searchShows: SearchShowsUseCase,
    private val getHighlyRatedShows: GetHighlyRatedShowsUseCase,
    private val networkMonitor: NetworkMonitor,
    private val imagePreloader: ImagePreloader
) : BaseMviViewModel<SearchState, SearchEvent, SearchResult, SearchEffect>(
    // Restores the typed text after process death; the planner then searches it again at once.
    initialState(savedStateHandle[KEY_QUERY] ?: EMPTY_QUERY)
) {
    /**
     * The search field's text: the one owner of the query. The field edits it directly
     * (state-based text field, so no keystroke is lost in a round trip).
     */
    val query = TextFieldState(savedStateHandle[KEY_QUERY] ?: EMPTY_QUERY)

    private val planner = SearchLoadPlanner(initialQuery = currentState.query)

    /** The field's text now. */
    private val fieldText: String get() = query.text.toString()

    override fun onInitialize() {
        // Every write to the field, once committed and applied: the one path that sees them all.
        snapshotFlow { FieldWrite(fieldText) }
            .onEach { write -> followField(write.text) }
            .launchIn(viewModelScope)

        planner.results(::resultsFor)
            .onEach(::onResult)
            .launchIn(viewModelScope)
    }

    /**
     * Automatic recovery: back online after a connectivity error → the same Retry as the button,
     * so it runs the field's text. Only while the screen is observed: nobody gets a request they
     * cannot see. The skeleton is the load in flight, named by its query: only that query's
     * outcome may use a reconnection's retry, so a new text or a cleared field ends it. The state
     * follows the connectivity, so the error promises a retry only while offline.
     */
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

    /**
     * The monitor's value in the state while observed, so a network error says it retries by itself
     * only while offline: the retry runs on a reconnection, and none is coming while online. Its
     * own subscription, apart from the retry's: a repeated value only repeats a state, it never
     * retries. Through [onResult], so the state never goes out with another text's content. A flow
     * that completes (no `ConnectivityManager`, or the system refused the callback) can never
     * report a reconnection, so the state is then online and the note never promises a retry that
     * nothing would run; only a normal completion, since a cancelled one means the screen is no
     * longer observed. *Rejected:* one more parameter of `retryConnectivityErrors`, which would mix
     * the note into the retry rule shared by every screen; keeping the last value after the flow
     * ends, which would leave the note on every network error for the whole session; a monitor
     * contract that its flow never ends, which no screen could check.
     */
    private suspend fun followConnectivity() = networkMonitor.isOnline
        .onCompletion { cause -> if (cause == null) emit(true) }
        .collect { isOnline -> onResult(SearchResult.ConnectivityChanged(isOnline)) }

    /** Routes user events: side effects here, state changes through [reduce]. */
    override fun onEvent(event: SearchEvent) {
        when (event) {
            // Keyboard Search: the field's text, now; on an error it acts as Retry, and a search
            // that already ran and succeeded is not sent again.
            SearchEvent.Submitted -> {
                followField(fieldText)
                planner.submit(failed = currentState.content is SearchContent.Error)
            }

            // The field's text again, now, cancelling whatever is in flight.
            SearchEvent.RetryClicked -> retry()

            is SearchEvent.ShowClicked -> sendEffect(
                SearchEffect.NavigateToDetail(event.showId, event.name)
            )

            SearchEvent.LinkFailed -> sendEffect(linkFailedEffect(SearchEffect::DisplayMessage))
        }
    }

    /**
     * The field committed [text] (always its current text): saves it, and if it is a new search
     * (its normalized query is not the state's), replaces the content at once (strict: the previous
     * content never stays under a new text), then asks the planner for its load. A trailing or a
     * second inner space keeps the same search, so nothing restarts and the content stays.
     * Idempotent: calling it twice with the same text does nothing the second time.
     *
     * The state moves first: on `Dispatchers.Main.immediate` a load whose answer needs no
     * suspension (cached list, posters in memory) runs inside [SearchLoadPlanner.type] and its
     * result comes back here through [onResult]; it then finds the state already on its query and
     * is applied. *Rejected:* asking the planner first (that answer was dropped and the skeleton
     * stayed for good); deferring every answer with `yield()` (no deferral on an unconfined
     * dispatcher, and a frame later on the phone).
     */
    private fun followField(text: String) {
        savedStateHandle[KEY_QUERY] = text
        val query = SearchQuery.normalize(text)
        if (query == currentState.query) return
        dispatch(SearchResult.QueryChanged(query))
        planner.type(query)
    }

    /**
     * A [result] from outside the field, a load's answer or the connectivity: the field is
     * followed first, so a text written while the answer was on its way is already the state's
     * query and [reduce] drops the older answer, and no state goes out with another text's content.
     * Never inside an edit: the field's committed text is what it reads.
     */
    private fun onResult(result: SearchResult) {
        followField(fieldText)
        dispatch(result)
    }

    /**
     * The field's text again, now, cancelling whatever is in flight: the Retry button and the
     * automatic retry when the connection comes back. *Rejected:* sending `RetryClicked` from the
     * automatic retry, an event that says the user tapped.
     */
    private fun retry() {
        followField(fieldText)
        planner.retry()
    }

    /** Pure transition function. Results of a query that is not the state's are dropped. */
    override fun reduce(state: SearchState, result: SearchResult): SearchState = when (result) {
        is SearchResult.QueryChanged ->
            state.copy(query = result.query, content = waitingContent(result.query))

        is SearchResult.HighlyRatedLoaded -> state.ifCurrent(EMPTY_QUERY) {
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

        // Not tied to a query: the connectivity outlives every search.
        is SearchResult.ConnectivityChanged -> state.copy(isOffline = !result.isOnline)
    }

    /**
     * One load as a cold flow, so the planner's `flatMapLatest` can cancel it: the highly rated
     * shows for a blank query, nothing for one character (the reducer already shows why), a search
     * otherwise.
     */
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

    /** [request] with the delayed skeleton and the posters of the rows on screen preloaded. */
    private fun load(
        query: String,
        request: suspend () -> ShowOutcome<List<Show>>,
        loaded: (List<Show>) -> SearchResult
    ): Flow<SearchResult> = channelFlow {
        val result = imagePreloader.loadWithSkeleton(
            request = request,
            imagesOf = { shows -> shows.take(VISIBLE_ROWS).mapNotNull(Show::posterSmallUrl) },
            onLoading = { send(SearchResult.Loading(query)) },
            onSuccess = loaded,
            onFailure = { error -> SearchResult.Failed(query, error) }
        )
        send(result)
    }

    /**
     * One write to the field, as `snapshotFlow` reports it. A plain class, so two are never equal:
     * `snapshotFlow` drops a value equal to the last one it emitted, but keyboard Search, Retry and
     * every result follow the field ahead of it, before the apply. The field can then return to the
     * last emitted text ("from" → "lost", Search, → "from" in one frame) while the state and the
     * load are "lost": that write must still reach [followField]. *Rejected:* a counter bumped by
     * Search and Retry, read with the text, which made them part of what `snapshotFlow` watched.
     */
    private class FieldWrite(val text: String)
}

/**
 * First state, consistent with the (possibly restored) text: never the highly rated list over a
 * typed query. On first launch or after process death the in-memory cache is empty, so a blank or
 * valid query always needs a request: Loading at once.
 */
private fun initialState(text: String): SearchState {
    val query = SearchQuery.normalize(text)
    return SearchState(query = query, content = waitingContent(query))
}

/** Applies [change] only if the result belongs to the state's [query]; another one is dropped. */
private inline fun SearchState.ifCurrent(query: String, change: SearchState.() -> SearchState) =
    if (query == this.query) change() else this
