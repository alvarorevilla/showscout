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
- **Search pipeline: `debounce → map(trim) → distinctUntilChanged → combine(retry) → flatMapLatest`**
  ([cancellation](../../architecture/cancellation.md)):
  - `debounce(350)` waits until the user pauses typing, so one request is made per pause, not per keystroke.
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
- **Short queries emit `Cleared` without `Loading`,** so the screen returns to the hint without a skeleton flash.
  The use case enforces the same rule for the domain.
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
- Runtime arguments via `@AssistedInject` + `@AssistedFactory`; constants are named.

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
    private val searchShows: SearchShowsUseCase,
) : BaseMviViewModel<SearchState, SearchEvent, SearchEffect>(SearchState()) {

    /** Raw text as typed; the pipeline debounces and normalizes it. */
    private val query = MutableStateFlow("")

    /** Incremented on Retry so an unchanged query re-runs despite distinctUntilChanged. */
    private val retry = MutableStateFlow(0)

    /** Called once by the base when the state is first observed. */
    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    override fun onInitialize() {
        combine(query.debounce(DEBOUNCE_MS).map { it.trim() }.distinctUntilChanged(), retry) { q, _ -> q }
            // Cancels the ongoing search (and its HTTP request) when a newer query arrives.
            .flatMapLatest(::searchFlow)
            .onEach(::dispatch)
            .launchIn(viewModelScope)
    }

    /** Routes events: side effects here, state changes delegated to [reduce]. */
    override fun onEvent(event: SearchEvent) = when (event) {
        // The text field updates immediately; the search waits for the debounce.
        is SearchEvent.QueryChanged -> { query.value = event.query; dispatch(event) }
        SearchEvent.Retry -> retry.update { it + 1 }
        is SearchEvent.ShowClicked -> sendEffect(SearchEffect.NavigateToDetail(event.showId))
        SearchEvent.Cleared, SearchEvent.Loading, is SearchEvent.Loaded, is SearchEvent.Failed -> dispatch(event)
    }

    /** Pure transition function; tested directly without coroutines. */
    override fun reduce(state: SearchState, event: SearchEvent): SearchState = when (event) {
        is SearchEvent.QueryChanged -> state.copy(query = event.query)
        SearchEvent.Cleared -> state.copy(content = SearchContent.Idle)
        SearchEvent.Loading -> state.copy(content = SearchContent.Loading)
        is SearchEvent.Loaded -> state.copy(
            content = if (event.shows.isEmpty()) SearchContent.Empty
            else SearchContent.Success(event.shows.map(Show::toUiModel)),
        )
        is SearchEvent.Failed -> state.copy(content = SearchContent.Error(event.error.toMessageRes()))
        SearchEvent.Retry, is SearchEvent.ShowClicked -> state
    }

    /**
     * One search as a cold flow so flatMapLatest can cancel it. Short queries skip Loading
     * to avoid a skeleton flash; errors arrive as `Outcome.Failure`, so nothing is caught here.
     */
    private fun searchFlow(q: String): Flow<SearchEvent> =
        if (q.length < MIN_QUERY_LENGTH) flowOf(SearchEvent.Cleared)
        else flow {
            emit(SearchEvent.Loading)
            emit(searchShows(q).fold(onSuccess = SearchEvent::Loaded, onFailure = SearchEvent::Failed))
        }

    private companion object {
        const val DEBOUNCE_MS = 350L
        const val MIN_QUERY_LENGTH = 2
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
) : BaseMviViewModel<DetailState, DetailEvent, DetailEffect>(DetailState()) {

    override fun onInitialize() = load()
    // load(): dispatch(Loading); dispatch(getShow(showId).fold(::Loaded, ::Failed))

    /** Used by the navigation entry through `hiltViewModel(creationCallback = ...)`. */
    @AssistedFactory
    interface Factory { fun create(showId: Int): DetailViewModel }
}
```

## How to test it
Use `MainDispatcherRule(StandardTestDispatcher())`, a `FakeShowRepository` behind the real use case, and Turbine on
`state` / `effect`; advance virtual time past the debounce and assert that a slower earlier query never overwrites a
later one. See [test-viewmodel](../tests/test-viewmodel.md) and [fake](../tests/fake.md).

## Common mistakes it prevents
- Stale search results replacing newer ones (race between overlapping requests).
- One request per keystroke and a flickering skeleton.
- Retry doing nothing because the query did not change.
- Work started in `init {}` before anyone observes, which makes tests nondeterministic.
- Untyped, nullable navigation arguments read from string keys.
