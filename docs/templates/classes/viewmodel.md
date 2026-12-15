# Class — ViewModel

`:feature:shows:presentation` · pkg `presentation.search` / `presentation.detail` · extends `BaseMviViewModel<S, E, R, F>`

## Purpose
Owns the screen state and turns events into new states through a pure reducer. `SearchViewModel` runs the search as
a cancellable flow; `DetailViewModel` loads one show whose id it receives through assisted injection.

## Why it is designed this way
- **MVI with a reducer** ([base](../archetype/base-mvi-viewmodel.md)). The UI has one entry point, `onEvent`; state
  changes only through `reduce(state, result)`, a pure function that is unit-tested without coroutines. One-off
  actions go to `sendEffect`. *Rejected:* several public functions each mutating a `MutableStateFlow` — state
  transitions become scattered and hard to test exhaustively.
- **`onEvent` routes, `reduce` computes.** `onEvent` decides side effects (replace the load, send
  an effect) for user events; `reduce` applies results and never launches work. Both use exhaustive `when` without `else`.
- **One owner of the text: the field's `TextFieldState`** ([cancellation](../../architecture/cancellation.md)).
  The saved copy, the normalized query and the load are derived from it by one command, `followField(text)`: it saves
  the text and, if its normalized query is not the state's, dispatches `QueryChanged` first (a load may answer inside
  the next call on `Main.immediate`) and then asks the planner for the load. It runs after every committed write, of
  any kind (`snapshotFlow` of a never-equal `FieldWrite`), and before keyboard Search, Retry and every result; nothing
  runs inside an edit. *Rejected:* following edits from the field's `InputTransformation` (it runs before the edit
  commits, on cursor moves, and never for Clear, undo or programmatic writes); copies of the text in the state, the
  saved handle and the loads, kept in step by a snapshot counter.
- **Load planning in `SearchLoadPlanner`**, a small class tested on its own: `type(query)` replaces the load for a new
  search (a valid query waits 350 ms first; blank and one character run at once), `submit(failed)` runs
  the requested search now if its debounce is pending or it failed, `retry()` always runs it now, and
  `results(fetch)` is the `flatMapLatest` that cancels the running load, its HTTP call included. Every load
  has the next `attempt`, so a repeat is a new value; `replace()` also cancels the running load in the call, and an
  answer is delivered only while its load is the requested one, so a superseded attempt never completes or arrives. *Rejected:* `debounce` before `flatMapLatest` (the old search
  survives the debounce window); the planning inside the ViewModel, testable only through the whole screen.
  - Strict while waiting: the reducer replaces the content at once (`TooShort` or the skeleton).
  - Results carry their query; the reducer drops any that is not the state's (`SearchState.query`, the normalized
    query the content belongs to), and the field is followed before each result is applied, so an answer that
    arrives as the user types is dropped, never shown under the new text.
  - The screen withholds content of another text (`SearchState.contentFor`) in the frame before the state follows.
  - *Rejected:* `launch` per query or `flatMapConcat` / `flatMapMerge` — they either race or wait for obsolete requests.
- **Results are their own internal type** (`SearchResult`: `QueryChanged`, `TopRatedLoaded`, `Loading`, `Loaded`,
  `Failed`, each belonging to a query, the blank field for the top-rated list; `DetailResult`: `Loading`, `Loaded`,
  `Failed`) that only the ViewModel `dispatch`es, so even asynchronous outcomes are applied by the reducer. `onEvent`
  takes a `SearchEvent` / `DetailEvent`, so the screen cannot send a result, and the ViewModel and its results are
  `internal`, so no public signature carries domain types (decision "Internal results"). *Rejected:* one event type
  with results the UI must not send by convention.
- **Started in `onInitialize()`, not `init {}`.** The base calls it once, lazily, when `state` is first collected;
  tests control exactly when work starts and no coroutine runs for an unobserved ViewModel.
- **A blank query loads the top-rated shows** (`GetTopRatedShowsUseCase`) through the same `flatMapLatest`, so typing
  cancels it and clearing the field cancels the search. One character shows `TooShort` at once, decided by the reducer
  ("type at least 2 characters"; nothing is searched), asking the domain's `SearchQuery.parse`: a text that is not
  `Valid` cannot reach the use case.
- **The skeleton stays until the posters on screen are loaded** (`ImagePreloader`, at most 3 s), so the screen
  appears complete.
- **Loading only after 150 ms, one helper for both screens.** `loadWithSkeleton` (`:core:architecture:presentation`,
  over `withDelayedLoading`) sends `Loading` only if the request and the images are still running after
  `LOADING_DELAY_MS`, preloads the images of a success and folds the outcome into the screen's result, so cache hits
  render directly, without a one-frame skeleton. Verified with virtual time.
- **Query capped at 100 characters while typing** by the field's `InputTransformation` (`SearchQueryCap`, its only
  one: it changes input and runs no side effect), which
  trims the inserted range with the domain's `SearchQuery.MAX_LENGTH` and the same emoji rule as `SearchQuery.parse`,
  so the state cannot grow without bound; `parse` caps every request.
- **Automatic retry decided from the domain error.** `SearchContent.Error` keeps the `DataError` (`cause`) and draws
  its `errorUi`; the ViewModel retries when back online if `cause.isConnectivity`. *Rejected:* reading the rule back
  from the `ErrorUi` in state, which made a render model the source of behaviour.
- **Query persisted in `SavedStateHandle`**, written by `followField`. After process death the text comes back and the
  planner searches it again at once. The in-memory cache does not survive process death, so that search goes to the
  network.
- **Names with one meaning:** `followField` (the one command that follows the owner), `SearchState.query` (the
  normalized query the content belongs to), `resultsFor(query)` (one load as a flow), `Load.waitsDebounce`, `Load.attempt`.
- **Automatic retry when back online, only while observed.** Both screens call `NetworkMonitor.retryConnectivityErrors`
  (`:core:architecture:presentation`) in `whileObserved(isReturning)` with the visible error: on every reconnection
  (never the initial value), and once when the user comes back to the screen already online, it sends
  `onEvent(Retry)` if that error's `isConnectivity` is true ([network-monitor](../archetype/network-monitor.md)). No
  request is sent for a screen nobody sees, and the automatic retry is the manual one. *Rejected:* each ViewModel
  wiring `retryWhenOnline` with its own copy of the rule.
- **Repeated Retry taps are harmless, in both screens.** Each search Retry is a new load (next `attempt`); each detail
  Retry is the next value of its `attempts` flow. `flatMapLatest` cancels the previous attempt, so only the last one
  can produce a result. *Rejected:* a manual `Job` in the detail, cancelled by hand and guarded by `ensureActive`.
- **Assisted injection for the detail id.** The id is a runtime argument coming from `DetailKey`; Hilt cannot
  provide it. `@AssistedInject` makes it a constructor parameter (`val`, never null, no default) while Hilt still
  provides the use case, the network monitor and the image preloader. *Rejected:* reading it from `SavedStateHandle` by string key — untyped, nullable, and
  coupled to the navigation library.
- **Depends on use cases only**, never on repositories, and uses no hardcoded dispatcher.

## Rules
- `@HiltViewModel internal class`, extend `BaseMviViewModel<XState, XEvent, XResult, XEffect>(initialState)`; search derives it from the
  restored query (`initialState(savedQuery)`), so a restored query never shows the top-rated list.
- Public API is `state`, `effect` and `onEvent` (plus the search field's `query: TextFieldState`); inputs that drive flows are private `MutableStateFlow`s (the planner's loads, the detail's attempts).
- Start long-lived work in `onInitialize()`; launch it in `viewModelScope`. Work that must run only while the
  screen is observed (the reconnect watcher) goes in `whileObserved(isReturning)`, suspending, not launched.
- Keep `reduce` pure: no I/O, no `launch`, no effects. Map domain → UI model inside the reducer.
- A user event that changes the state does so through a result (`followField` dispatches `QueryChanged`): one reducer, over results only.
- Runtime arguments via `@AssistedInject` + `@AssistedFactory`; user-entered UI state (the query) in `SavedStateHandle`; constants are named.
- The state keeps the `DataError`; the screen draws its `errorUi`; automatic retry only when `isConnectivity`.
- No string literals: named constants (user text in `strings.xml`).

## Template
Copied from the code: search (the ViewModel, then its planner), then detail (assisted injection for the id).
```kotlin
/** Where the field's text is saved in the `SavedStateHandle`, to survive process death. */
internal const val KEY_QUERY = "query"

/**
 * Rows on screen without scrolling (and skeleton rows): their posters are loaded before showing.
 */
internal const val VISIBLE_ROWS = 8

/**
 * Search screen, also the start screen: a blank query shows the top-rated shows.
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
     * A load's [result]: the field is followed first, so a text written while the answer was on
     * its way is already the state's query and [reduce] drops the older answer. Never inside an
     * edit: the field's committed text is what it reads.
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
 * First state, consistent with the (possibly restored) text: never the top-rated list over a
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
```
```kotlin
/** Typed text waits this long before its request, so fast typing sends one request. */
internal const val DEBOUNCE_MS = 350L

/**
 * Decides which search load runs, and runs it so that every new load cancels the previous one.
 *
 * - [type]: a new search replaces the load at once, cancelling the one in flight, its HTTP request
 *   included; only a long-enough text then waits [DEBOUNCE_MS], so fast typing sends one request.
 * - [submit] (keyboard Search): runs the requested search now if its debounce is still pending or
 *   it failed; a search that already ran and succeeded is not sent again.
 * - [retry] (Retry button, back online): runs the requested search now, always.
 *
 * The planner never reads the field and never decides what a new search is: the ViewModel does,
 * against its state, and tells the planner the normalized query. It holds no copy of the text,
 * only the load it asked for. Plain state, no lock: every call comes from the main thread
 * (`viewModelScope`, no `flowOn`). *Rejected:* the planning inside the ViewModel, where the
 * requested load, the started load and a sync counter were mixed with the reducer and could only
 * be tested through the whole screen.
 *
 * @param initialQuery the normalized query the field starts with (blank, or restored after process
 *   death): it loads at once, without the debounce.
 */
internal class SearchLoadPlanner(initialQuery: String) {

    private val requested = MutableStateFlow(Load(initialQuery, waitsDebounce = false, attempt = 0))

    /** The load whose request has started (its debounce is over), or `null` before the first. */
    private var started: Load? = null

    /** The coroutine of the running load, cancelled by the next [replace] (see [results]). */
    private var running: Job? = null

    /** A new search, [query] (normalized, another than the requested one), replaces the load. */
    fun type(query: String) =
        replace(query, waitsDebounce = SearchQuery.parse(query) is SearchQuery.Parsed.Valid)

    /** Keyboard Search: now, if the requested search has not run yet or [failed]. */
    fun submit(failed: Boolean) {
        val debouncePending = requested.value != started
        if (debouncePending || failed) replace(requested.value.query, waitsDebounce = false)
    }

    /** Retry: the requested search again, now. */
    fun retry() = replace(requested.value.query, waitsDebounce = false)

    /**
     * The results of the requested loads, each from [fetch] for its query. `flatMapLatest`: a new
     * load cancels the running one, debounce or request; only a typed load waits, as its first
     * step, so the old request never outlives the keystroke.
     *
     * Strict about superseded loads, on any dispatcher:
     * - [replace] cancels the running load itself, in the call: with a queued main dispatcher
     *   `flatMapLatest` cancels it only at its next dispatch, and a request answering at that very
     *   instant completed first;
     * - each answer travels with its load and is dropped on delivery unless that load is still the
     *   requested one, so an answer already in `flatMapLatest`'s buffer when a Retry or a Search of
     *   the same query replaced its load never arrives. Dropping by query could not tell two
     *   attempts of one query apart.
     *
     * One collector only (the ViewModel's): the planner records the started and the running load
     * here, so a second collector would run every load twice and overwrite both.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun <R> results(fetch: (query: String) -> Flow<R>): Flow<R> = requested
        .flatMapLatest { load ->
            flow {
                running = currentCoroutineContext().job
                if (load.waitsDebounce) delay(DEBOUNCE_MS)
                started = load
                emitAll(fetch(load.query).map { result -> Answer(load, result) })
            }
        }
        .filter { answer -> answer.load == requested.value }
        .map { answer -> answer.result }

    /** A new [Load] (the next attempt), so even the same query replaces the last one. */
    private fun replace(query: String, waitsDebounce: Boolean) {
        running?.cancel()
        requested.update { last -> Load(query, waitsDebounce, last.attempt + 1) }
    }

    /**
     * One load: the normalized [query] and whether it waits for the debounce. Every load has the
     * next [attempt], so two are equal only if they are the same load (a `StateFlow` drops repeats,
     * and a Retry of the same query must still replace it).
     */
    private data class Load(val query: String, val waitsDebounce: Boolean, val attempt: Int)

    /** One [result] of [load]'s fetch, delivered only while [load] is the requested one. */
    private class Answer<R>(val load: Load, val result: R)
}
```
```kotlin
/**
 * Detail screen. [showId] comes from navigation at runtime, so it is assisted: typed, non-null and
 * impossible to forget; the use case and the monitor come from Hilt. Only the id travels: the show
 * is read from the repository (and its detail cache), so the screen also works after process death.
 * Internal, like its [DetailResult]s: only this module's route creates it.
 */
@HiltViewModel(assistedFactory = DetailViewModel.Factory::class)
internal class DetailViewModel @AssistedInject constructor(
    @Assisted private val showId: Int,
    private val getShow: GetShowUseCase,
    private val networkMonitor: NetworkMonitor,
    private val imagePreloader: ImagePreloader
) : BaseMviViewModel<DetailState, DetailEvent, DetailResult, DetailEffect>(
    DetailState()
) {

    /**
     * Load attempts: the first on [onInitialize], one more per Retry. Each new value replaces the
     * running load through `flatMapLatest`, which cancels it (its request included), so only the
     * last attempt can reach the screen; the same pipeline as the search's loads. *Rejected:* a
     * manual `Job` cancelled by hand, with an `ensureActive` guard before dispatching.
     */
    private val attempts = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun onInitialize() {
        attempts
            .flatMapLatest { loadShow() }
            .onEach(::dispatch)
            .launchIn(viewModelScope)
    }

    /**
     * Automatic recovery: back online after a connectivity error → reload once, through the same
     * Retry as the button (as search does). Only while the screen is observed: nobody gets a
     * request they cannot see.
     */
    override suspend fun whileObserved(isReturning: Boolean) =
        networkMonitor.retryConnectivityErrors(
            returning = isReturning,
            visibleError = { (currentState.content as? DetailContent.Error)?.cause },
            retry = { onEvent(DetailEvent.Retry) }
        )

    override fun onEvent(event: DetailEvent) = when (event) {
        DetailEvent.Retry -> attempts.update { attempt -> attempt + 1 }

        // Also the recovery of NotFound: going back is the only thing that can help.
        DetailEvent.BackClicked -> sendEffect(DetailEffect.NavigateBack)

        DetailEvent.LinkFailed -> sendEffect(linkFailedEffect(DetailEffect::ShowMessage))
    }

    override fun reduce(state: DetailState, result: DetailResult): DetailState = when (result) {
        DetailResult.Loading -> state.copy(content = DetailContent.Loading)

        is DetailResult.Loaded -> state.copy(
            content = DetailContent.Success(result.show.toDetailUiModel())
        )

        is DetailResult.Failed -> state.copy(
            content = DetailContent.Error(result.error)
        )
    }

    /**
     * One load as a cold flow, so `flatMapLatest` can cancel it. The skeleton stays until the
     * poster is ready too (the preloader caps the wait), and shows only if both take longer than
     * the loading delay. Errors arrive as `Outcome.Failure`: nothing is caught here.
     */
    private fun loadShow(): Flow<DetailResult> = channelFlow {
        val result = imagePreloader.loadWithSkeleton(
            request = { getShow(showId) },
            imagesOf = { show -> listOfNotNull(show.posterLargeUrl) },
            onLoading = { send(DetailResult.Loading) },
            onSuccess = DetailResult::Loaded,
            onFailure = DetailResult::Failed
        )
        send(result)
    }

    /** Used by the navigation entry through `hiltViewModel(creationCallback = …)`. */
    @AssistedFactory
    interface Factory {
        fun create(showId: Int): DetailViewModel
    }
}
```
Shared pieces: `loadWithSkeleton` / `withDelayedLoading` / `LOADING_DELAY_MS`, `ImagePreloader` and
`retryConnectivityErrors` (`:core:architecture:presentation`); `linkFailedEffect` (`presentation.common`).

## How to test it
Use `MainDispatcherRule(StandardTestDispatcher())`, a `FakeShowRepository` behind the real use case, and Turbine on
`state` / `effect`; advance virtual time past the debounce and assert that a slower earlier query never overwrites a
later one. See [test-viewmodel](../tests/test-viewmodel.md) and [fake](../tests/fake.md).

## Common mistakes it prevents
- Stale search results replacing newer ones (race between overlapping requests).
- One request per keystroke and a flickering skeleton (also on cache hits).
- Losing the typed query when Android kills the app in the background.
- Users stuck on "No connection" after the network is back.
- Automatic retries sent for a screen nobody is looking at.
- Retry doing nothing because the query did not change.
- Work started in `init {}` before anyone observes, which makes tests nondeterministic.
- Untyped, nullable navigation arguments read from string keys.
