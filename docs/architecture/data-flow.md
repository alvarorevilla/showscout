# Architecture — data flow of a search

## Summary
A keystroke changes the field's text, the text feeds a cancellable flow, the flow calls a use case, the repository answers from cache or network, and the answer returns as an internal result that the reducer turns into new state.
Data flows one way; errors flow as values.

## How it works
```
SearchScreen ── edits TextFieldState ──► snapshotFlow (every committed write) ──► SearchViewModel.followField
  followField: save text → normalize → new search? QueryChanged (reduce) → planner.type(query)
  SearchLoadPlanner → LatestAttemptRunner: Load(query) → flatMapLatest { debounce 350 if typed → search }
                                          (a new load cancels the running one in the call; a replaced load's answer is dropped)
    → SearchShowsUseCase(query)                 (a valid SearchQuery: blank and too short never get here)
    → ShowRepository (interface, domain)
    → ShowRepositoryImpl.cacheFirst
        → ShowSearchCacheDataSource.get   (valid hit → no network)
        → ShowRemoteDataSource.safeCall → TvMazeApi → DTO.toDomain()
        → ShowSearchCacheDataSource.save  (only on Success)
    → Outcome<List<Show>, DataError>
  → internal SearchResult (QueryChanged / HighlyRatedLoaded / Loading / Loaded / Failed / ConnectivityChanged)
    → reduce(state, result) → new State
SearchScreen ◄── state (collectAsStateWithLifecycle)
```

Step by step:
1. The field edits the ViewModel's `TextFieldState` directly, the only owner of the text. Every committed write (typing, paste, the clear button, undo, a programmatic text) reaches `followField` through one `snapshotFlow`; keyboard Search, Retry and each result call it first too. Nothing runs inside an edit: the input transformation only caps the length.
2. `followField` saves the text in `SavedStateHandle` and normalizes it with `SearchQuery.normalize` (trimmed, single spaces), in the ViewModel. If the normalized query is the state's, nothing else happens (a trailing or a second inner space restarts nothing). Otherwise it reduces `QueryChanged` first (the normalized query becomes `state.query`, the query the content belongs to; the content becomes `TooShort` or the skeleton) and then calls `planner.type(query)`, which replaces the load. The state moves first so that an answer arriving inside `type` (cached list on an immediate dispatcher) already finds its query.
3. `SearchLoadPlanner` runs the load through a `LatestAttemptRunner`: the new load cancels the running one in the call (its HTTP request included), and an answer of a replaced load is dropped even if already on its way. Only a typed load waits 350 ms of silence first; keyboard Search and Retry do not. Then a blank query loads the highly rated shows and a longer one searches: `HighlyRatedLoaded` / `Loaded` or `Failed`, each tied to its query (the blank field for the highly rated list); the reducer drops a stale one. The screen draws `SearchState.contentFor(field text)`, the waiting content in the frame before the state follows a write.
4. The ViewModel parses the text once more with `SearchQuery.parse` (blank → highly rated, too short → nothing, valid → a `SearchQuery`: trimmed, single spaces, at most 100 characters); `SearchShowsUseCase` delegates that query to `ShowRepository`.
5. `ShowRepositoryImpl.search` receives the `SearchQuery`, normalized by its type, and keys it `query.value.lowercase()`. A valid cache entry returns without network; otherwise `ShowRemoteDataSource.searchShows` calls TVMaze, maps `SearchResultDto` → `Show` (invalid items dropped), and only a `Success` is saved.
6. Each result goes through `dispatch` → `reduce`. `Loaded` with an empty list becomes `SearchContent.Empty`; a non-empty list is mapped to `ShowUiModel`; `Failed` becomes `SearchContent.Error(cause)`, which keeps the `DataError` and draws its `errorUi`.
7. The screen collects `state` with `collectAsStateWithLifecycle` and renders one of `HighlyRated`, `TooShort`, `Loading`, `Empty`, `Error`, `Success`.

Tapping a row sends `ShowClicked(id, name)`, which becomes `SearchEffect.NavigateToDetail(id, name)`; the route pushes `DetailKey(id, name)` (the name fills the detail's top bar while it loads). See [navigation](navigation.md).

### Types at each boundary
| Boundary | Type |
|---|---|
| Network → data | `SearchResultDto` / `ShowDto` (all fields nullable) |
| Data → domain | `Show` inside `Outcome<T, DataError>` |
| Domain → presentation | `ShowOutcome<List<Show>>` |
| ViewModel → UI | `SearchState` with `ShowUiModel` (raw values: the composables format them in English, `AppLocale`) |

## Why
- **The ViewModel normalizes, the planner only runs loads**: what counts as a new search is decided once, against the state, so the planner can be tested without the text rules.
- **Results come back as `SearchResult`s, not direct state writes**, so every state transition lives in one pure `reduce` and is testable without coroutines.
- **Map at each boundary** so a TVMaze schema change touches only DTOs and mappers, and the UI never sees a DTO or a domain entity. The UI model keeps raw values and the composables format them with `AppLocale` (decision "Numbers in the UI").
- **Cache below the repository interface**: domain and presentation do not know a cache exists; it can change without touching them.

## Rules
- The UI MUST only call `onEvent` (and the search field edits the ViewModel's `TextFieldState`); it MUST NOT call use cases or read the repository.
- Every async result MUST re-enter the ViewModel as a result (the internal `XResult` type, which the UI cannot send) and go through `reduce`.
- DTOs MUST be mapped to domain inside data; domain MUST be mapped to `ShowUiModel` inside presentation.
- The repository MUST store only `Success` values, and for the index only a non-empty `Success`.

## Pitfalls
- Updating `state` inside `resultsFor` directly bypasses the reducer and breaks the single source of truth.
- Mapping to `ShowUiModel` in the repository couples data to presentation.
- Expecting the detail screen to hit the search cache: the detail cache is keyed by id and filled only by `getById`.

## Related
[cancellation](cancellation.md) · [cache](cache.md) · [errors](errors.md) · templates: [viewmodel](../templates/classes/viewmodel.md) · [repository](../templates/classes/repository.md) · [mapper](../templates/classes/mapper.md) · [ui model](../templates/classes/ui-model.md)
