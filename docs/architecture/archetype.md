# Architecture — archetype (base classes)

Every class of the same kind extends or implements the same base, split by layer so each layer only sees its own base.

| Base | Module | Purpose |
|---|---|---|
| `Outcome<T, E>` | `:core:architecture:domain` | Result as a value: `Success` / `Failure` |
| `DataError` | `:core:architecture:domain` | Common error: `Network`, `RateLimited`, `Server(code)`, `Unknown` |
| `UseCase<P, R>` | `:core:architecture:domain` | `suspend operator fun invoke(params: P): R` |
| `BaseDataSource` | `:core:architecture:data` | `safeCall { }`: IO dispatcher, rethrows cancellation, maps `Throwable` → `DataError` |
| `BaseRepository` | `:core:architecture:data` | `cacheFirst(...)`: read cache → fetch → store only `Success` |
| `InMemoryCache<K, V>` | `:core:architecture:data` | TTL + `Mutex` + injected `TimeSource` |
| `BaseMviViewModel<S, E, F>` | `:core:architecture:presentation` | State, reducer, one-off effects, idempotent `onInitialize()` |
| `AppDispatchers` | `:core:common` | Injectable dispatchers |

Mappers are plain extension functions (`toDomain()`, `toUiModel()`), not a base class.

Templates: [docs/templates/archetype](../templates/archetype).
