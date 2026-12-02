# CLAUDE.md — ShowScout

Repository conventions. Applies to any contributor (human or AI assistant). Keep this file in sync with the code.

## Project
TV show search app over the public TVMaze API. Multi-module by feature and layer. Jetpack Compose + MVI-light (UDF). DI with Hilt. Navigation 3. kotlinx.serialization. Retrofit 3. Errors modelled as a sealed `Outcome`. Image loading with Coil.

## Module structure
All modules are android-library except `:core:common`, which is a pure Kotlin/JVM module.

| Module | Type | Purpose |
|---|---|---|
| `:app` | android application + compose | Application, MainActivity, Navigation 3 host, Hilt graph |
| `:core:common` | kotlin-jvm | `Outcome`, `AppDispatchers` (pure Kotlin) |
| `:core:network` | android-library + hilt | OkHttp, Json, Retrofit, rate-limit interceptor |
| `:core:designsystem` | android-library + compose | Theme (Material 3), colors, typography |
| `:core:ui` | android-library + compose | Reusable stateless UI (loading / empty / error) |
| `:core:testing` | android-library | Test rules, fakes, fixtures |
| `:feature:shows:domain` | android-library + hilt | `Show`, `ShowRepository` (interface), use cases, `SearchError` |
| `:feature:shows:data` | android-library + hilt | API, DTOs, mappers, cache, repository impl, DI module |
| `:feature:shows:presentation` | android feature | ViewModels, UI state, screens, UI models |

Dependencies point inward: `presentation → domain ← data`; `:app` is the composition root.

## Architecture rules
- The **repository interface lives in `domain`**; its implementation in `data`.
- DTOs never leave `data`. Domain models never carry infrastructure or UI concerns.
- Mapping: DTO → domain in `data`; domain → UI model in `presentation`. Mappers are top-level extension functions (`toDomain()`, `toUiModel()`), never stateful classes.
- One public type per file.

## Domain
- Entities are immutable `data class`es; non-essential nullables resolved by the mapper.
- Use cases: `class XUseCase @Inject constructor(...) { suspend operator fun invoke(...) }`. One responsibility, no state.
- Business rules live in the use case (blank/short query → empty result without hitting the network).
- **Errors as values:** repository and use cases return `ShowOutcome<T>` (= `Outcome<T, SearchError>`, a sealed `Success`/`Failure` in `:core:common` + a typealias in domain). No throwing for control flow, no `Result`. `SearchError`: `Network`, `RateLimited`, `Unknown`.

## Data
- `ShowRemoteDataSource` isolates the API and returns domain models.
- **Cancellation:** in any `catch`, `if (e is CancellationException) throw e` before building an `Outcome.Failure`. Never turn a cancellation into a `Failure`. Do not use `runCatching` in suspend functions.
- Cache: `InMemoryShowCache` with TTL, a `Mutex`, and an injected `TimeSource`. The network call stays outside the lock. Only successful results are cached. The repository is `@Singleton`.
- Dispatchers are injected (`AppDispatchers`), never hardcoded.

## Presentation (MVI-light / UDF)
- `UiState` is immutable (sealed or data class with defaults). The `MutableStateFlow` is private; a `StateFlow` is exposed via `asStateFlow()`/`stateIn`.
- Search pipeline: a `MutableStateFlow<String>` query → `debounce` → `map { trim() }` → `distinctUntilChanged()` → `flatMapLatest {}` → `stateIn(WhileSubscribed(5000))`. `flatMapLatest` cancels the previous search, so no stale results.
- The ViewModel resolves the `Outcome` with a `when`/`fold`: `Success` → state with data (`Empty` if the list is empty); `Failure` → map `SearchError` to a `@StringRes`.
- Stateful route (`XRoute` with `hiltViewModel()`) → stateless screen (`XScreen(state, onEvent)`), previewable. State collected with `collectAsStateWithLifecycle`.
- Navigation 3: serializable `NavKey` routes; the back stack is state; only the show id is passed to the detail route.
- No domain logic in composables. User-facing text in `strings.xml`. `key` in `LazyColumn`. Images via Coil with placeholder/error.

## Forbidden
`!!`, `GlobalScope`, `runBlocking` on main, hardcoded `Dispatchers.IO`/`Main` in tested classes, `collectAsState` (use `collectAsStateWithLifecycle`), swallowing/converting `CancellationException` into a `Failure`, `runCatching` in suspend, DTOs or entities in the UI, logic inside `@Provides`.

## Tests (TDD)
- Tests are written **before** the implementation (`test(...)` commit before `feat(...)`).
- JUnit 4 + MockK + kotlinx-coroutines-test + Turbine. `MainDispatcherRule(StandardTestDispatcher())`.
- **Fakes over mocks** for stateful collaborators (data source with a `callCount`); MockK only to verify interactions.
- TTL tested with a `TestTimeSource`.
- E2E: Compose UI Test (`createAndroidComposeRule<MainActivity>()`) over the search→detail flow with injected fakes (deterministic; never hits the real API).
- Test names: `` `GIVEN … WHEN … THEN …` ``. Assertions over `Outcome`.
- Domain and data near 100%; overall target ~80%.

## Style & process
- Official Kotlin style, 4 spaces, 120 columns, trailing commas, no wildcard imports.
- One type per file; named constants; exhaustive `when` without a catch-all `else`.
- Conventional Commits (English). GitFlow (main/develop/feature/bugfix/release). One PR per issue.
