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
| Not found | `DataError.NotFound` (HTTP 404) with Back as recovery | A removed show cannot be fixed by retrying | Generic `Unknown` + Retry that always fails |
| Error UI | `ErrorUi` (message + `Recovery`) from `DataError.toErrorUi()` in `:core:ui` | Same way out for the same failure on every screen | Each screen deciding its own buttons |
| Offline | `NetworkMonitor` (as in Now in Android) triggers an automatic retry of network errors | The most common mobile failure recovers without a tap | Manual Retry only |
| Diagnostics | `Logger` injected in `BaseDataSource`; Logcat in debug, no-op in release | `Unknown` errors can be diagnosed; no user queries in release logs | No logging (cause lost) |
| Loading flash | `Loading` only after 150 ms | Cache hits render directly, no one-frame skeleton | Always emitting `Loading` |
| Query input | 2–100 chars, TooShort hint, keyboard Search skips the debounce, persisted in `SavedStateHandle` | Clear feedback, bounded requests, survives process death | Silent minimum, unbounded input, query lost on process death |
| Duplicate navigation | `navigateToDetail` only from `SearchKey`; `navigateBack` only from a `DetailKey`; the host's system Back never pops the last screen (`popUnlessRoot`) | A double tap cannot open two details; two quick backs cannot empty the stack (Navigation 3 crashes on an empty stack) | Unguarded `backStack.add` / `removeLastOrNull` |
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
| Tests | JUnit 4, MockK, Turbine, coroutines-test; fakes over mocks; E2E on the connected phone with MockWebServer | Fast deterministic units; real stack in E2E without the live API | Mock-heavy tests; E2E against the live TVMaze API (flaky) |
| SDK levels | compileSdk 37 (minor API 2), targetSdk 37, minSdk 26 | Google recommends the latest API; current Compose requires compiling against 37.1+ | Staying on 36 |
| Build JDK | Gradle daemon pinned to JDK 21 (daemon JVM criteria + Foojay resolver); bytecode JVM 17 | Same JDK for every clone, downloaded if missing; reproducible builds | Whatever JDK each machine has |
| Gradle wrapper | 9.9.3 with `distributionSha256Sum` | The downloaded distribution is verified | Unverified wrapper |
| Compiler warnings | `allWarningsAsErrors` in every module | The codebase never accumulates warnings; deprecations are fixed when they appear | Warnings tolerated |
| Build speed | Configuration cache, build cache, parallel | Fast incremental builds across 14 modules | Defaults |
| Hilt + Kotlin 2.5 | Hilt processors get `kotlin-metadata-jvm` 2.5.0 | Hilt 2.60.1 ships a metadata reader for Kotlin ≤ 2.4; this is Dagger's documented fix. Remove when Hilt catches up | Downgrading Kotlin |
| App shell from #1 | Hilt, `ScoutTheme`, core-splashscreen, adaptive icon with monochrome layer, `versionCode = major×10000 + minor×100 + patch` | Every later task plugs into a complete shell | Adding them later and reworking |
| Specs (SDD) | `specs/<n>-<slug>/spec.md` committed first, then tests, then code | The history shows spec → red → green; specs live next to the code | Spec only in the issue |
| Agent support | Project skills in `.claude/skills/` (short, one per procedure) and a read-only `pr-reviewer` agent run before every PR | Recurring instructions written once; an independent review compensates for having no CI and no second developer | Repeating instructions by hand; self-review only |
| Formatting | Spotless + ktlint 1.8, `android_studio` style (Google's Android Kotlin style, 100 columns) | IDE formatter and check agree without an `.editorconfig` | `ktlint_official` (differs from the IDE) |
| Compose rules | Compose rules for **ktlint** (0.6.10) | Current Compose rules require detekt 2.0, still alpha; the ktlint flavour is stable and runs in `spotlessCheck` | detekt 2.0 alpha; old rules 0.4.28 on detekt 1.23 |
| Static analysis | detekt 1.23.8, default rules + Compose overrides (`config/detekt/detekt.yml`), 0 issues, no baseline | The project starts clean; any issue fails the build | Baseline (only useful for legacy code) |
| Coverage | Kover, ≥ 80 % lines on logic modules; generated code, DI and composables excluded | Measurable guarantee without pushing filler tests | Report only; 90 % |
| Strings | Every string in a named constant, tests included; user text in `strings.xml`; enforced by a Konsist rule and `StringLiteralDuplication` | One name and one definition per value, checked automatically | Literals inline; rule checked only in review |
| Module namespace | Derived from the module path by the convention plugins; `:app` uses the base package as namespace and application id | No repeated package strings; a module cannot get a wrong or clashing namespace | `namespace = "…"` in each build script |
| Build scripts and strings | `*.gradle.kts` are outside the string-constant rule; their values appear once and are named by their property | Same style as Now in Android and the Gradle guides | Named `val`s for every script value |
| Root build | `showscout.root` convention plugin: Spotless and detekt for build-logic, aggregated Kover | The root script holds no configuration; one source for the ktlint setup | Configuration duplicated in the root script |
| Single test command | JVM modules alias `testDebugUnitTest` to `test` | One command runs every unit and architecture test | Separate commands per module type |
| Device check | Every PR on the owner's phone (`device-check`), screen kept on, settings restored | Bugs that only show on a real device are caught per change, not at release | Device checks only before releases |
| Assertions | `kotlin.test` (added to every module's test stack by the convention plugins) | Kotlin-first: `assertIs<T>` smart-casts sealed types such as `Outcome`; same as Now in Android; no third-party dependency | JUnit 4 `Assert` (Java-oriented); Google Truth (extra dependency, no smart cast) |
| Coroutine test APIs | Opt-in to `ExperimentalCoroutinesApi` for test compilations only, in build-logic; `coroutines-test` in every module's base test stack | `advanceUntilIdle`/`setMain` are the standard tools; one opt-in instead of one per file; production still opts in explicitly | `@OptIn` repeated in every test file |
| Generic catch in `safeCall` | `catch (e: Exception)`; detekt `TooGenericExceptionCaught` excluded for `BaseDataSource.kt` only, in config | It is the single place that classifies every failure; a config exclusion avoids a string literal in `@Suppress` | `@Suppress("…")` in code; catching each exception type separately |
| DI scoping | Stateless bindings (`AppDispatchers`, `TimeSource`) unscoped; `@Singleton` only where state must be shared (caches, OkHttp, Retrofit) | Scoping has a cost and only matters for shared state | `@Singleton` everywhere |
| HTTP timeouts | OkHttp defaults (owner decision) | Same as Now in Android; no app-specific value to maintain | Explicit connect/read/call timeouts |
| HTTP logging | `HttpLoggingInterceptor` at `BASIC`, debug builds only | Method, URL, status and time help debugging; no bodies; nothing in release | `BODY` (long logs); no logging |
| OkHttp version | OkHttp 5 declared explicitly (Retrofit 3.0.0 brings 4.12) | Latest stable; proven by the MockWebServer integration test | Retrofit's transitive 4.12 |
| One-off effects | `Channel` (`effect`) kept by owner decision, **a conscious deviation** from Google's UI-events guidance (which models one-off events as state or handles navigation directly in the UI) | Classic MVI: every user action goes through the ViewModel. Mitigated: one collector, `ObserveEffects` on `Main.immediate`, unlimited channel with `trySend`, mutation-tested delivery | Navigation directly from the UI and messages as state (Google, Now in Android) |
| Dates in the domain | `java.time`: `LocalDate` for premiered/ended, `Schedule(days: List<DayOfWeek>, time: LocalTime?)` (owner decision) | Invalid values rejected once, in the mapper; the UI formats in the user's language; native from minSdk 26 | Raw API strings (the UI would parse and translate English text) |
| Test-support modules | `:core:testing` and `:feature:*:testing` are treated as test code by detekt (`MagicNumber`, `LongParameterList`) and by the Dispatchers rule | They hold fakes and fixture builders, not shipped logic | Constants and parameter objects in fixtures (noise) |
| HTML in summaries | `HtmlCompat.fromHtml` (AndroidX) in the mapper (owner decision); mapper tests on Robolectric | Official Android API; decodes every entity; no extra library | Hand-written regex (misses entities); Jsoup (~400 KB) |
| API fixtures | Real TVMaze responses (`src/test/resources/tvmaze`) plus derived ones for invalid items and odd fields | Tests prove the mapping against the real wire format | Hand-written JSON only |
| Logger binding | `LoggerModule` in `:app` (`BuildConfig.DEBUG`), added with the repository in #10 (owner decision) | The graph is complete as soon as the repository exists; #12/#13 build without waiting for #14 | Bind it in #14 with navigation |
| App graph test | Robolectric `@HiltAndroidTest` in `:app` injecting `ShowRepository` and `Logger` | Dagger only validates requested bindings; a missing one would appear only when a screen injects it. `fullBindingGraphValidation` was tried and does not reach Hilt's KSP component | Wait for the first screen or the E2E test to notice |
| Icons | Material Symbols (Outlined; filled star for ratings) imported as vector drawables, exposed through `ScoutIcons` (owner decision) | Google's current recommendation now that the Compose icons library is unmaintained; only the icons in use | `material-icons-core` (old, incomplete set); `material-icons-extended` (huge, unmaintained) |
| Effect collection | `ObserveEffects` in `:core:ui`: `repeatOnLifecycle(STARTED)` on `Dispatchers.Main.immediate`; the only production file besides `DefaultAppDispatchers` allowed to use `Dispatchers` (Konsist) | Effects are handled only while visible and never lost mid-delivery; it is main-thread UI code, not a data path to fake | Plain `LaunchedEffect` (collects in the background) |
| Coil and OkHttp | `ShowScoutApplication` is Coil's `SingletonImageLoader.Factory`, using the Hilt `OkHttpClient` lazily | One connection pool and configuration for API and posters; client created on the first image | Coil's own OkHttp client |
| Touch targets | Rely on Material's touch-area extension; tests assert the touch bounds (≥ 48 dp) | Keeps Material's drawn sizes (40 dp buttons) while guaranteeing the accessibility minimum | Forcing a 48 dp drawn height (taller than the spec) |
| Translations | `StringsParityTest` (`:architecture-tests`) compares `values` and `values-es` of every module | A missing Spanish string fails the build instead of silently showing English | Manual review |
| Loading skeletons | One per screen: `<Name>Skeleton` next to the real composable, same size constants, built from `ScoutSkeleton` (owner decision) | A skeleton only prevents layout jumps if it imitates that screen's layout; Now in Android uses a spinner and Wear's `placeholderShimmer` works per component, both confirming there is no generic phone skeleton | A generic `ScoutLoading` list in `:core:ui` (fits only the search row); a spinner (layout jumps) |
| TVMaze credit | Link "Show data from TVMaze" in the Idle footer of search (owner decision) | Visible on every launch, required by the CC BY-SA license, no extra screen | Info icon with a dialog; a footer inside the results list |
| Text, icons and scaffold in features | `ScoutText`, `ScoutIcon`, `ScoutTextButton`, `ScoutScaffold` + `ScoutSnackbarState`, `ScoutTheme.typography` / `ScoutTheme.colors` | Keeps the "features never import Material" rule while using Material's roles, dynamic color and dark mode | Allowing `material3` in features for text only (rule full of exceptions) |
| Minimum query length | Public `SearchShowsUseCase.MIN_QUERY_LENGTH`, read by the search ViewModel | The business rule lives once, in the domain; the screen shows TooShort with the same number | A copy of the constant in presentation |
| Previews and file size | detekt `TooManyFunctions` ignores `@Preview` / `@PreviewLightDark` functions | One preview per state stays next to the screen it documents | Moving previews to another file; raising the limit for everything |
| ViewModels in Compose | `hiltViewModel()` from `androidx.hilt:hilt-lifecycle-viewmodel-compose` (Hilt's official Compose integration, part of the Hilt decision) | Works with any navigation library, including Navigation 3 | `hilt-navigation-compose` (tied to `NavController`) |
| Keyboard insets | `ScoutScaffold` adds `WindowInsets.ime` to its content insets | Edge to edge, the keyboard does not resize the window; centred content (Retry) would hide behind it. Found on the phone, invisible to JVM tests | `adjustResize` (ignored edge to edge); per-screen `imePadding` (easy to forget) |
| Numbers in the UI | UI models keep raw values (`rating: Double?`); composables format with the current locale | "8,0" in Spanish, "8.0" in English; tested with a Spanish Robolectric configuration | Formatting in the mapper with a fixed locale |
| No `!!` | Forbidden everywhere, tests and scripts included (owner decision), enforced by `NotNullAssertionRulesTest` | A `!!` crashes without context; in tests it hides the failure behind an NPE | detekt `UnsafeCallOnNullableType` (needs type resolution, unsupported for Kotlin 2.5 in detekt 1.23: it never ran) |
| Architecture test inputs | Every `.kt`, `.kts` and `strings.xml` is an input of `:architecture-tests` | The rules read other modules' files; without declared inputs a violation could pass as `UP-TO-DATE` | Relying on `--rerun-tasks` |
| Shared components | A UI component used in two places moves to `:core:designsystem` as `Scout*` (owner rule); first case: `ScoutRating` | One look and one accessibility label everywhere | Copies per screen |
| Detail layout | Poster beside the header; summary in full; years in the header and localized dates in Details (owner decisions) | The important data fits on the first screen, also in landscape and at 200 % font | Full-width poster on top; years only; "Read more" |
| Detail first state | `Starting` (nothing drawn) until 150 ms, then `Loading` | A cached show appears without a skeleton flash | Starting directly in Loading |
| Back-online retry | React to connectivity *transitions* only (`isOnline.drop(1)`) in search and detail | The first value is the current state; reacting to it repeated a request that had just failed while online (found by `DetailViewModelTest`) | `filter { online }` on every value |
| TVMaze values in the UI | Genres, statuses and languages translated (owner decision); names and summaries as received; unknown values as received | Closed sets read as half-translated screens in Spanish otherwise ("Estado: Ended") | Everything as received; translating names or summaries (content) |
| Large text | Detail label/value rows stack from font scale 1.5; links in a `FlowRow` | A fixed label column broke words at 200 % (found on the phone) | Shrinking text; truncating labels |
| Large screens | Single pane (search → detail) on every device (owner decision) | What the statement asks; no extra library or second layout to test | Material 3 adaptive list-detail with Navigation 3 (future improvement) |
| CI | None; local pre-push check | No paid CI available; the same command is run before every push | — |
| Screenshot tests | Roborazzi + Robolectric on the JVM, references committed | Verifies every screen state and `Scout*` component in light/dark without an emulator; same tool as Now in Android | No visual tests; emulator-based screenshots (slow) |
| Compose stability | Strong skipping (no `@Immutable` unless the compiler reports instability) | Less annotation noise; annotate only on evidence | `@Immutable` on every UI class |

## Rules
- MUST NOT change a decision silently: update this table and the linked doc in the same PR.
- A new row MUST state the rejected alternative; "no alternative considered" is not acceptable for an architectural choice.

## Pitfalls
- Reintroducing a rejected alternative in a small refactor (e.g. `runCatching` "for brevity") reverses a decision without discussion.
- Adding `@Immutable` pre-emptively; check compiler stability reports first.

## Related
[overview](overview.md) · [modules](modules.md) · [archetype](archetype.md) · [cancellation](cancellation.md) · [cache](cache.md) · [errors](errors.md) · [navigation](navigation.md) · [templates](../templates/README.md)
