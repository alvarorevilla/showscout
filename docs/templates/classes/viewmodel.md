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
- **Search pipeline: a `StateFlow` of loads → `flatMapLatest { debounce if typed → search }`**
  ([cancellation](../../architecture/cancellation.md)):
  - Each change of the trimmed text replaces the `Load`, so `flatMapLatest` cancels the running search (and its HTTP
    call) at the keystroke. *Rejected:* `debounce` before `flatMapLatest` — the old search survives the debounce
    window and its answer can land under the new text.
  - A typed load waits 350 ms first, so one request is made per typing pause; a trailing space restarts nothing.
    Whether a text is a new search is decided once, in `onQueryChanged`, and carried by `QueryChanged.isNewSearch`,
    so the reducer stays pure and does not repeat the rule.
  - The restored query, keyboard Search and Retry are immediate loads; every load gets the next `generation`, so a repeat is a new value.
  - Search and Retry read the field ahead of `snapshotFlow` (`syncFieldText`) and bump a snapshot counter it also
    reads (`fieldSyncs`), so it always reports the text after a sync: "lost" sent by Search and the field back to
    "from" within one snapshot apply still searches "from". *Rejected:* `snapshotFlow` without the counter (it drops
    the repeat and "lost" stays requested); dropping the repeat check (a search restarted on every apply).
  - Strict while waiting: the reducer replaces the content at once (`TooShort` or the skeleton).
  - Results carry their query; the reducer drops any that is not the field's (safety net).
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
- **Loading only after 150 ms.** `withDelayedLoading` (`:core:architecture:presentation`) sends `Loading` only if the
  work is still running after `LOADING_DELAY_MS`, and cancels it when the result arrives, so cache hits render the
  result directly, without a one-frame skeleton. Verified with virtual time.
- **Query capped at 100 characters while typing** by the field's `InputTransformation` (`SearchQueryCap`), which
  trims the inserted range with the domain's `SearchQuery.MAX_LENGTH` and the same emoji rule as `SearchQuery.parse`,
  so the state cannot grow without bound; `parse` caps every request.
- **Automatic retry decided from the domain error.** `SearchContent.Error` keeps the `DataError` (`cause`) and draws
  its `errorUi`; the ViewModel retries when back online if `cause.isConnectivity`. *Rejected:* reading the rule back
  from the `ErrorUi` in state, which made a render model the source of behaviour.
- **Query persisted in `SavedStateHandle`.** After process death the text comes back and the pipeline searches it
  again. The in-memory cache does not survive process death, so that search goes to the network.
- **Names with one meaning:** `requestedLoad` (the load the screen wants), `resultsFor(query)` (one load as a flow),
  `withSkeletonAndPosters` (Loading after 150 ms and the posters preloaded), `Load.waitsDebounce`; the class KDoc
  lists where the query lives (field, `SavedStateHandle`, state, requested load).
- **Automatic retry when back online, only while observed.** The ViewModel collects `NetworkMonitor.reconnections()`
  (only a return to online, never the initial value) in `whileObserved(isReturning)`, so it runs only while the screen's state
  is observed: no request is sent for a screen nobody sees. It sends `onEvent(Retry)` only if the visible error's
  recovery is `RetryWhenOnline` ([network-monitor](../archetype/network-monitor.md)); both screens use this one path,
  so the automatic retry is the manual one, through `NetworkMonitor.retryWhenOnline`: on every reconnection, and
  once when the user comes back to the screen already online (a reconnection while nobody watched was not seen). *Rejected:* the detail calling `load()` from the watcher (two paths
  for one action).
- **Repeated Retry taps are harmless.** Each tap is a new load (next `generation`); `flatMapLatest` cancels the previous attempt, so
  only the last one can produce a result.
- **Assisted injection for the detail id.** The id is a runtime argument coming from `DetailKey`; Hilt cannot
  provide it. `@AssistedInject` makes it a constructor parameter (`val`, never null, no default) while Hilt still
  provides the use case, the network monitor and the image preloader. *Rejected:* reading it from `SavedStateHandle` by string key — untyped, nullable, and
  coupled to the navigation library.
- **Depends on use cases only**, never on repositories, and uses no hardcoded dispatcher.

## Rules
- `@HiltViewModel internal class`, extend `BaseMviViewModel<XState, XEvent, XResult, XEffect>(initialState)`; search derives it from the
  restored query (`initialState(savedQuery)`), so a restored query never shows the top-rated list.
- Public API is `state`, `effect` and `onEvent` (plus the search field's `query: TextFieldState`); inputs that drive flows are private `MutableStateFlow`s.
- Start long-lived work in `onInitialize()`; launch it in `viewModelScope`. Work that must run only while the
  screen is observed (the reconnect watcher) goes in `whileObserved(isReturning)`, suspending, not launched.
- Keep `reduce` pure: no I/O, no `launch`, no effects. Map domain → UI model inside the reducer.
- A user event that changes the state does so through a result (`onQueryChanged` dispatches `QueryChanged`): one reducer, over results only.
- Runtime arguments via `@AssistedInject` + `@AssistedFactory`; user-entered UI state (the query) in `SavedStateHandle`; constants are named.
- Errors become `ErrorUi` in the reducer; automatic retry only for `Recovery.RetryWhenOnline`.
- No string literals: named constants (user text in `strings.xml`).

## Template
Copied from the code: search, then detail (assisted injection for the id).
```kotlin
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
        Load(SearchQuery.normalize(currentState.query), waitsDebounce = false)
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

    /** Whether the visible error is one a reconnection can fix (the domain's rule). */
    private fun errorWaitsForNetwork(): Boolean =
        (currentState.content as? SearchContent.Error)?.cause?.isConnectivity == true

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
        val trimmed = SearchQuery.normalize(text)
        val isNewSearch = trimmed != requestedLoad.value.query
        // A new search replaces the previous content at once (reducer).
        dispatch(SearchResult.QueryChanged(text, isNewSearch))
        if (isNewSearch) {
            val typed = SearchQuery.parse(trimmed) is SearchQuery.Parsed.Valid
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
        SearchQuery.normalize(text),
        waitsDebounce,
        generation = requestedLoad.value.generation + 1
    )

    /** Pure transition function. Results of a query that is no longer the field's are dropped. */
    override fun reduce(state: SearchState, result: SearchResult): SearchState = when (result) {
        // Strict: a new search never shows the previous one's content, not even while it waits.
        is SearchResult.QueryChanged -> if (result.isNewSearch) {
            val trimmed = SearchQuery.normalize(result.query)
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
            copy(content = SearchContent.Error(result.error))
        }
    }

    /**
     * One load as a cold flow, so `flatMapLatest` can cancel it: the top-rated shows for a blank
     * query, nothing for one character (the reducer already shows why), a search otherwise.
     */
    private fun resultsFor(query: String): Flow<SearchResult> =
        when (val parsed = SearchQuery.parse(query)) {
            SearchQuery.Parsed.Blank -> withSkeletonAndPosters(
                query,
                request = { getTopRatedShows(Unit) },
                loaded = SearchResult::TopRatedLoaded
            )

            SearchQuery.Parsed.TooShort -> emptyFlow()

            is SearchQuery.Parsed.Valid -> withSkeletonAndPosters(
                query,
                request = { searchShows(parsed.query) },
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
            request().onSuccess { shows ->
                imagePreloader.preload(shows.take(VISIBLE_ROWS).mapNotNull(Show::posterSmallUrl))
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
    SearchState(query = query, content = waitingContent(SearchQuery.normalize(query)))

/**
 * What the screen shows under a field holding [fieldText]. The field changes at once; this state
 * follows a few dispatches later, so until it does, its content belongs to the previous text and
 * the screen shows what a new search shows instead: never a result of a previous search.
 */
internal fun SearchState.contentFor(fieldText: CharSequence): SearchContent {
    val fieldQuery = SearchQuery.normalize(fieldText.toString())
    val stateQuery = SearchQuery.normalize(query)
    return if (fieldQuery == stateQuery) content else waitingContent(fieldQuery)
}

/** The content while [trimmed]'s answer is pending: why nothing is searched, or the skeleton. */
private fun waitingContent(trimmed: String): SearchContent =
    if (SearchQuery.parse(trimmed) == SearchQuery.Parsed.TooShort) {
        SearchContent.TooShort
    } else {
        SearchContent.Loading
    }

/** Applies [change] only if the result belongs to the field's [query]; an older one is dropped. */
private inline fun SearchState.ifCurrent(query: String, change: SearchState.() -> SearchState) =
    if (query == SearchQuery.normalize(this.query)) change() else this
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
     * The load in flight; a Retry cancels it, so only the last attempt can update the screen. A
     * plain `Job`, not the search's flow of loads: there is one id and nothing to debounce.
     */
    private var loadJob: Job? = null

    override fun onInitialize() = load()

    /**
     * Automatic recovery: back online after a network error → reload once, through the same Retry
     * as the button (as search does). Only while the screen is observed: nobody gets a request they
     * cannot see.
     */
    override suspend fun whileObserved(isReturning: Boolean) {
        networkMonitor.retryWhenOnline(
            returning = isReturning,
            shouldRetry = ::errorWaitsForNetwork,
            retry = { onEvent(DetailEvent.Retry) }
        )
    }

    /** Whether the visible error is one a reconnection can fix (the domain's rule). */
    private fun errorWaitsForNetwork(): Boolean =
        (currentState.content as? DetailContent.Error)?.cause?.isConnectivity == true

    override fun onEvent(event: DetailEvent) = when (event) {
        DetailEvent.Retry -> load()

        // Also the recovery of NotFound: going back is the only thing that can help.
        DetailEvent.BackClicked -> sendEffect(DetailEffect.NavigateBack)

        DetailEvent.LinkFailed -> sendEffect(
            DetailEffect.ShowMessage(R.string.error_no_app_for_link)
        )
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
     * Cancels the previous load and starts a new one. Loading is shown only if the answer and the
     * poster take longer than [LOADING_DELAY_MS]. Errors arrive as `Outcome.Failure`: nothing is
     * caught here.
     */
    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            // Internal results go straight to the reducer, as in search; `onEvent` is the UI's
            // door.
            val result = withDelayedLoading(onLoading = { dispatch(DetailResult.Loading) }) {
                // The skeleton stays until the poster is ready too (at most 3 s).
                getShow(showId).onSuccess { show ->
                    show.posterLargeUrl?.let { poster -> imagePreloader.preload(listOf(poster)) }
                }
            }
            // A cancelled load (a newer Retry) never reaches the screen.
            ensureActive()
            dispatch(
                result.fold(onSuccess = DetailResult::Loaded, onFailure = DetailResult::Failed)
            )
        }
    }

    /** Used by the navigation entry through `hiltViewModel(creationCallback = …)`. */
    @AssistedFactory
    interface Factory {
        fun create(showId: Int): DetailViewModel
    }
}
```
Shared pieces: `withDelayedLoading` / `LOADING_DELAY_MS` and `ImagePreloader` (`:core:architecture:presentation`) and
`NetworkMonitor.retryWhenOnline` (`:core:common`).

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
