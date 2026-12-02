# Architecture

ShowScout follows a multi-module, layered architecture inspired by the official Android app-architecture guidance and the Now in Android reference app.

## Goals
- Clear separation of concerns (data / domain / presentation).
- A domain that does not depend on the framework beyond DI annotations.
- Correct, structured concurrency: ongoing searches are cancelled; no stale results.
- Testability: fast unit tests, deterministic cache and ViewModel tests.

## Module graph
```
:app
 ├─ :feature:shows:presentation ─┐
 ├─ :feature:shows:data ─────────┤→ :feature:shows:domain
 ├─ :core:network                │
 ├─ :core:designsystem           │
 ├─ :core:ui ────────────────────┘
 └─ :core:common  (pure Kotlin/JVM)
```
Dependencies point inward. `:app` is the composition root and is the only module that sees everything.

## Key decisions
| Topic | Decision |
|---|---|
| UI | Jetpack Compose + Material 3 |
| Navigation | Navigation 3 (serializable `NavKey` routes) |
| DI | Hilt |
| Presentation | MVI-light / UDF: a single immutable `StateFlow<UiState>` derived from the query |
| Serialization | kotlinx.serialization |
| Errors | sealed `Outcome<T, E>` (errors as values, typed) |
| HTTP | Retrofit 3 + OkHttp |
| Images | Coil |
| Build | Convention plugins (`showscout.*`) + a single version catalog |
| Tests | JUnit 4 + MockK + Turbine + Compose UI Test |

## Data flow of a search
```
SearchScreen → SearchViewModel (query StateFlow)
  → SearchShowsUseCase(query)
  → ShowRepository (interface, domain)
  → ShowRepositoryImpl (data)
      → InMemoryShowCache  (hit → return without network)
      → ShowRemoteDataSource → TvMazeApi (HTTP) → ShowMapper (DTO → Show) → cache.put
  → ShowOutcome<List<Show>>
  → ViewModel maps to UiState → recomposition
```

## Cancellation
The query is a `StateFlow`. The pipeline `debounce → distinctUntilChanged → flatMapLatest` cancels the previous search coroutine when a new query arrives, so a slow earlier response can never overwrite a newer one. Retrofit's suspend calls are cancelled cooperatively, so the HTTP request is actually dropped. `CancellationException` is always rethrown, never turned into an error value.

## Cache
`InMemoryShowCache` stores results keyed by the normalized query, with a TTL (default 3 minutes), guarded by a `Mutex`, using an injected `TimeSource` so expiry is testable without real waits. Only successful results are cached; the repository is an app singleton so the cache survives screen recreation.

## Module types
All modules are `android-library` except `:core:common`, which is a pure Kotlin/JVM module (holding `Outcome` and `AppDispatchers`). Keeping `data` as an android-library lets it host its own Hilt module.
