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
  `results(fetch)` runs them through a `LatestAttemptRunner` (`:core:architecture:presentation`): `flatMapLatest`
  cancels the running load, its HTTP call included; every replacement is a new attempt, so a repeat is a new value;
  the running attempt is also cancelled in the call, and an answer is delivered only while its attempt is the
  requested one, so a superseded attempt never completes or arrives. *Rejected:* `debounce` before `flatMapLatest` (the old search
  survives the debounce window); the planning inside the ViewModel, testable only through the whole screen.
  - Strict while waiting: the reducer replaces the content at once (`TooShort` or the skeleton).
  - Results carry their query; the reducer drops any that is not the state's (`SearchState.query`, the normalized
    query the content belongs to), and the field is followed before each result is applied, so an answer that
    arrives as the user types is dropped, never shown under the new text.
  - The screen withholds content of another text (`SearchState.contentFor`) in the frame before the state follows.
  - *Rejected:* `launch` per query or `flatMapConcat` / `flatMapMerge` — they either race or wait for obsolete requests.
- **Results are their own internal type** (`SearchResult`: `QueryChanged`, `HighlyRatedLoaded`, `Loading`, `Loaded`,
  `Failed`, each belonging to a query, the blank field for the highly rated list; `DetailResult`: `Loading`, `Loaded`,
  `Failed`) that only the ViewModel `dispatch`es, so even asynchronous outcomes are applied by the reducer. `onEvent`
  takes a `SearchEvent` / `DetailEvent`, so the screen cannot send a result, and the ViewModel and its results are
  `internal`, so no public signature carries domain types (decision "Internal results"). *Rejected:* one event type
  with results the UI must not send by convention.
- **Started in `onInitialize()`, not `init {}`.** The base calls it once, lazily, when `state` is first collected;
  tests control exactly when work starts and no coroutine runs for an unobserved ViewModel.
- **A blank query loads the highly rated shows** (`GetHighlyRatedShowsUseCase`) through the same `flatMapLatest`, so typing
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
  from the `ErrorUi` in state, which made a render model the source of behavior.
- **Query persisted in `SavedStateHandle`**, written by `followField`. After process death the text comes back and the
  planner searches it again at once. The in-memory cache does not survive process death, so that search goes to the
  network.
- **Names with one meaning:** `followField` (the one command that follows the owner), `SearchState.query` (the
  normalized query the content belongs to), `resultsFor(query)` (one load as a flow), `Load.waitsDebounce`, `LatestAttemptRunner.requested`.
- **Automatic retry when back online, only while observed.** Both screens call `NetworkMonitor.retryConnectivityErrors`
  (`:core:architecture:presentation`) in `whileObserved(isReturning)` with the visible content as a stream
  (`reducedState`, or `reducedState.map { … }`), its error (`errorOf`) and the identity of the load in flight, or
  `null` (`loadInFlight`: the skeleton's query in search, a constant for the detail's `Starting` and `Loading`). A
  reconnection (never the initial value) retries at once with `onEvent(Retry)` if the visible error's
  `isConnectivity` is true; with a load in flight, only that exact load's outcome may use the retry, so a new text
  or a cleared field before the answer drops it. A return to the screen online retries only an error already on
  screen. Going offline drops the retry, and a retry failing the same way while online waits for the next
  reconnection: no loop, and an error that happens later while online is never repeated by itself
  ([network-monitor](../archetype/network-monitor.md)). No request is sent for a screen nobody sees, and the
  automatic retry is the manual one. *Rejected:* each ViewModel
  wiring `retryWhenOnline` with its own copy of the rule; passing only the visible error (a load in flight and
  settled content looked the same); a load in flight without identity (a search typed after the reconnection used
  its retry).
- **Repeated Retry taps are harmless, in both screens.** Both run their loads through one `LatestAttemptRunner`: each
  Retry is a new attempt that cancels the previous one in the call, and an answer of a replaced attempt is dropped
  even if it is being delivered as the user taps, so only the last one can produce a result. *Rejected:* a manual
  `Job` in the detail, cancelled by hand and guarded by `ensureActive`; a flow of attempt numbers with
  `flatMapLatest` only (a replaced answer landed after the Retry).
- **Assisted injection for the detail id.** The id is a runtime argument coming from `DetailKey`; Hilt cannot
  provide it. `@AssistedInject` makes it a constructor parameter (`val`, never null, no default) while Hilt still
  provides the use case, the network monitor and the image preloader. *Rejected:* reading it from `SavedStateHandle` by string key — untyped, nullable, and
  coupled to the navigation library.
- **Depends on use cases only**, never on repositories, and uses no hardcoded dispatcher.

## Rules
- `@HiltViewModel internal class`, extend `BaseMviViewModel<XState, XEvent, XResult, XEffect>(initialState)`; search derives it from the
  restored query (`initialState(savedQuery)`), so a restored query never shows the highly rated list.
- Public API is `state`, `effect` and `onEvent` (plus the search field's `query: TextFieldState`); inputs that drive loads are private `LatestAttemptRunner`s (the planner's loads, the detail's attempts).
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
```
```kotlin
/** Typed text waits this long before its request, so fast typing sends one request. */
internal const val DEBOUNCE_MS = 350L

/**
 * Decides which search load runs; a [LatestAttemptRunner] runs it, so every new load cancels the
 * previous one and nothing of a replaced load reaches the screen.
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

    private val loads = LatestAttemptRunner(Load(initialQuery, waitsDebounce = false))

    /** The load whose request has started (its debounce is over), or `null` before the first. */
    private var started: Load? = null

    /** A new search, [query] (normalized, another than the requested one), replaces the load. */
    fun type(query: String) = loads.replace(
        Load(query, waitsDebounce = SearchQuery.parse(query) is SearchQuery.Parsed.Valid)
    )

    /** Keyboard Search: now, if the requested search has not run yet or [failed]. */
    fun submit(failed: Boolean) {
        val requested = loads.requested
        val debouncePending = requested != started
        if (debouncePending || failed) loads.replace(Load(requested.query, waitsDebounce = false))
    }

    /** Retry: the requested search again, now. */
    fun retry() = loads.replace(Load(loads.requested.query, waitsDebounce = false))

    /**
     * The results of the requested loads, each from [fetch] for its query. Only a typed load waits,
     * as its first step, so the old request never outlives the keystroke. One collector only (the
     * ViewModel's): the planner records the started load here.
     */
    fun <R> results(fetch: (query: String) -> Flow<R>): Flow<R> = loads.results { load ->
        flow {
            if (load.waitsDebounce) delay(DEBOUNCE_MS)
            started = load
            emitAll(fetch(load.query))
        }
    }

    /**
     * One load: the normalized [query] and whether it waits for the debounce. A plain class, so two
     * loads are equal only if they are the same one: a load that ran is never mistaken for a newer
     * load of the same text whose debounce is still pending.
     */
    private class Load(val query: String, val waitsDebounce: Boolean)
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
     * Load attempts of [showId]: the first on [onInitialize], one more per Retry. The runner the
     * search planner uses: a Retry cancels the running load in the call (its request included) and
     * an answer of a replaced attempt is dropped even if already on its way, so only the last
     * attempt can reach the screen. *Rejected:* a flow of attempt numbers with `flatMapLatest`
     * only, whose replaced answer still landed after a Retry tapped while it was being delivered.
     */
    private val attempts = LatestAttemptRunner(showId)

    override fun onInitialize() {
        attempts.results(::loadShow)
            .onEach(::dispatch)
            .launchIn(viewModelScope)
    }

    /**
     * Automatic recovery: back online after a connectivity error → reload once, through the same
     * Retry as the button (as search does). Only while the screen is observed: nobody gets a
     * request they cannot see. `Starting` and `Loading` are the load in flight: its outcome alone
     * may use a reconnection's retry. One constant names it: a Retry only shows on an error, so no
     * load here starts while another one runs. The state follows the connectivity, so the error
     * promises a retry only while offline.
     */
    override suspend fun whileObserved(isReturning: Boolean) = coroutineScope {
        launch { followConnectivity() }
        networkMonitor.retryConnectivityErrors(
            isReturning = isReturning,
            visibleContent = reducedState.map { state -> state.content },
            errorOf = { content -> (content as? DetailContent.Error)?.cause },
            loadInFlight = { content ->
                Unit.takeIf {
                    content == DetailContent.Starting || content == DetailContent.Loading
                }
            },
            retry = { attempts.replace(showId) }
        )
    }

    /**
     * The monitor's value in the state while observed, so a network error says it retries by itself
     * only while offline: the retry runs on a reconnection, and none is coming while online. Its
     * own subscription, apart from the retry's: a repeated value only repeats a state, it never
     * retries. A flow that completes (no `ConnectivityManager`, or the system refused the callback)
     * can never report a reconnection, so the state is then online and the note never promises a
     * retry that nothing would run; only a normal completion, since a cancelled one means the
     * screen is no longer observed. *Rejected:* one more parameter of `retryConnectivityErrors`,
     * which would mix the note into the retry rule shared by every screen; keeping the last value
     * after the flow ends, which would leave the note on every network error for the whole session;
     * a monitor contract that its flow never ends, which no screen could check.
     */
    private suspend fun followConnectivity() = networkMonitor.isOnline
        .onCompletion { cause -> if (cause == null) emit(true) }
        .collect { isOnline -> dispatch(DetailResult.ConnectivityChanged(isOnline)) }

    /**
     * Every reduced state, for a test that must see each reduction in the call (the Retry race at
     * every interleaving): [state] passes through `stateIn` on the main thread, a task later, so a
     * test reading it could miss a state that was replaced before that task ran. *Rejected:*
     * reflection on the base class's private state; widening `reducedState` for every screen.
     */
    internal val reducedStates: StateFlow<DetailState> get() = reducedState

    override fun onEvent(event: DetailEvent) = when (event) {
        DetailEvent.RetryClicked -> attempts.replace(showId)

        // Also the recovery of NotFound: going back is the only thing that can help.
        DetailEvent.BackClicked -> sendEffect(DetailEffect.NavigateBack)

        DetailEvent.LinkFailed -> sendEffect(linkFailedEffect(DetailEffect::DisplayMessage))
    }

    override fun reduce(state: DetailState, result: DetailResult): DetailState = when (result) {
        DetailResult.Loading -> state.copy(content = DetailContent.Loading)

        is DetailResult.Loaded -> state.copy(
            content = DetailContent.Success(result.show.toDetailUiModel())
        )

        is DetailResult.Failed -> state.copy(
            content = DetailContent.Error(result.error)
        )

        is DetailResult.ConnectivityChanged -> state.copy(isOffline = !result.isOnline)
    }

    /**
     * One load of [id] as a cold flow, so the runner can cancel it. The skeleton stays until the
     * poster is ready too (the preloader caps the wait), and shows only if both take longer than
     * the loading delay. Errors arrive as `Outcome.Failure`: nothing is caught here.
     */
    private fun loadShow(id: Int): Flow<DetailResult> = channelFlow {
        val result = imagePreloader.loadWithSkeleton(
            request = { getShow(id) },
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
