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
- **Search pipeline: `merge(debounce, submitted) → map(trim) → distinctUntilChanged → combine(retry) → flatMapLatest`**
  ([cancellation](../../architecture/cancellation.md)):
  - `debounce(350)` waits until the user pauses typing, so one request is made per pause, not per keystroke.
  - `merge(submitted)`: the keyboard's Search action emits the query at once, skipping the wait; when the debounce
    later emits the same text, `distinctUntilChanged` drops it, so it is never searched twice.
  - `map(trim)` + `distinctUntilChanged` skip queries that differ only by whitespace or did not change.
  - `combine(retry)` re-emits the same query when the retry counter changes; this is the only way past
    `distinctUntilChanged`, and it keeps retries inside the same cancellable pipeline.
  - `flatMapLatest` cancels the previous search coroutine (and its HTTP call) when a new query arrives, so a slow
    stale response can never overwrite a newer one. *Rejected:* `launch` per query or `flatMapConcat` /
    `flatMapMerge` — they either race or wait for obsolete requests.
- **Results become internal events** (`Loading`, `Loaded`, `Failed`, `Cleared`) that go through `dispatch`, so even
  asynchronous outcomes are applied by the reducer.
- **Started in `onInitialize()`, not `init {}`.** The base calls it once, lazily, when `state` is first collected;
  tests control exactly when work starts and no coroutine runs for an unobserved ViewModel.
- **Short queries emit `Cleared(query)` without `Loading`,** so the screen shows the hint (Idle) or "type at least 2
  characters" (TooShort) without a skeleton flash. The use case enforces the same rule for the domain.
- **Loading only after 150 ms.** `channelFlow` starts a delayed `Loading` and cancels it when the result arrives, so
  cache hits render the result directly, without a one-frame skeleton. Verified with virtual time.
- **Query capped at 100 characters** in `onEvent`, so neither the state nor the URL can grow without bound.
- **Query persisted in `SavedStateHandle`.** After process death the text comes back and the pipeline searches it
  again. The in-memory cache does not survive process death, so that search goes to the network.
- **Automatic retry when back online.** The ViewModel observes `NetworkMonitor.isOnline` and sends `Retry` only if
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
- `@HiltViewModel`, extend `BaseMviViewModel<XState, XEvent, XEffect>(XState())`.
- Public API is `state`, `effect` and `onEvent` only; inputs that drive flows are private `MutableStateFlow`s.
- Start long-lived work in `onInitialize()`; launch it in `viewModelScope`.
- Keep `reduce` pure: no I/O, no `launch`, no effects. Map domain → UI model inside the reducer.
- Runtime arguments via `@AssistedInject` + `@AssistedFactory`; user-entered UI state (the query) in `SavedStateHandle`; constants are named.
- Errors become `ErrorUi` in the reducer; automatic retry only for `Recovery.RetryWhenOnline`.
- No string literals: named constants (user text in `strings.xml`).

## Template
```kotlin
/**
 * Search screen ViewModel.
 *
 * The query is a flow processed by a cancellable pipeline; only the latest query can
 * produce results. Every state change, including async results, goes through [reduce].
 */
@HiltViewModel
class SearchViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val searchShows: SearchShowsUseCase,
    private val networkMonitor: NetworkMonitor,
) : BaseMviViewModel<SearchState, SearchEvent, SearchEffect>(
    // Restores the typed text after process death; the pipeline then searches it again.
    SearchState(query = savedStateHandle[KEY_QUERY] ?: EMPTY_QUERY),
) {
    /** Raw text as typed, persisted in SavedStateHandle; the pipeline debounces and normalizes it. */
    private val query = savedStateHandle.getMutableStateFlow(KEY_QUERY, EMPTY_QUERY)

    /** Keyboard Search action: emits the current query immediately, bypassing the debounce. */
    private val submitted = MutableSharedFlow<String>(extraBufferCapacity = 1)

    /** Incremented on Retry so an unchanged query re-runs despite distinctUntilChanged. */
    private val retry = MutableStateFlow(0)

    /** Called once by the base when the state is first observed. */
    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    override fun onInitialize() {
        val normalized = merge(query.debounce(DEBOUNCE_MS), submitted)
            .map { it.trim() }
            .distinctUntilChanged() // a submitted query is not searched again when the debounce fires
        combine(normalized, retry) { q, _ -> q }
            // Cancels the ongoing search (and its HTTP request) when a newer query arrives.
            .flatMapLatest(::searchFlow)
            .onEach(::dispatch)
            .launchIn(viewModelScope)

        // Automatic recovery: when the device is back online after a network error, retry.
        // drop(1): the first value is the current state, not a reconnection (found in #13).
        networkMonitor.isOnline
            .drop(1)
            .filter { online -> online }
            .onEach {
                val content = currentState.content
                val retryable = content is SearchContent.Error &&
                    content.error.recovery == Recovery.RetryWhenOnline
                if (retryable) {
                    onEvent(SearchEvent.Retry)
                }
            }
            .launchIn(viewModelScope)
    }

    /** Routes events: side effects here, state changes delegated to [reduce]. */
    override fun onEvent(event: SearchEvent) = when (event) {
        // The text field updates immediately (capped at MAX_QUERY_LENGTH);
        // the search waits for the debounce.
        is SearchEvent.QueryChanged -> {
            val capped = event.query.take(MAX_QUERY_LENGTH)
            query.value = capped
            dispatch(SearchEvent.QueryChanged(capped))
        }
        SearchEvent.Submitted -> { submitted.tryEmit(query.value); Unit }
        SearchEvent.Retry -> retry.update { it + 1 }
        is SearchEvent.ShowClicked -> sendEffect(SearchEffect.NavigateToDetail(event.showId))
        is SearchEvent.Cleared, SearchEvent.Loading, is SearchEvent.Loaded, is SearchEvent.Failed ->
            dispatch(event)
    }

    /** Pure transition function; tested directly without coroutines. */
    override fun reduce(state: SearchState, event: SearchEvent): SearchState = when (event) {
        is SearchEvent.QueryChanged -> state.copy(query = event.query)
        is SearchEvent.Cleared -> state.copy(
            content = if (event.query.isEmpty()) SearchContent.Idle else SearchContent.TooShort,
        )
        SearchEvent.Loading -> state.copy(content = SearchContent.Loading)
        is SearchEvent.Loaded -> state.copy(
            content = if (event.shows.isEmpty()) SearchContent.Empty
            else SearchContent.Success(event.shows.map(Show::toUiModel)),
        )
        is SearchEvent.Failed -> state.copy(content = SearchContent.Error(event.error.toErrorUi()))
        SearchEvent.Submitted, SearchEvent.Retry, is SearchEvent.ShowClicked -> state
    }

    /**
     * One search as a cold flow so flatMapLatest can cancel it. Loading is emitted only if the
     * request takes longer than [LOADING_DELAY_MS], so cache hits never flash the skeleton.
     * Errors arrive as `Outcome.Failure`, so nothing is caught here.
     */
    private fun searchFlow(q: String): Flow<SearchEvent> =
        if (q.length < MIN_QUERY_LENGTH) flowOf(SearchEvent.Cleared(q))
        else channelFlow {
            val loading = launch { delay(LOADING_DELAY_MS); send(SearchEvent.Loading) }
            val result = searchShows(q)
            loading.cancel()
            send(result.fold(onSuccess = SearchEvent::Loaded, onFailure = SearchEvent::Failed))
        }

    private companion object {
        const val KEY_QUERY = "query"
        const val EMPTY_QUERY = ""
        const val DEBOUNCE_MS = 350L
        const val LOADING_DELAY_MS = 150L
        const val MIN_QUERY_LENGTH = 2
        const val MAX_QUERY_LENGTH = 100
    }
}
```

Detail uses **assisted injection** for the id:
```kotlin
/**
 * Detail screen ViewModel. [showId] comes from `DetailKey` at runtime, so it is assisted;
 * the use case is provided by Hilt. Only the id is passed: the show is read from the
 * repository, which usually answers from cache after a search.
 */
@HiltViewModel(assistedFactory = DetailViewModel.Factory::class)
class DetailViewModel @AssistedInject constructor(
    @Assisted private val showId: Int,
    private val getShow: GetShowUseCase,
    private val networkMonitor: NetworkMonitor,
) : BaseMviViewModel<DetailState, DetailEvent, DetailEffect>(DetailState()) {

    override fun onInitialize() {
        load()
        // Same automatic recovery as search: retry a network error when back online.
        networkMonitor.isOnline.drop(1).filter { it }
            .onEach {
                val error = (currentState.content as? DetailContent.Error)?.error
                if (error?.recovery == Recovery.RetryWhenOnline) load()
            }
            .launchIn(viewModelScope)
    }

    override fun onEvent(event: DetailEvent) = when (event) {
        DetailEvent.Retry -> load()
        DetailEvent.BackClicked -> sendEffect(DetailEffect.NavigateBack) // also the NotFound recovery
        DetailEvent.LinkFailed ->
            sendEffect(DetailEffect.ShowMessage(R.string.error_no_app_for_link))
        DetailEvent.Loading, is DetailEvent.Loaded, is DetailEvent.Failed -> dispatch(event)
    }

    // load(): cancels the previous load job; Loading only after 150 ms; dispatch(getShow(showId).fold(::Loaded, ::Failed))

    /** Used by the navigation entry through `hiltViewModel(creationCallback = ...)`. */
    @AssistedFactory
    interface Factory { fun create(showId: Int): DetailViewModel }
}
```
Verify `SavedStateHandle.getMutableStateFlow` against the resolved lifecycle version on first sync.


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
