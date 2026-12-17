# CLAUDE.md — ShowScout

Working guide for every contributor (human or assistant). It is the entry point: short rules here, full reasoning in [`docs/`](docs/README.md). Keep both in sync in the same PR.

## What this repository is
A technical test: an Android app that searches TV shows over the public **TVMaze API** (search → list → detail). It is evaluated on **clean architecture, separation of responsibilities, correct concurrency and cancellation, cache, and tests**. Every requirement of the statement must be implemented flawlessly and proven by a test — see [requirements](docs/requirements.md) (the statement, each with its test) and the full table in [testing](docs/conventions/testing.md).

## Non-negotiable rules
1. **Tests first.** A failing `test(...)` commit precedes every `feat(...)` commit.
2. **Dependencies point inward.** `presentation → domain ← data`; `core` never depends on a feature; features never depend on each other. → [modules](docs/architecture/modules.md)
3. **Never swallow cancellation.** `CancellationException` is always rethrown; no `runCatching` in suspend code. → [cancellation](docs/architecture/cancellation.md)
4. **Errors are values.** Repositories and use cases return `Outcome<T, DataError>`; nothing throws for control flow. → [errors](docs/architecture/errors.md)
5. **KDoc states intent in 1–3 lines**, and only where the name and signature do not already say it; obvious private helpers get none. Rejected alternatives never go in code (KDoc or comments); they live in docs, mainly [decisions](docs/architecture/decisions.md): a KDoc may end with `See decision "X".` when the reason is not obvious. Inline `//` comments only for a non-obvious why; the guard labels (`// required by the brief: …`, `// hardening: …`) stay. → [code style](docs/conventions/code-style.md#comments)
6. **Commits and PRs are authored by the repository owner only**, with no co-author trailers or tool footers.
7. **Never push red.** No CI exists: run the pre-push check below before every push.

## Architecture at a glance
- **14 modules:** `:app`; `:core:{common, network, designsystem, ui, testing}`; `:core:architecture:{domain, data, presentation}`; `:feature:shows:{domain, data, presentation, testing}`; `:architecture-tests`. Pure Kotlin/JVM: every `domain` and `testing` module, `:core:common` and `:architecture-tests`, so Android does not compile in the domain; the rest are Android libraries.
- **Dependency inversion:** domain is the core and defines the ports (`ShowRepository`); data implements them (`internal ShowRepositoryImpl`). Interfaces only at boundaries (layer ports, and platform services such as `NetworkMonitor`, `Logger`, `ImagePreloader`). Konsist tests in `:architecture-tests` enforce the rules.
- **Archetype** (base classes, split by layer): `Outcome`, `DataError`, `UseCase`, `AppDispatchers`, `BaseDataSource` (`safeCall`), `BaseRepository` (`cacheFirst`), `InMemoryCache<K, V>`, `BaseMviViewModel<S, E, R, F>`. → [archetype](docs/architecture/archetype.md)
- **Presentation:** MVI with a reducer; the search field edits the ViewModel's `TextFieldState` (`searchField`; `SearchState.query` is the normalized text), every other action goes through `onEvent(event)`, which takes user events only; results are an internal `XResult` type that only the ViewModel dispatches; one file per `State` / `Event` / `Result` / `Effect`; stateful `XRoute` + stateless `XScreen`. Each screen's package holds the ViewModel and its MVI types, with `models`, `screens` (+ `preview`) and `components` subpackages. → [presentation](docs/layers/presentation.md#packages)
- **Search pipeline:** step by step in [Follow one search](docs/architecture/cancellation.md#follow-one-search). The field's `TextFieldState` is the only owner of the text; `followField(text)` derives the saved copy, the state and the load from it. `SearchQuery` is the one place for normalization, the 100-char cap and the 2-char minimum. `SearchLoadPlanner` runs the loads through `LatestAttemptRunner`, shared with the detail; only a typed valid query waits for the 350 ms debounce. Required by the brief: the running request is canceled when a new load replaces it. Hardening: the runner's attempt filter (an answer of a replaced load is dropped), `followField` before each result, `ifCurrent` in the reducer, and `contentFor` on the screen.
- **Errors in the UI:** `DataError.toErrorUi()` gives message + recovery; `NetworkMonitor` retries automatically the errors whose `DataError.isConnectivity` is true (`Network`), decided by the ViewModel from the domain error: one retry per reconnection, for the error on screen then or the outcome of the exact load in flight across it (`ContentStatus`, beside `retryWhenOnline` and `retryConnectivityErrors` in `:core:architecture:presentation`: waiting for the network · loading, with the load's identity · settled); a later error while online is never repeated, and nothing loops; every edge case per element is listed in [ux](docs/conventions/ux.md#errors-and-edge-cases-by-element).
- **Cache:** `ShowSearchCacheDataSource`, `ShowDetailCacheDataSource` and `ShowIndexCacheDataSource` over `InMemoryCache` (TTL 5 min counted with `ElapsedRealtimeTimeSource`, at most 50 entries LRU, `Mutex`); the repository combines sources with `cacheFirst`; only `Success` is stored, and for the index only a non-empty `Success`. → [cache](docs/architecture/cache.md)
- **Navigation 3:** feature-owned entries (`showsEntries`), the id and the known name travel (the data is loaded by id), assisted injection for `DetailViewModel`. → [navigation](docs/architecture/navigation.md)
- **Design system:** every component is prefixed `Scout` (`ScoutTheme`, `ScoutText`, `ScoutIcon`, `ScoutButton`, `ScoutLinkButton`, `ScoutIconButton`, `ScoutSectionTitle`, `ScoutTopAppBar`, `ScoutScaffold`, `ScoutSearchField`, `ScoutAsyncImage`, `ScoutRating`, `ScoutIcons`; states `ScoutEmpty`/`ScoutError`; loading skeletons are per screen, built from `ScoutSkeleton` and `ScoutSkeletonLine`). Spacing and corners come from `ScoutTheme.spacing` and `ScoutTheme.shapes`. Features never import `material3` directly; **a component used in two places moves to the design system**. → [ux](docs/conventions/ux.md)
- **English only, left to right:** dates, times and numbers are formatted with `AppLocale` and strings with a number come from `appPluralStringResource` (`:core:designsystem` `locale` package, the only one allowed to pick a locale: `LocaleRulesTest`); the air time follows the phone's 12/24 h setting. → [ux](docs/conventions/ux.md#i18n)
- **Strings:** every string literal is a named constant (`StringLiteralRulesTest`), with two exceptions that read better whole: the message of a `Logger` call and the data in a `preview` package. → [code style](docs/conventions/code-style.md#strings-and-constants)
- **Strict build:** visibility is never written as `public` (Kotlin's default; `PublicModifierRulesTest`), and a declaration no other module uses is `internal` or `private`; progressive mode and warnings as errors everywhere; detekt with type resolution (`detektMain`, `detektTest`); Compose stability from `compose-stability.conf` (`List<_>`, `java.time`, `DataError`). Konsist also checks that presentation reaches the domain only through use cases, data never imports UI (`core.ui`, `core.designsystem`, presentation), repositories extend `BaseRepository` and results are internal or private. → [code style](docs/conventions/code-style.md)
- Every decision with its reason and rejected alternative: [decisions](docs/architecture/decisions.md).

## Key values
| Item | Value |
|---|---|
| Package | `com.alvarorevilla.showscout` |
| Debounce · min query length · cache TTL | 350 ms · 2 chars · 5 min |
| Error mapping | HTTP 404 → `NotFound` · 429 → `RateLimited` · 5xx → `Server(code)` · timeout → `Timeout` · other `IOException` → `Network` · else → `Unknown` |
| Error recovery | `Network` → Retry + automatic retry when online · `NotFound` → Back · others → Retry |
| Query limits · loading delay | 2–100 chars · skeleton after 150 ms (at once for new typed text) |
| Endpoints | `GET search/shows?q=` (≤ 10 results, no paging) · `GET shows?page=0` (start screen) · `GET shows/{id}` |
| SDK | min 26 · compile 37 (minor 2) · target 37 · JVM 17 bytecode · Gradle on JDK 21 |

## Git
- GitFlow: `feature/issue-<n>-<slug>` → PR into `develop`; `release/x.y.z` → `main` + tag. Versions by phase: `v0.1.0` foundation → `v0.5.0` complete app → `v0.6.0` polish → `v1.0.0` delivery → `v1.0.1` final review → `v1.1.0` clarity → `v1.1.1` review fixes → `v1.1.2` final review fixes → `v1.1.3` design tokens → `v1.1.4` README. → [git workflow](docs/conventions/git-workflow.md)
- Conventional Commits in English: `test(data): …` then `feat(data): …`, `refactor(...)`, `docs: …`, `build: …`.
- **Every PR comes from an issue** (releases included), assigned to the owner. PR title: `[ISSUE-<number>] <description>` (e.g. `[ISSUE-12] Search screen`); body from [`.github/pull_request_template.md`](.github/pull_request_template.md); the issue is linked through its branch.

## Commands
```
./gradlew spotlessApply                   # format
./gradlew spotlessCheck detekt detektMain detektTest testDebugUnitTest -Proborazzi.test.verify=true koverVerify koverHtmlReport
                                          # pre-push check (must be green)
./gradlew recordRoborazziDebug            # re-record screenshots after an intended visual change
./gradlew compileDebugKotlin -PcomposeReports  # Compose stability reports (build/compose-reports)
./gradlew connectedDebugAndroidTest       # E2E on the connected phone
./gradlew installDebug                    # run the app
```

## Where things are
| Need | Go to |
|---|---|
| Why the architecture is like this | [docs/architecture/](docs/architecture/overview.md) |
| What each layer may contain | [docs/layers/](docs/layers) |
| Style, forbidden patterns, naming | [code style](docs/conventions/code-style.md) |
| How to test, which test proves which requirement | [testing](docs/conventions/testing.md) |
| UI states, accessibility, i18n | [ux](docs/conventions/ux.md) |
