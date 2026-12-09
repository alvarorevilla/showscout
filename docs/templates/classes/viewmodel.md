# Class — ViewModel

`:feature:shows:presentation` · pkg `presentation.search` / `presentation.detail` · extends `BaseMviViewModel<S, E, F>`

## Purpose
Owns the screen state and turns events into new states through a pure reducer. `SearchViewModel` runs the search as
a cancellable flow; `DetailViewModel` loads one show whose id it receives through assisted injection.

## Why it is designed this way
- **MVI with a reducer** ([base](../archetype/base-mvi-viewmodel.md)). The UI has one entry point, `onEvent`; state
  changes only through `reduce(state, event)`, a pure function that is unit-tested without coroutines. One-off
  actions go to `sendEffect`. *Rejected:* several public functions each mutating a `MutableStateFlow` — state
  transitions become scattered and hard to test exhaustively.
- **`onEvent` routes, `reduce` computes.** `onEvent` decides side effects (update the query flow, bump retry, send
  an effect); `reduce` never launches work. Both use exhaustive `when` without `else`.
- **Search pipeline: `merge(start, debounce, submitted) → map(trim) → distinctUntilChanged → combine(retry) → flatMapLatest`**
  ([cancellation](../../architecture/cancellation.md)):
  - `restored`: the starting query (blank on first launch, or saved before process death) runs at once, without
    waiting for the debounce.
  - `debounce(350)` waits until the user pauses typing, so one request is made per pause, not per keystroke.
  - `merge(submitted)`: the keyboard's Search action emits the query at once, skipping the wait; when the debounce
    later emits the same text, `distinctUntilChanged` drops it, so it is never searched twice.
  - `map(trim)` + `distinctUntilChanged` skip queries that differ only by whitespace or did not change.
  - `combine(retry)` re-emits the same query when the retry counter changes; this is the only way past
    `distinctUntilChanged`, and it keeps retries inside the same cancellable pipeline.
  - `flatMapLatest` cancels the previous search coroutine (and its HTTP call) when a new query arrives, so a slow
    stale response can never overwrite a newer one. *Rejected:* `launch` per query or `flatMapConcat` /
    `flatMapMerge` — they either race or wait for obsolete requests.
- **Results become internal events** (`Loading`, `Loaded`, `TopRatedLoaded`, `Failed`, `QueryTooShort`) that go through `dispatch`, so even
  asynchronous outcomes are applied by the reducer.
- **Started in `onInitialize()`, not `init {}`.** The base calls it once, lazily, when `state` is first collected;
  tests control exactly when work starts and no coroutine runs for an unobserved ViewModel.
- **A blank query loads the top-rated shows** (`GetTopRatedShowsUseCase`) through the same `flatMapLatest`, so typing
  cancels it and clearing the field cancels the search. One character emits `QueryTooShort` without `Loading`
  ("type at least 2 characters", no skeleton flash). The use case enforces the same rule for the domain.
- **The skeleton stays until the posters on screen are loaded** (`ImagePreloader`, at most 3 s), so the screen
  appears complete.
- **Loading only after 150 ms.** `withDelayedLoading` (`:core:architecture:presentation`) sends `Loading` only if the
  work is still running after `LOADING_DELAY_MS`, and cancels it when the result arrives, so cache hits render the
  result directly, without a one-frame skeleton. Verified with virtual time.
- **Query capped at 100 characters** in `onEvent` with `SearchShowsUseCase.cap` (the domain rule next to the minimum,
  never splitting an emoji), so neither the state nor the URL can grow without bound.
- **Query persisted in `SavedStateHandle`.** After process death the text comes back and the pipeline searches it
  again. The in-memory cache does not survive process death, so that search goes to the network.
- **Automatic retry when back online.** The ViewModel observes `NetworkMonitor.reconnections()` (only a return to online,
  never the initial value) and sends `Retry` only if
  the visible error's recovery is `RetryWhenOnline` ([network-monitor](../archetype/network-monitor.md)). The retry
  goes through the same cancellable pipeline as a manual one.
- **Repeated Retry taps are harmless.** Each tap bumps the counter; `flatMapLatest` cancels the previous attempt, so
  only the last one can produce a result.
- **Assisted injection for the detail id.** The id is a runtime argument coming from `DetailKey`; Hilt cannot
  provide it. `@AssistedInject` makes it a constructor parameter (`val`, never null, no default) while Hilt still
  provides the use case. *Rejected:* reading it from `SavedStateHandle` by string key — untyped, nullable, and
  coupled to the navigation library.
- **Depends on use cases only**, never on repositories, and uses no hardcoded dispatcher.

## Rules
- `@HiltViewModel`, extend `BaseMviViewModel<XState, XEvent, XEffect>(initialState)`; search derives it from the
  restored query (`initialState(savedQuery)`), so a restored query never shows the top-rated list.
- Public API is `state`, `effect` and `onEvent` only; inputs that drive flows are private `MutableStateFlow`s.
- Start long-lived work in `onInitialize()`; launch it in `viewModelScope`.
- Keep `reduce` pure: no I/O, no `launch`, no effects. Map domain → UI model inside the reducer.
- Runtime arguments via `@AssistedInject` + `@AssistedFactory`; user-entered UI state (the query) in `SavedStateHandle`; constants are named.
- Errors become `ErrorUi` in the reducer; automatic retry only for `Recovery.RetryWhenOnline`.
- No string literals: named constants (user text in `strings.xml`).

## Template
Copied from the code: search, then detail (assisted injection for the id).
```kotlin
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
                if ((currentState.content as? SearchContent.Error)?.error?.retriesWhenOnline ==
                    true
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
            val capped = SearchShowsUseCase.cap(event.query)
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

        is SearchEvent.ShowClicked -> sendEffect(
            SearchEffect.NavigateToDetail(event.showId, event.name)
        )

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
```

```kotlin
/**
 * Detail screen. [showId] comes from navigation at runtime, so it is assisted: typed, non-null and
 * impossible to forget; the use case and the monitor come from Hilt. Only the id travels: the show
 * is read from the repository (cached for 5 minutes), so the screen also works after process death.
 */
@HiltViewModel(assistedFactory = DetailViewModel.Factory::class)
class DetailViewModel @AssistedInject constructor(
    @Assisted private val showId: Int,
    private val getShow: GetShowUseCase,
    private val networkMonitor: NetworkMonitor,
    private val imagePreloader: ImagePreloader
) : BaseMviViewModel<DetailState, DetailEvent, DetailEffect>(DetailState()) {

    /** The load in flight; a Retry cancels it, so only the last attempt can update the screen. */
    private var loadJob: Job? = null

    override fun onInitialize() {
        load()
        // Automatic recovery: back online after a network error → reload once.
        networkMonitor.reconnections()
            .onEach {
                if ((currentState.content as? DetailContent.Error)?.error?.retriesWhenOnline ==
                    true
                ) {
                    load()
                }
            }
            .launchIn(viewModelScope)
    }

    override fun onEvent(event: DetailEvent) = when (event) {
        DetailEvent.Retry -> load()

        // Also the recovery of NotFound: going back is the only thing that can help.
        DetailEvent.BackClicked -> sendEffect(DetailEffect.NavigateBack)

        DetailEvent.LinkFailed -> sendEffect(
            DetailEffect.ShowMessage(R.string.error_no_app_for_link)
        )

        DetailEvent.Loading, is DetailEvent.Loaded, is DetailEvent.Failed -> dispatch(event)
    }

    override fun reduce(state: DetailState, event: DetailEvent): DetailState = when (event) {
        DetailEvent.Loading -> state.copy(content = DetailContent.Loading)

        is DetailEvent.Loaded -> state.copy(
            content = DetailContent.Success(event.show.toDetailUiModel())
        )

        is DetailEvent.Failed -> state.copy(content = DetailContent.Error(event.error.toErrorUi()))

        DetailEvent.Retry, DetailEvent.BackClicked, DetailEvent.LinkFailed -> state
    }

    /**
     * Cancels the previous load and starts a new one. Loading is shown only if the answer and the
     * poster take longer than [LOADING_DELAY_MS]. Errors arrive as `Outcome.Failure`: nothing is caught here.
     */
    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val result = withDelayedLoading(onLoading = { onEvent(DetailEvent.Loading) }) {
                getShow(showId).also { outcome ->
                    // The skeleton stays until the poster is ready too (at most 3 s).
                    (outcome as? Outcome.Success)?.value?.posterLargeUrl?.let { poster ->
                        imagePreloader.preload(listOf(poster))
                    }
                }
            }
            // A cancelled load (a newer Retry) never reaches the screen.
            ensureActive()
            onEvent(result.fold(onSuccess = DetailEvent::Loaded, onFailure = DetailEvent::Failed))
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
`NetworkMonitor.reconnections()` (`:core:common`).

## How to test it
Use `MainDispatcherRule(StandardTestDispatcher())`, a `FakeShowRepository` behind the real use case, and Turbine on
`state` / `effect`; advance virtual time past the debounce and assert that a slower earlier query never overwrites a
later one. See [test-viewmodel](../tests/test-viewmodel.md) and [fake](../tests/fake.md).

## Common mistakes it prevents
- Stale search results replacing newer ones (race between overlapping requests).
- One request per keystroke and a flickering skeleton (also on cache hits).
- Losing the typed query when Android kills the app in the background.
- Users stuck on "No connection" after the network is back.
- Retry doing nothing because the query did not change.
- Work started in `init {}` before anyone observes, which makes tests nondeterministic.
- Untyped, nullable navigation arguments read from string keys.
