# Architecture — overview

## Summary
ShowScout is a multi-module, layered Android app (Jetpack Compose) that searches TV shows over the public TVMaze API: search → list → detail, with the top-rated shows on the start screen and a light/dark switch.
It follows the official Android architecture guidance and the Now in Android reference app, plus a small **archetype** of base classes that every feature reuses.

## How it works
```
 ┌──────────── :app (composition root: Hilt graph, NavDisplay host) ────────────┐
 │                                                                              │
 │  :feature:shows:presentation   MVI (State / Event / Effect + reducer)        │
 │              │                                                               │
 │              ▼                                                               │
 │  :feature:shows:domain         Show, ShowRepository (interface), use cases   │
 │              ▲                                                               │
 │              │ implements                                                    │
 │  :feature:shows:data           TvMazeApi, DTOs, mappers, caches, repository  │
 └──────────────────────────────────────────────────────────────────────────────┘
        all of them build on :core:* (architecture bases, network, ui, theme)
```

`:feature:settings:{domain,data,presentation}` follows the same shape (`AppSettings`, `SettingsRepository`;
DataStore; `SettingsViewModel`, `SettingsActions`), wired by `:app` into the search top bar.
- **Presentation** turns user events into state through a pure reducer (`BaseMviViewModel`).
- **Domain** holds business rules (`UseCase`) and the `ShowRepository` contract. It is pure Kotlin/JVM: it knows nothing about Retrofit, Compose or Android.
- **Data** implements the contract: remote calls via `BaseDataSource.safeCall`, in-memory caches with a 5-minute TTL, and `BaseRepository.cacheFirst`.
- Errors travel as values (`Outcome<T, DataError>`); cancellation travels as `CancellationException` and is never swallowed.

## Goals
- **Separation of concerns:** data / domain / presentation, enforced by module boundaries, not by discipline alone.
- **No repeated boilerplate:** one base class per kind (ViewModel, use case, data source, repository, cache).
- **Structured concurrency:** a new query cancels the ongoing search; stale results are never shown.
- **Testability:** pure reducers, injected clock (`TimeSource`) and dispatchers (`AppDispatchers`), fakes over mocks, deterministic E2E with MockWebServer.

## Why
- **Layered + multi-module** makes illegal dependencies a compile error. A single module with packages was rejected: nothing would stop a composable from importing a DTO.
- **An archetype of base classes** keeps every feature identical, so a reviewer reads one ViewModel/repository and knows them all. Copy-pasted per-feature helpers were rejected because they drift.
- **Scope is deliberately small** (one shows feature with two screens, plus the theme setting) so that concurrency, caching and tests can be done properly rather than broadly.

## Rules
- MUST keep dependencies pointing inward: presentation → domain ← data. See [modules](modules.md).
- MUST build every new class or module from its template in [templates](../templates/README.md).
- MUST return `Outcome<T, DataError>` from repositories and use cases (settings is the documented exception: decision "Preference errors"); MUST rethrow `CancellationException`.
- MUST NOT let DTOs leave `:feature:shows:data` or domain entities reach composables (use `ShowUiModel`, `ShowDetailUiModel`).
- MUST NOT add a feature-to-feature dependency; `core` MUST NOT depend on a feature.

## Pitfalls
- Treating `:app` as a place for logic. It is the composition root: the Hilt graph, the `NavDisplay` host, the platform adapters (`Logger`, Coil's image loader and `ImagePreloader`) and the theme on the window and system bars.
- Adding a "shortcut" call from a ViewModel to the repository. Always go through a use case.
- Reading these docs as optional: when code and docs disagree, fix one of them in the same PR.

## Read next
1. [modules](modules.md) — the 18 modules and the dependency graph.
2. [archetype](archetype.md) — the base classes and where each lives.
3. [data-flow](data-flow.md) — one search, end to end.
4. [cancellation](cancellation.md) — why stale results can never appear.
5. [cache](cache.md) — TTL, `Mutex`, injected clock.
6. [errors](errors.md) — exception → `DataError` → message.
7. [navigation](navigation.md) — Navigation 3, feature-owned entries, assisted injection.
8. [decisions](decisions.md) — every choice with its rejected alternative.

## Related
[layers/domain](../layers/domain.md) · [layers/data](../layers/data.md) · [layers/presentation](../layers/presentation.md) · [conventions/testing](../conventions/testing.md)
