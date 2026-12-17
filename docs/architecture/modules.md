# Architecture — modules

## Summary
14 Gradle modules: `:app`, eight `:core:*` modules, four `:feature:shows:*` modules (feature × layer + core) and
`:architecture-tests`.
Dependencies point inward, `:app` is the composition root, and `core` never depends on a feature (Gradle, and `ModuleRulesTest` on the code: no core file and no other feature references a feature's package).

## How it works
| Module | Type | Contents |
|---|---|---|
| `:app` | android application | `ShowScoutApplication` (Hilt root, Coil image loader), `MainActivity` and `applyWindowTheme` (system bars and window in the system's light or dark mode), `ShowScoutApp` (`NavDisplay` host, screen transitions), `Logger` and `ImagePreloader` adapters |
| `:core:common` | kotlin-jvm | `AppDispatchers` (+ `DefaultAppDispatchers`), `NetworkMonitor` and `Logger` interfaces; the `@ApplicationScope` qualifier |
| `:core:architecture:domain` | kotlin-jvm | `Outcome`, `DataError`, `UseCase` |
| `:core:architecture:data` | android-library + hilt | `BaseDataSource`, `BaseRepository`, `InMemoryCache`, core bindings (dispatchers, clock) |
| `:core:architecture:presentation` | android-library | By topic: `mvi` (`BaseMviViewModel`, `LatestAttemptRunner`), `loading` (`withDelayedLoading`, skeleton only after 150 ms, and `loadWithSkeleton`; the `ImagePreloader` port and `preloadImages`), `connectivity` (`retryConnectivityErrors`, over the internal `retryWhenOnline` and `ContentStatus`) |
| `:core:network` | android-library + hilt | OkHttp, Json, Retrofit, base URL, `ConnectivityManagerNetworkMonitor` (one shared system callback) |
| `:core:designsystem` | android-library + compose | `ScoutTheme`, `ScoutSystemColors` and the `Scout*` component wrappers (`ScoutButton`, `ScoutTopAppBar`, `ScoutSearchField`, `ScoutAsyncImage`, `ScoutIcons`, …); test fixtures for screenshots and touch targets |
| `:core:ui` | android-library + compose | Reusable screen states (`ScoutEmpty`, `ScoutError` with Retry), `ObserveEffects`, `DataError` → message |
| `:core:testing` | kotlin-jvm | `MainDispatcherRule`, `TestAppDispatchers`, `TestNetworkMonitor`, `RecordingLogger` (the cache clock in tests is the standard library's `TestTimeSource`) |
| `:feature:shows:domain` | kotlin-jvm | `Show`, `ShowRepository`, use cases |
| `:feature:shows:data` | android-library + hilt | API, DTOs, mappers, data sources, caches, repository, DI |
| `:feature:shows:presentation` | android feature | State/Event/Effect, ViewModels, screens, navigation entries |
| `:feature:shows:testing` | kotlin-jvm | `FakeShowRepository`, `Show` fixtures |
| `:architecture-tests` | kotlin-jvm | Konsist tests that verify layer, naming, inheritance and visibility rules across all modules |

### Dependency graph
```
:app ──► :feature:shows:{presentation, data}, :core:{designsystem, common, architecture:presentation}
:feature:shows:presentation ──► domain, :core:architecture:{domain, presentation}, :core:ui, :core:designsystem, :core:common
:feature:shows:data ─────────► domain, :core:architecture:data, :core:network, :core:common
:feature:shows:domain ───────► :core:architecture:domain
:core:architecture:data ─────► :core:architecture:domain, :core:common
:core:architecture:presentation ► lifecycle-viewmodel, :core:architecture:domain (Outcome, DataError), :core:common (NetworkMonitor)
:core:ui ────────────────────► :core:designsystem, :core:architecture:domain
:core:network ───────────────► :core:common
*:testing ───────────────────► consumed only from test source sets
```
Module types map 1:1 to convention plugins (`showscout.*`) in `build-logic`; see [build-logic](../../build-logic/convention/src/main/kotlin).

## Why
- **Feature × layer split.** Each layer is its own module, so presentation cannot import a DTO and domain cannot import Retrofit: the compiler enforces the architecture. *Rejected:* one module per feature with layer packages (boundaries by convention only).
- **Archetype split by layer** (`:core:architecture:{domain,data,presentation}`). Each layer sees only its own base classes, so domain stays free of Retrofit and `ViewModel`. *Rejected:* a single `:core:architecture` module that would leak Android and Retrofit into domain.
- **`:feature:shows:data` is an android-library hosting its own Hilt module** (`ShowDataModule`). Bindings live next to the `internal` implementations, so `ShowRepositoryImpl`, `ShowRemoteDataSourceImpl` and `TvMazeApi` stay invisible to other modules. `:app` depends on data only to put that module in the graph. *Rejected:* bindings in `:app`, which would force those classes to be public.
- **`:feature:shows:testing`** shares the `Show` and query fixtures (`aShow`, `aSearchQuery`) between domain and presentation tests, and `FakeShowRepository` among the presentation tests. *Rejected:* duplicating the fake in each `src/test`, which drifts.
- **Every `domain` and `testing` module is pure Kotlin/JVM** (owner decision). The compiler rejects an `android.*` import in the domain, and their tests run on the plain JVM. The testing modules follow because a JVM module cannot depend on an Android one, and they only hold fakes, fixtures and coroutine rules. *Rejected:* Android libraries for uniformity, with only the Konsist rule keeping Android out.
- **`:architecture-tests`** turns the architecture rules into tests (Konsist scans the whole project from one JVM module, as recommended for multi-module builds). *Rejected:* rules only in documentation.
- **Each feature adds its layer modules and touches no existing one** beyond the line that wires it in `:app`.

## Rules
Among project modules (libraries such as Retrofit or Navigation 3 are added where used):
- Feature `domain` MUST depend only on `:core:architecture:domain`.
- Feature `data` MUST depend only on its feature's `domain`, `:core:architecture:data`, `:core:network`, `:core:common`.
- Feature `presentation` MUST depend only on its feature's `domain`, `:core:architecture:{domain, presentation}`, `:core:ui`, `:core:designsystem`, `:core:common`.
- `*:testing` modules MUST be added only with `testImplementation` / `androidTestImplementation`.
- A feature MUST NOT depend on another feature; `core` MUST NOT depend on a feature.
- A new module MUST apply its convention plugin and be registered in `settings.gradle.kts`.
- Implementation classes MUST be `internal` unless another module needs the type.

## Pitfalls
- Domain and testing modules are JVM modules: an Android or AndroidX dependency there does not resolve. A fake that needs Android belongs in the `src/test` of the Android module that uses it.
- Adding `api(...)` instead of `implementation(...)` leaks transitive types across layers; use `api` only for a module whose types appear in the public API (`Outcome` in a domain port, `CoroutineDispatcher` in `AppDispatchers`, Material in the design system), and in testing modules.
- Forgetting `:feature:shows:data` in `:app` compiles fine but fails at runtime with a missing `ShowRepository` binding.
- Putting a fake in `:core:testing`: feature-specific fakes belong in `:feature:shows:testing`.
