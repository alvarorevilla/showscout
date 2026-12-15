# CLAUDE.md — ShowScout

Working guide for every contributor (human or assistant). It is the entry point: short rules here, full reasoning in [`docs/`](docs/README.md). Keep both in sync in the same PR.

## What this repository is
A technical test: an Android app that searches TV shows over the public **TVMaze API** (search → list → detail). It is evaluated on **clean architecture, separation of responsibilities, correct concurrency and cancellation, cache, and tests**. Every requirement of the statement must be implemented flawlessly and proven by a test — see [requirements](docs/requirements.md) (the statement, each with its test) and the full table in [testing](docs/conventions/testing.md).

## Non-negotiable rules
1. **Tests first.** A failing `test(...)` commit precedes every `feat(...)` commit.
2. **Copy the template.** Any new class, test or module starts from its file in [`docs/templates/`](docs/templates/README.md). Do not invent new shapes.
3. **Dependencies point inward.** `presentation → domain ← data`; `core` never depends on a feature; features never depend on each other. → [modules](docs/architecture/modules.md)
4. **Never swallow cancellation.** `CancellationException` is always rethrown; no `runCatching` in suspend code. → [cancellation](docs/architecture/cancellation.md)
5. **Errors are values.** Repositories and use cases return `Outcome<T, DataError>`; nothing throws for control flow. The one exception is settings (decision "Preference errors"): a preference failure is logged and has a fallback, so its port returns `Flow<AppSettings>` / `Unit`. → [errors](docs/architecture/errors.md)
6. **Explain the why.** KDoc and docs state intent and the rejected alternative, not what the code already says. The reviewer reads everything.
7. **Commits and PRs are authored by the repository owner only**, with no co-author trailers or tool footers.
8. **Never push red.** No CI exists: run the pre-push check below before every push.

## Before writing code
- [ ] There is an issue for it, and you are on its `feature/issue-<n>-<slug>` branch from `develop`.
- [ ] You read the layer doc ([domain](docs/layers/domain.md) · [data](docs/layers/data.md) · [presentation](docs/layers/presentation.md)) and the matching template.
- [ ] You wrote the test cases from the issue as GIVEN/WHEN/THEN, and they fail.

## Architecture at a glance
- **18 modules:** `:app`; `:core:{common, network, designsystem, ui, testing}`; `:core:architecture:{domain, data, presentation}`; `:feature:shows:{domain, data, presentation, testing}`; `:feature:settings:{domain, data, presentation, testing}`; `:architecture-tests`. Pure Kotlin/JVM: every `domain` and `testing` module, `:core:common` and `:architecture-tests`, so Android does not compile in the domain; the rest are Android libraries.
- **Dependency inversion:** domain is the core and defines the ports (`ShowRepository`); data implements them (`internal ShowRepositoryImpl`). Interfaces only at boundaries (layer ports, and platform services such as `NetworkMonitor`, `Logger`, `ImagePreloader`). Konsist tests in `:architecture-tests` enforce the rules.
- **Archetype** (base classes, split by layer): `Outcome`, `DataError`, `UseCase`, `AppDispatchers`, `BaseDataSource` (`safeCall`), `BaseRepository` (`cacheFirst`), `InMemoryCache<K, V>`, `BaseMviViewModel<S, E, R, F>`. → [archetype](docs/architecture/archetype.md)
- **Presentation:** MVI with a reducer; the search field edits the ViewModel's `TextFieldState`, every other action goes through `onEvent(event)`, which takes user events only; results are an internal `XResult` type that only the ViewModel dispatches; one file per `State` / `Event` / `Result` / `Effect`; stateful `XRoute` + stateless `XScreen`.
- **Search pipeline:** the field's `TextFieldState` is the only owner of the text; `followField(text)` derives the saved copy (`SavedStateHandle`, process death), for a new search the state (first) and the load, after every committed write of any kind (one `snapshotFlow`; nothing runs inside an edit) and before keyboard Search, Retry and each result. `SearchLoadPlanner` runs the loads: each change of the normalized text (`SearchQuery` is the one place for normalization, the 100-char cap and the 2-char minimum), a Search or a Retry replaces a `Load`; `flatMapLatest` cancels the running one at once; only a typed one waits for the 350 ms debounce (Search and Retry run at once). An answer reaches the ViewModel only while its load is the requested one (a replaced load is also cancelled in the call); results carry their query and the reducer drops any that is not the state's. The screen draws `SearchState.contentFor(field text)`: the waiting content in the frame before the state follows a write. Both run through one `LatestAttemptRunner` (`:core:architecture:presentation`): the detail's Retry cancels the same way, in the call, and a replaced attempt's answer never lands.
- **Errors in the UI:** `DataError.toErrorUi()` gives message + recovery; `NetworkMonitor` retries automatically the errors whose `DataError.isConnectivity` is true (`Network`), decided by the ViewModel from the domain error: one retry per reconnection, for the error on screen then or the outcome of the exact load in flight across it (`ContentStatus`: waiting for the network · loading, with the load's identity · settled); a later error while online is never repeated, and nothing loops; every edge case per element is listed in [ux](docs/conventions/ux.md#errors-and-edge-cases-by-element).
- **Cache:** `ShowSearchCacheDataSource`, `ShowDetailCacheDataSource` and `ShowIndexCacheDataSource` over `InMemoryCache` (TTL 5 min counted with `ElapsedRealtimeTimeSource`, at most 50 entries LRU, `Mutex`); the repository combines sources with `cacheFirst`; only `Success` is stored, and for the index only a non-empty `Success`. → [cache](docs/architecture/cache.md)
- **Navigation 3:** feature-owned entries (`showsEntries`), the id and the known name travel (the data is loaded by id), assisted injection for `DetailViewModel`. → [navigation](docs/architecture/navigation.md)
- **Design system:** every component is prefixed `Scout` (`ScoutTheme`, `ScoutText`, `ScoutIcon`, `ScoutButton`, `ScoutLinkButton`, `ScoutIconButton`, `ScoutSectionTitle`, `ScoutTopAppBar`, `ScoutScaffold`, `ScoutSearchField`, `ScoutAsyncImage`, `ScoutRating`, `ScoutIcons`; states `ScoutEmpty`/`ScoutError`; loading skeletons are per screen, built from `ScoutSkeleton`). Features never import `material3` directly; **a component used in two places moves to the design system**. → [ux](docs/conventions/ux.md)
- **English only, left to right:** dates, times and numbers are formatted with `AppLocale` and strings with a number come from `appPluralStringResource` (`:core:designsystem` `locale` package, the only one allowed to pick a locale: `LocaleRulesTest`); the air time follows the phone's 12/24 h setting. → [ux](docs/conventions/ux.md#i18n)
- **Strict build:** visibility is never written as `public` (Kotlin's default; `PublicModifierRulesTest`), and a declaration no other module uses is `internal` or `private`; progressive mode and warnings as errors everywhere; detekt with type resolution (`detektMain`, `detektTest`); Compose stability from `compose-stability.conf` (`List<_>`, `java.time`, `DataError`). Konsist also checks that presentation reaches the domain only through use cases, data never imports UI (`core.ui`, `core.designsystem`, presentation), repositories extend `BaseRepository` (settings excepted: no cache, no `Outcome`) and results are internal or private. → [code style](docs/conventions/code-style.md)
- Every decision with its reason and rejected alternative: [decisions](docs/architecture/decisions.md).

## Key values
| Item | Value |
|---|---|
| Package | `com.alvarorevilla.showscout` |
| Debounce · min query length · cache TTL | 350 ms · 2 chars · 5 min |
| Error mapping | HTTP 404 → `NotFound` · 429 → `RateLimited` · 5xx → `Server(code)` · timeout → `Timeout` · other `IOException` → `Network` · else → `Unknown` |
| Error recovery | `Network` → Retry + automatic retry when online · `NotFound` → Back · others → Retry |
| Query limits · loading delay | 2–100 chars · skeleton only after 150 ms |
| Endpoints | `GET search/shows?q=` (≤ 10 results, no paging) · `GET shows?page=0` (start screen) · `GET shows/{id}` |
| SDK | min 26 · compile 37 (minor 2) · target 37 · JVM 17 bytecode · Gradle on JDK 21 |

## Workflow
- GitFlow: `feature/issue-<n>-<slug>` → PR into `develop`; `release/x.y.z` → `main` + tag. Versions by phase: `v0.1.0` foundation → `v0.5.0` complete app → `v0.6.0` polish → `v1.0.0` delivery → `v1.0.1` final review. → [git workflow](docs/conventions/git-workflow.md)
- Conventional Commits in English: `test(data): …` then `feat(data): …`, `refactor(...)`, `docs: …`, `build: …`.
- **Step by step:** follow the project skill [task-workflow](.claude/skills/task-workflow/SKILL.md) for issues, branches, commits, PRs and releases.
- **Spec-driven:** every task starts with `specs/<n>-<slug>/spec.md` (commit 1), then failing tests (commit 2), then code (commit 3). Branch `feature/issue-<n>-<slug>`, created from the issue.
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

## Skills and agents (`.claude/`)
| Group | Use |
|---|---|
| Process | [task-workflow](.claude/skills/task-workflow/SKILL.md) · [release](.claude/skills/release/SKILL.md) · [ask-decision](.claude/skills/ask-decision/SKILL.md) |
| Code | [new-code](.claude/skills/new-code/SKILL.md) · [new-template](.claude/skills/new-template/SKILL.md) · [add-dependency](.claude/skills/add-dependency/SKILL.md) |
| Quality | [verify](.claude/skills/verify/SKILL.md) · [device-check](.claude/skills/device-check/SKILL.md) · [write-docs](.claude/skills/write-docs/SKILL.md) |
| Agent | [pr-reviewer](.claude/agents/pr-reviewer.md): independent, read-only review before every PR |

## Where things are
| Need | Go to |
|---|---|
| Why the architecture is like this | [docs/architecture/](docs/architecture/overview.md) |
| What each layer may contain | [docs/layers/](docs/layers) |
| Style, forbidden patterns, naming | [code style](docs/conventions/code-style.md) |
| How to test, which test proves which requirement | [testing](docs/conventions/testing.md) |
| UI states, accessibility, i18n | [ux](docs/conventions/ux.md) |
| Template for any class/test/module | [docs/templates/](docs/templates/README.md) |
