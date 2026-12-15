# Architecture — archetype (base classes)

## Summary
Every class of the same kind extends or implements the same base. The bases are split by layer, so each layer only sees its own.
Mappers are plain extension functions (`toDomain()`, `toUiModel()`), not a base class.

## How it works
| Base | Module | Purpose |
|---|---|---|
| `Outcome<T, E>` | `:core:architecture:domain` | Result as a value: `Success` / `Failure`, with `fold`, `map` and `onSuccess` |
| `DataError` | `:core:architecture:domain` | Common error: `Network`, `Timeout`, `RateLimited`, `Server(code)`, `NotFound`, `Unknown`; `isConnectivity` (only `Network`) decides the retry when online |
| `UseCase<P, R>` | `:core:architecture:domain` | `suspend operator fun invoke(params: P): R` |
| `BaseDataSource` | `:core:architecture:data` | `safeCall { }`: IO dispatcher, rethrows cancellation, maps exceptions → `DataError` |
| `BaseRepository` | `:core:architecture:data` | `cacheFirst(...)`: read cache → fetch → store only `Success` |
| `InMemoryCache<K, V>` | `:core:architecture:data` | TTL + at most 50 entries (LRU) + `Mutex` + injected `TimeSource` |
| `BaseMviViewModel<S, E, R, F>` | `:core:architecture:presentation` | State, user events apart from results, reducer, one-off effects, idempotent `onInitialize()`, `whileObserved(isReturning)` |
| `withDelayedLoading` · `loadWithSkeleton` · `ImagePreloader` · `retryConnectivityErrors` · `LatestAttemptRunner` | `:core:architecture:presentation` (preloader impl. `:app`, Coil) | Loading only after 150 ms; posters loaded before a screen shows (at most 3 s); the load, preload and fold of every screen in one helper; the automatic retry of connectivity errors; only the latest attempt of a retryable load runs and reaches the screen |
| `AppDispatchers` | `:core:common` | Injectable dispatchers: `io` (the one `safeCall` needs) and `default` (the application scope); `Dispatchers.Main` is replaced by `MainDispatcherRule` in tests |
| `NetworkMonitor` | `:core:common` (impl. `:core:network`, one shared callback) | `isOnline: Flow<Boolean>`, triggers automatic retry |
| `Logger` | `:core:common` (impl. `:app`) | Logs the original exception in debug builds |
| `ErrorUi` / `Recovery` | `:core:ui` | `DataError.toErrorUi()`: message resource + Retry / RetryWhenOnline / GoBack; renders only, the retry rule is `DataError.isConnectivity` |

Who uses what:
```
SearchShowsUseCase, GetHighlyRatedShowsUseCase, GetShowUseCase,
SetThemeModeUseCase ──────────────────────────────── implements ─► UseCase<P, R>
ObserveSettingsUseCase ───────────────────────────── plain operator fun invoke(): Flow (decision "Settings observation")
ShowRemoteDataSourceImpl ────────────────────────── extends ───► BaseDataSource
ShowRepositoryImpl ──────────────────────────────── extends ───► BaseRepository
SettingsRepositoryImpl ──────────────────────────── implements ─► SettingsRepository only (no cache, no Outcome)
Show{Search,Detail,Index}CacheDataSource ────────── delegates ─► InMemoryCache<K, V>
SearchViewModel, DetailViewModel, SettingsViewModel ─ extends ─► BaseMviViewModel<S, E, R, F>
```

### `BaseMviViewModel` contract
- `state: StateFlow<S>` — starts lazily on first subscription and calls `onInitialize()` exactly once.
- `effect: Flow<F>` — one-off actions through an unlimited `Channel`, delivered once, in order, to one collector.
- `onEvent(event: E)` — the only public entry point for the UI; it takes user events only.
- `reduce(state, result: R)` — pure; `dispatch(result)` applies it atomically with `update`. Both `protected`: only
  the ViewModel produces results, so the UI cannot inject one, and `R` can stay `internal` (decision "Internal results").
- `whileObserved(isReturning)` — suspending work that runs only while the screen is observed (the reconnect watcher).

## Why
- **One base per kind** removes boilerplate and makes every feature read the same. *Rejected:* per-feature helpers, which drift.
- **Split by layer** keeps domain pure Kotlin (no Retrofit, no `ViewModel`). *Rejected:* one shared base module visible to every layer.
- **Lazy `onInitialize()` instead of `init {}`**: work starts when the UI observes, not at construction, so tests control when it runs and recreation does not reload.
- **Mappers as extension functions**: they are stateless, so a `Mapper<A, B>` interface plus DI adds ceremony with no benefit.
- **`AppDispatchers` injected** so tests pass a `TestDispatcher`; hardcoded `Dispatchers.IO` makes virtual time impossible.

## Rules
- Use cases MUST implement `UseCase<P, R>` (use `Unit` for no params) and MUST NOT catch.
- Remote data sources MUST extend `BaseDataSource` and wrap every call in `safeCall`.
- Repositories that return `Outcome` MUST extend `BaseRepository` (`InheritanceRulesTest`); cached reads MUST use `cacheFirst`. `SettingsRepositoryImpl` implements its port only: no cache, no `Outcome` (decision "Settings repository base").
- Caches MUST delegate to `InMemoryCache`; never a raw `MutableMap` in a data source.
- ViewModels MUST extend `BaseMviViewModel`, do no work in `init {}`, and change state only through `reduce`.
- A new base class MUST be justified by at least two concrete users.

## Pitfalls
- Calling `onInitialize()` manually or doing work in `init {}` runs it twice or before the UI subscribes.
- Calling `sendEffect` for something that must survive recreation: effects are fire-once; persistent things belong in state.
- `safeCall` already switches to `dispatchers.io`; wrapping again in `withContext` is redundant.
- In tests, nothing happens until `state` is collected (lazy start): use `backgroundScope.launch { viewModel.state.collect {} }`.

## Related
Templates: [outcome](../templates/archetype/outcome.md) · [data-error](../templates/archetype/data-error.md) · [use-case](../templates/archetype/use-case.md) · [app-dispatchers](../templates/archetype/app-dispatchers.md) · [base-data-source](../templates/archetype/base-data-source.md) · [base-repository](../templates/archetype/base-repository.md) · [in-memory-cache](../templates/archetype/in-memory-cache.md) · [base-mvi-viewmodel](../templates/archetype/base-mvi-viewmodel.md)
