package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.then
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.alvarorevilla.showscout.core.architecture.presentation.BaseMviViewModel
import com.alvarorevilla.showscout.core.architecture.presentation.ImagePreloader
import com.alvarorevilla.showscout.core.architecture.presentation.loadWithSkeleton
import com.alvarorevilla.showscout.core.architecture.presentation.retryConnectivityErrors
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.feature.shows.domain.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.SearchQuery
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.usecase.GetTopRatedShowsUseCase
import com.alvarorevilla.showscout.feature.shows.domain.usecase.SearchShowsUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.common.linkFailedEffect
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/** Where the field's text is saved in the `SavedStateHandle`, to survive process death. */
internal const val KEY_QUERY = "query"

/**
 * Rows on screen without scrolling (and skeleton rows): their posters are loaded before showing.
 */
internal const val VISIBLE_ROWS = 8

/**
 * Search screen, also the start screen: a blank query shows the top-rated shows.
 *
 * One owner of the text: the field's [query]. Everything else is derived from it by one command,
 * [followField], which takes the field's text and updates, in order, the saved copy (process
 * death), the [SearchLoadPlanner] (what is loaded) and, for a new search, the state (through
 * [reduce]). It runs on every user edit ([inputTransformation], same frame), on every other write
 * to the field (`snapshotFlow`), and before keyboard Search, Retry and every result, so each of
 * them acts on the text the user sees, never on an older copy.
 *
 * The planner runs the loads (debounce for typed text only, `flatMapLatest` cancellation down to
 * the HTTP call); each result carries its query and [reduce] drops any that is not the state's, so
 * an older answer never reaches the screen. The screen sends only [SearchEvent]s. Internal, like
 * its results: only this module's route creates it.
 *
 * *Rejected:* the text copied into the state, the saved handle, the requested load and the started
 * load, kept in step by a snapshot counter and re-checked by the screen in composition.
 */
@HiltViewModel
internal class SearchViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val searchShows: SearchShowsUseCase,
    private val getTopRatedShows: GetTopRatedShowsUseCase,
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

    /**
     * The field's input transformation: the domain's length cap ([SearchQueryCap]), then this
     * ViewModel following the text the edit commits. Every user edit (typing, paste, the keyboard's
     * suggestions) goes through it, so the state follows the field in the same frame: the screen
     * draws `state.content` as is and the previous text's rows never show under a new one.
     * *Rejected:* following the field only through `snapshotFlow`, which sees an edit after the
     * snapshot apply, a frame after the field shows it; and the screen re-deriving the content from
     * the field in composition, which recomposed it on every keystroke.
     */
    val inputTransformation: InputTransformation = SearchQueryCap.then(FieldFollower())

    private val planner = SearchLoadPlanner(initialText = fieldText)

    /** The field's text now. */
    private val fieldText: String get() = query.text.toString()

    override fun onInitialize() {
        // Every write to the field, also the ones that skip the input transformation (a restored
        // or programmatic text): the planner never misses the field's last text.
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
     * cannot see.
     */
    override suspend fun whileObserved(isReturning: Boolean) =
        networkMonitor.retryConnectivityErrors(
            returning = isReturning,
            visibleError = { (currentState.content as? SearchContent.Error)?.cause },
            retry = { onEvent(SearchEvent.Retry) }
        )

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
            SearchEvent.Retry -> {
                followField(fieldText)
                planner.retry()
            }

            is SearchEvent.ShowClicked -> sendEffect(
                SearchEffect.NavigateToDetail(event.showId, event.name)
            )

            SearchEvent.LinkFailed -> sendEffect(linkFailedEffect(SearchEffect::ShowMessage))
        }
    }

    /**
     * The field shows [text] (always its current text): saves it, and if it is a new search, asks
     * the planner for its load and replaces the content at once (strict: the previous content never
     * stays under a new text). A trailing or a second inner space keeps the same search, so nothing
     * restarts and the content stays. Idempotent: calling it twice with the same text does nothing
     * the second time.
     */
    private fun followField(text: String) {
        savedStateHandle[KEY_QUERY] = text
        if (!planner.isNewSearch(text)) return
        planner.type(text)
        dispatch(SearchResult.QueryChanged(planner.query))
    }

    /**
     * A load's [result]: the field is followed first, so a text typed while the answer was on its
     * way is already the state's query and [reduce] drops the older answer.
     */
    private fun onResult(result: SearchResult) {
        followField(fieldText)
        dispatch(result)
    }

    /** Pure transition function. Results of a query that is not the state's are dropped. */
    override fun reduce(state: SearchState, result: SearchResult): SearchState = when (result) {
        is SearchResult.QueryChanged ->
            SearchState(query = result.query, content = waitingContent(result.query))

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
            copy(content = SearchContent.Error(result.error))
        }
    }

    /**
     * One load as a cold flow, so the planner's `flatMapLatest` can cancel it: the top-rated shows
     * for a blank query, nothing for one character (the reducer already shows why), a search
     * otherwise.
     */
    private fun resultsFor(query: String): Flow<SearchResult> =
        when (val parsed = SearchQuery.parse(query)) {
            SearchQuery.Parsed.Blank -> load(
                query,
                request = { getTopRatedShows(Unit) },
                loaded = SearchResult::TopRatedLoaded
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

    /** Reports each user edit, with the text it commits, before the field shows it. */
    private inner class FieldFollower : InputTransformation {
        override fun TextFieldBuffer.transformInput() = followField(toString())
    }

    /**
     * One write to the field, as `snapshotFlow` reports it. A plain class, so two are never equal:
     * `snapshotFlow` drops a value equal to the last one it emitted, and after keyboard Search or
     * Retry followed the field ahead of it, the field can return to that last text ("from" →
     * "lost", Search, → "from" in one frame) while the load is "lost": that write must still reach
     * [followField]. *Rejected:* a counter bumped by Search and Retry, read with the text, which
     * made Search and Retry part of what `snapshotFlow` watched.
     */
    private class FieldWrite(val text: String)
}

/**
 * First state, consistent with the (possibly restored) text: never the top-rated list over a
 * typed query. On first launch or after process death the in-memory cache is empty, so a blank or
 * valid query always needs a request: Loading at once.
 */
private fun initialState(text: String): SearchState {
    val query = SearchQuery.normalize(text)
    return SearchState(query = query, content = waitingContent(query))
}

/** The content while [query]'s answer is pending: why nothing is searched, or the skeleton. */
private fun waitingContent(query: String): SearchContent =
    if (SearchQuery.parse(query) == SearchQuery.Parsed.TooShort) {
        SearchContent.TooShort
    } else {
        SearchContent.Loading
    }

/** Applies [change] only if the result belongs to the state's [query]; another one is dropped. */
private inline fun SearchState.ifCurrent(query: String, change: SearchState.() -> SearchState) =
    if (query == this.query) change() else this
