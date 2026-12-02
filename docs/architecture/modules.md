# Architecture — modules

| Module | Type | Contents |
|---|---|---|
| `:app` | android application | `App`, `MainActivity`, `NavDisplay` host, Hilt graph |
| `:core:common` | kotlin-jvm | `AppDispatchers` and cross-cutting utilities |
| `:core:architecture:domain` | kotlin-jvm | `Outcome`, `DataError`, `UseCase` |
| `:core:architecture:data` | android-library + hilt | `BaseDataSource`, `BaseRepository`, `InMemoryCache`, core bindings (dispatchers, clock) |
| `:core:architecture:presentation` | android-library | `BaseMviViewModel` |
| `:core:network` | android-library + hilt | OkHttp, Json, Retrofit, base URL |
| `:core:designsystem` | android-library + compose | `ShowScoutTheme` |
| `:core:ui` | android-library + compose | Reusable UI (state views, skeleton) and `DataError` → message |
| `:core:testing` | android-library | `MainDispatcherRule`, clock helpers |
| `:feature:shows:domain` | android-library | `Show`, `ShowRepository`, use cases |
| `:feature:shows:data` | android-library + hilt | API, DTOs, mappers, data sources, caches, repository, DI |
| `:feature:shows:presentation` | android feature | State/Event/Effect, ViewModels, screens, navigation entries |
| `:feature:shows:testing` | android-library | `FakeShowRepository`, `Show` fixtures |

## Dependency graph
```
:app ──► :feature:shows:{presentation, data, domain}, :core:*
:feature:shows:presentation ──► domain, :core:architecture:presentation, :core:ui, :core:designsystem
:feature:shows:data ─────────► domain, :core:architecture:data, :core:network, :core:common
:feature:shows:domain ───────► :core:architecture:domain
:core:architecture:data ─────► :core:architecture:domain, :core:common
```
Dependencies point inward. No feature depends on another feature. `:app` is the composition root.
