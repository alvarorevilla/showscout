# Architecture — modules

## Summary
16 Gradle modules: `:app`, eight `:core:*` modules, four `:feature:shows:*` modules and three `:feature:settings:*`
modules (feature × layer + core).
Dependencies point inward, `:app` is the composition root, and `core` never depends on a feature.

## How it works
| Module | Type | Contents |
|---|---|---|
| `:app` | android application | `App`, `MainActivity` (applies the stored theme), `NavDisplay` host, Hilt graph |
| `:core:common` | kotlin-jvm | `AppDispatchers`, `NetworkMonitor` and `Logger` interfaces, cross-cutting utilities |
| `:core:architecture:domain` | kotlin-jvm | `Outcome`, `DataError`, `UseCase` |
| `:core:architecture:data` | android-library + hilt | `BaseDataSource`, `BaseRepository`, `InMemoryCache`, core bindings (dispatchers, clock) |
| `:core:architecture:presentation` | android-library | `BaseMviViewModel` |
| `:core:network` | android-library + hilt | OkHttp, Json, Retrofit, base URL, `ConnectivityManagerNetworkMonitor` |
| `:core:designsystem` | android-library + compose | `ScoutTheme` and the `Scout*` component wrappers (`ScoutButton`, `ScoutTopAppBar`, `ScoutSearchField`, `ScoutAsyncImage`, `ScoutIcons`) |
| `:core:ui` | android-library + compose | Reusable screen states (`ScoutEmpty`, `ScoutError` with Retry), `ObserveEffects`, `DataError` → message |
| `:core:testing` | android-library | `MainDispatcherRule`, clock helpers, `TestNetworkMonitor`, `RecordingLogger` |
| `:feature:shows:domain` | android-library | `Show`, `ShowRepository`, use cases |
| `:feature:shows:data` | android-library + hilt | API, DTOs, mappers, data sources, caches, repository, DI |
| `:feature:shows:presentation` | android feature | State/Event/Effect, ViewModels, screens, navigation entries |
| `:feature:shows:testing` | android-library | `FakeShowRepository`, `Show` fixtures |
| `:feature:settings:domain` | android-library | `AppLanguage`, `AppSettings`, `SettingsRepository`, toggle use cases; `FakeSettingsRepository` in its test fixtures |
| `:feature:settings:data` | android-library + hilt | Per-app language (AppCompat), stored theme (DataStore), repository, DI |
| `:feature:settings:presentation` | android feature | `SettingsViewModel`, `SettingsActions` (language and theme switches) |
| `:architecture-tests` | kotlin-jvm | Konsist tests that verify layer, naming, inheritance and visibility rules across all modules |

### Dependency graph
```
:app ──► :feature:shows:{presentation, data, domain}, :feature:settings:{presentation, data, domain}, :core:*
:feature:shows:presentation ──► domain, :core:architecture:presentation, :core:ui, :core:designsystem, :core:common
:feature:shows:data ─────────► domain, :core:architecture:data, :core:network, :core:common
:feature:shows:domain ───────► :core:architecture:domain
:feature:settings:presentation ► domain, :core:architecture:presentation, :core:designsystem
:feature:settings:data ──────► domain (AppCompat, DataStore)
:feature:settings:domain ────► :core:architecture:domain
:core:architecture:data ─────► :core:architecture:domain, :core:common
*:testing ───────────────────► consumed only from test source sets
```
Module types map 1:1 to convention plugins (`showscout.*`) in `build-logic`; see [settings and conventions](../templates/modules/settings-and-conventions.md).

## Why
- **Feature × layer split.** Each layer is its own module, so presentation cannot import a DTO and domain cannot import Retrofit: the compiler enforces the architecture. Rejected: one module per feature with layer packages (boundaries by convention only).
- **Archetype split by layer** (`:core:architecture:{domain,data,presentation}`). Each layer sees only its own base classes, so domain stays free of Retrofit and `ViewModel`. Rejected: a single `:core:architecture` module that would leak Android and Retrofit into domain.
- **`:feature:shows:data` is an android-library hosting its own Hilt module** (`ShowDataModule`). Bindings live next to the `internal` implementations, so `ShowRepositoryImpl`, `ShowRemoteDataSourceImpl` and `TvMazeApi` stay invisible to other modules. `:app` depends on data only to put that module in the graph. Rejected: bindings in `:app`, which would force those classes to be public.
- **`:feature:shows:testing`** shares `FakeShowRepository` and `Show` fixtures between domain and presentation tests. Rejected: duplicating the fake in each `src/test`, which drifts.
- **`:architecture-tests`** turns the architecture rules into tests (Konsist scans the whole project from one JVM module, as recommended for multi-module builds). Rejected: rules only in documentation.
- **Settings is a feature of its own** (#64): the language and theme affect the whole app, not the shows. Its switches
  reach the search top bar through a slot (`showsEntries(searchActions = …)`), so shows knows nothing about settings.
  Three modules, no `:testing` one: its only fake lives in the domain's test fixtures.
- **Each feature adds its layer modules and touches no existing one** beyond the line that wires it in `:app`.

## Rules
- Feature `domain` MUST depend only on `:core:architecture:domain`.
- Feature `data` MUST depend only on feature `domain`, `:core:architecture:data`, `:core:network`, `:core:common`.
- Feature `presentation` MUST depend only on feature `domain`, `:core:architecture:presentation`, `:core:ui`, `:core:designsystem`.
- `*:testing` modules MUST be added only with `testImplementation` / `androidTestImplementation`.
- A feature MUST NOT depend on another feature; `core` MUST NOT depend on a feature.
- A new module MUST be created from a [module template](../templates/modules/dependency-rules.md) and registered in `settings.gradle.kts`.
- Implementation classes MUST be `internal` unless another module needs the type.

## Pitfalls
- `:feature:shows:domain` is an android-library for build uniformity, but it MUST NOT use Android APIs.
- Adding `api(...)` instead of `implementation(...)` leaks transitive types across layers; use `api` only in testing modules.
- Forgetting `:feature:shows:data` in `:app` compiles fine but fails at runtime with a missing `ShowRepository` binding.
- Putting a fake in `:core:testing`: feature-specific fakes belong in `:feature:shows:testing`.

## Related
[dependency rules](../templates/modules/dependency-rules.md) · [directory layout](../templates/modules/directory-layout.md) · [jvm library](../templates/modules/jvm-library.md) · [android library](../templates/modules/android-library.md) · [android library + compose](../templates/modules/android-library-compose.md) · [android feature](../templates/modules/android-feature.md) · [testing module](../templates/modules/testing-module.md) · [android application](../templates/modules/android-application.md)
