# Architecture — key decisions

## Summary
Every significant choice in ShowScout, why it was made, and what was rejected.
Changing any row is an architectural change: update this table, the affected docs and templates in the same PR.

## Decisions
| Decision | Choice | Why | Alternative rejected |
|---|---|---|---|
| UI toolkit | Jetpack Compose, Material 3 (dynamic color + light/dark) | Current Android standard; declarative UI maps directly to immutable state | XML views (more code, imperative state syncing) |
| Presentation pattern | MVI with reducer (`BaseMviViewModel`) | All transitions in one pure `reduce(state, event)`: exhaustive, unit-testable, traceable | Plain UDF with `_state.update { }` scattered across functions (transitions hard to audit) |
| Async results | Re-enter as internal events (`Loading` / `Loaded` / `Failed` / `Cleared`) | Keeps the reducer the only writer of state | Writing state directly from coroutines |
| Search concurrency | `debounce → distinctUntilChanged → combine(retry) → flatMapLatest` | Declarative "latest query wins"; stale results impossible; virtual-time testable | Manual `Job` cancel/relaunch (mutable state, races, duplicated logic) |
| Retry | Counter combined with the query | Retry runs in the same cancellable pipeline and bypasses `distinctUntilChanged` | Separate `launch` (not cancelled by a newer query) |
| Errors | `Outcome<T, DataError>` (errors as values) | Failure visible in types; typed sealed error; exhaustive UI handling | Exceptions (invisible in signatures); `kotlin.Result` (untyped `Throwable`, `runCatching` swallows cancellation) |
| Exception mapping | Once, in `BaseDataSource.safeCall`; `CancellationException` rethrown | Uniform behaviour, no `try/catch` in use cases | Catching in each repository/use case |
| Cache | In-memory, TTL 5 min, separate cache data sources over a generic `InMemoryCache` | One engine for TTL + `Mutex`; typed, independently testable sources | One shared cache with `Any` keys (casts, collisions); TTL logic duplicated per source |
| Clock | Injected `TimeSource.WithComparableMarks` (`Monotonic` in prod, `TestTimeSource` in tests) | Deterministic TTL tests without waits; immune to wall-clock changes | `System.currentTimeMillis()` |
| Dispatchers | Injected `AppDispatchers` | Tests run on a `TestDispatcher` | Hardcoded `Dispatchers.IO` |
| Navigation | Navigation 3; feature-owned entries (`showsEntries`) | Back stack as state, typed keys; `:app` only hosts | `NavController` graph with string routes; central graph in `:app` |
| Screen arguments | Assisted injection (`@AssistedInject` + `hiltViewModel(creationCallback)`) | Typed constructor parameter; trivial to test | `SavedStateHandle` string lookups |
| DI | Hilt | Official Android recommendation; ViewModel and test (`@TestInstallIn`) support | Manual DI (wiring and test replacement by hand) |
| Modules | 14 modules: feature × layer + core + `:architecture-tests` | Compiler enforces layer boundaries | Single module or one module per feature with packages |
| Dependency direction | **Dependency inversion** (Clean Architecture / ports and adapters): `ShowRepository` (port) lives in domain, `ShowRepositoryImpl` (adapter) in data → `presentation → domain ← data` | Domain is the independent core: no Retrofit, DTOs or cache knowledge; data is swappable (network, disk, fake) without touching domain; domain tests need no infrastructure | Layered cascade `presentation → domain → data` with repository interfaces in data (the official guide and Now in Android do this; simpler, but domain depends on the data module) |
| Architecture enforcement | Konsist tests in `:architecture-tests`, run with the unit tests | Layer, naming, inheritance and visibility rules become executable: breaking them fails the pre-push check | Rules written only in docs and checked in review |
| Archetype | Base classes split by layer (`:core:architecture:{domain,data,presentation}`) | Domain never sees Retrofit or `ViewModel` | One shared base module |
| Data module | android-library hosting its own Hilt module (`ShowDataModule`) | Implementations stay `internal`; `:app` only includes the module | Bindings in `:app` (forces public implementations) |
| Shared test doubles | `:feature:shows:testing` (`FakeShowRepository`, fixtures) | One fake for domain and presentation tests | Duplicated fakes per `src/test` |
| Mappers | Extension functions (`toDomain()`, `toUiModel()`) | Stateless; no DI ceremony | `Mapper<A, B>` interfaces |
| HTTP / JSON | Retrofit 3 + kotlinx.serialization | Suspend APIs; compile-time serializers, no reflection | Reflection-based JSON converters |
| Images | Coil (shares the OkHttp client) | Compose-first; one connection pool | Separate HTTP stack for images |
| Design system | `Scout*` prefix (`ScoutTheme`, `ScoutButton`, `ScoutTopAppBar`, `ScoutSearchField`, `ScoutAsyncImage`, `ScoutIcons`); features use only `Scout*` components, never `material3` directly (enforced by Konsist) | One place for look and behaviour; own vs Material components distinguishable at a glance; consistent screens (same approach as Now in Android's `Nia*` components) | Features calling Material directly with only a custom theme (styling drifts per screen) |
| Build | Convention plugins (`showscout.*`) + version catalog, latest stable versions | One place for SDK/JVM config; identical modules | Per-module duplicated build scripts |
| Quality | Spotless + ktlint, detekt (+ Compose rules), Kover | Style, static analysis and coverage enforced locally | Review-only enforcement |
| Tests | JUnit 4, MockK, Turbine, coroutines-test; fakes over mocks; E2E on emulator with MockWebServer | Fast deterministic units; real stack in E2E without the live API | Mock-heavy tests; E2E against the live TVMaze API (flaky) |
| CI | None; versioned `.githooks/pre-push` hook runs the check | No paid CI available; the hook makes "never push red" automatic and identical for every clone | Manual check before pushing (depends on memory) |
| Android Lint | `lintDebug` with warnings as errors, in the pre-push check | Catches accessibility, resource and API-level issues that detekt cannot see | Lint only in the IDE |
| Formatting source | `.editorconfig` read by the IDE and ktlint | Editor and check never disagree | Formatting rules only in the Spotless config |
| Release build | R8 (`isMinifyEnabled`, `isShrinkResources`) | Production-ready: smaller, optimized release; proves the serialization setup survives shrinking | Unminified release |
| Screenshot tests | Roborazzi + Robolectric on the JVM, references committed | Verifies every screen state and `Scout*` component in light/dark without an emulator; same tool as Now in Android | No visual tests; emulator-based screenshots (slow) |
| Agent instructions | `AGENTS.md` (open standard), imported by `CLAUDE.md` | One guide for every AI agent and human | Tool-specific instruction files with duplicated rules |
| Diagrams | Mermaid inside Markdown | Rendered by GitHub, versioned as text, easy to keep in sync | Image files that drift from the code |
| Compose stability | Strong skipping (no `@Immutable` unless the compiler reports instability) | Less annotation noise; annotate only on evidence | `@Immutable` on every UI class |

## Rules
- MUST NOT change a decision silently: update this table and the linked doc in the same PR.
- A new row MUST state the rejected alternative; "no alternative considered" is not acceptable for an architectural choice.

## Pitfalls
- Reintroducing a rejected alternative in a small refactor (e.g. `runCatching` "for brevity") reverses a decision without discussion.
- Adding `@Immutable` pre-emptively; check compiler stability reports first.

## Related
[overview](overview.md) · [modules](modules.md) · [archetype](archetype.md) · [cancellation](cancellation.md) · [cache](cache.md) · [errors](errors.md) · [navigation](navigation.md) · [templates](../templates/README.md)
