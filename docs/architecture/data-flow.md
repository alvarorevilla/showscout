# Architecture — data flow of a search

## Summary
A keystroke becomes an event, the event feeds a cancellable flow, the flow calls a use case, the repository answers from cache or network, and the result returns as an internal event that the reducer turns into new state.
Data flows one way; errors flow as values.

## How it works
```mermaid
sequenceDiagram
    participant S as SearchScreen
    participant VM as SearchViewModel
    participant UC as SearchShowsUseCase
    participant R as ShowRepositoryImpl
    participant C as ShowSearchCacheDataSource
    participant RD as ShowRemoteDataSource
    S->>VM: onEvent(QueryChanged)
    Note over VM: debounce → distinctUntilChanged → combine(retry) → flatMapLatest
    VM->>UC: invoke(query)
    Note over UC: < 2 chars → Success(emptyList()), no network
    UC->>R: search(query) via ShowRepository (port)
    R->>C: get(query)
    alt valid cache entry
        C-->>R: cached shows (no network)
    else missing or expired
        R->>RD: search(query) — safeCall → TvMazeApi → toDomain()
        RD-->>R: Outcome
        R->>C: save(query, shows) — only on Success
    end
    R-->>UC: Outcome<List<Show>, DataError>
    UC-->>VM: Outcome
    Note over VM: internal Event (Loading / Loaded / Failed) → reduce(state, event)
    VM-->>S: new State (collectAsStateWithLifecycle)
```

Step by step:
1. `SearchScreen` calls `onEvent(SearchEvent.QueryChanged(text))`. The ViewModel writes the text to the `query` flow and reduces it into `state.query` immediately, so the text field never lags.
2. The pipeline waits 350 ms of silence, trims, drops duplicates and combines with the `retry` counter.
3. `flatMapLatest` starts `searchFlow(q)`: a query shorter than 2 chars emits `Cleared`; otherwise it emits `Loading`, then `Loaded` or `Failed`.
4. The use case applies the business rule and delegates to `ShowRepository`.
5. `ShowRepositoryImpl.search` uses key `query.trim().lowercase()`. A valid cache entry returns without network; otherwise `ShowRemoteDataSource.search` calls TVMaze, maps `SearchResultDto` → `Show` (invalid items dropped), and only a `Success` is saved.
6. Each event goes through `dispatch` → `reduce`. `Loaded` with an empty list becomes `SearchContent.Empty`; a non-empty list is mapped to `ShowUiModel`; `Failed` becomes `SearchContent.Error(messageRes)`.
7. The screen collects `state` with `collectAsStateWithLifecycle` and renders one of `Idle`, `Loading`, `Empty`, `Error`, `Success`.

Tapping a row sends `ShowClicked(id)`, which becomes `SearchEffect.NavigateToDetail(id)`; the route pushes `DetailKey(id)`. See [navigation](navigation.md).

### Types at each boundary
| Boundary | Type |
|---|---|
| Network → data | `SearchResultDto` / `ShowDto` (all fields nullable) |
| Data → domain | `Show` inside `Outcome<T, DataError>` |
| Domain → presentation | `ShowOutcome<List<Show>>` |
| ViewModel → UI | `SearchState` with `ShowUiModel` (pre-formatted strings) |

## Why
- **Results come back as events, not direct state writes**, so every state transition lives in one pure `reduce` and is testable without coroutines.
- **Map at each boundary** so a TVMaze schema change touches only DTOs and mappers, and the UI never formats data itself.
- **Cache below the repository interface**: domain and presentation do not know a cache exists; it can change without touching them.

## Rules
- The UI MUST only call `onEvent`; it MUST NOT call use cases or read the repository.
- Every async result MUST re-enter the ViewModel as an event and go through `reduce`.
- DTOs MUST be mapped to domain inside data; domain MUST be mapped to `ShowUiModel` inside presentation.
- The repository MUST store only `Success` values.

## Pitfalls
- Updating `state` inside `searchFlow` directly bypasses the reducer and breaks the single source of truth.
- Mapping to `ShowUiModel` in the repository couples data to presentation.
- Expecting the detail screen to hit the search cache: the detail cache is keyed by id and filled only by `getById`.

## Related
[cancellation](cancellation.md) · [cache](cache.md) · [errors](errors.md) · templates: [viewmodel](../templates/classes/viewmodel.md) · [repository](../templates/classes/repository.md) · [mapper](../templates/classes/mapper.md) · [ui model](../templates/classes/ui-model.md)
