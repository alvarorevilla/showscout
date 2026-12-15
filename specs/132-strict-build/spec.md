# Spec — ISSUE-132 Explicit API, Compose stability, typed detekt, Konsist gaps

| | |
|---|---|
| Issue | [#132](https://github.com/alvarorevilla/showscout/issues/132) |
| Milestone | v1.0.1 |
| Status | Approved |

## Context
Part 4 of 4 of the strict-review follow-up. The build does not enforce what the docs claim: a library declaration
is public unless someone remembers `internal`; the Compose compiler cannot prove that lists and `java.time` values are
stable; detekt runs without type resolution, so its type-dependent rules (coroutines, `IgnoredReturnValue`,
`RedundantSuspendModifier`, `UnsafeCallOnNullableType`…) never run; and some architecture rules are only written down
(presentation goes through use cases, repositories extend `BaseRepository`, results are internal, data never reaches
the UI) or are checked by a substring scan that misses `catch(e: …)` and the Flow `.catch { }` operator.

## Scope
- Kotlin explicit API mode (strict) and progressive mode through build-logic; every library declaration either
  explicitly `public` (another module uses it) or `internal` / `private`; explicit return types on public API.
- Compose compiler configured through build-logic: a stability configuration file at the repository root and optional
  stability reports and metrics behind `-PcomposeReports`.
- detekt with type resolution (`detektMain`, `detektTest`) in the pre-push check, and its findings fixed.
- Konsist rules: presentation never imports a domain repository; repository implementations extend
  `BaseRepository` (settings excepted); presentation `*Result` types are internal or private; data never imports
  presentation, `:core:ui` or `:core:designsystem`; the use-case catch rule reads code only and finds every form of
  catch.
- Docs, `CLAUDE.md` and skills updated with the new pre-push command and decisions.

## Out of scope
Behavior and visual changes: the screenshots verify unchanged.

## Requirements
| Id | Requirement |
|---|---|
| R1 | Explicit API mode (strict) on every library module (core, domain, data, presentation, testing; test fixtures included), set in build-logic; `:app` (composition root, nothing depends on it) and `:architecture-tests` (test sources only, which explicit API never checks) are left as they are. Progressive mode on every module. A declaration no other module uses is `internal` or `private`; public functions and properties declare their return types. |
| R2 | The Compose compiler reads `compose-stability.conf` (repository root) through build-logic: `kotlin.collections.List<_>` (stable when its elements are), `java.time.LocalDate`, `java.time.LocalTime` and the domain's `DataError` are stable; `-PcomposeReports` writes reports and metrics to each module's `build/compose-reports`. The UI models are stable in the reports. |
| R3 | detekt runs with type resolution on main and test sources of every module (`detektMain`, `detektTest`) in the pre-push check, with no finding; if the toolchain cannot, the reason is documented. |
| R4 | Konsist rules, each strict and with self-tests on samples: presentation never imports a domain `repository` package; every `*RepositoryImpl` extends `BaseRepository`, except `SettingsRepositoryImpl` (no cache, no `Outcome`); every top-level presentation `*Result` is internal or private; data never imports presentation, `core.ui` or `core.designsystem`; use cases never catch, by `try`/`catch` (with or without a space), the Flow `.catch` operator, any `*Catching` (`runCatching`, `mapCatching`, `recoverCatching`) or the Flow `retry` / `retryWhen`, read in code only (strings and comments left out). |
| R5 | `CLAUDE.md`, the testing, code-style and git-workflow docs, the skills, the architecture-test template and the decisions follow the code. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a library declaration without a visibility modifier **WHEN** it compiles **THEN** the build fails | explicit API mode, `compileDebugKotlin` |
| A2 | **GIVEN** the Compose reports (`-PcomposeReports`) **WHEN** read **THEN** `ShowUiModel` and `ShowDetailUiModel` are stable and the error contents keep a stable `DataError` | `presentation-classes.txt` |
| A3 | **GIVEN** a suspend function that calls no suspend function, or a coroutine rule broken **WHEN** the pre-push check runs **THEN** detekt fails it | `detektMain`, `detektTest` |
| A4 | **GIVEN** a presentation file importing a domain repository **WHEN** scanned **THEN** found | `LayerRulesTest` "a domain repository import" |
| A5 | **GIVEN** a data file importing presentation, `core.ui` or `core.designsystem` **WHEN** scanned **THEN** found; `core.uikit` is not `core.ui` | `LayerRulesTest` "presentation, core ui, design system, lookalike imports" |
| A6 | **GIVEN** a repository implementation without `BaseRepository` **WHEN** inspected **THEN** reported | `InheritanceRulesTest` "a repository with and one without the base" |
| A7 | **GIVEN** a top-level presentation `*Result` that is neither internal nor private **WHEN** inspected **THEN** reported | `VisibilityRulesTest` "internal, private and public results" |
| A8 | **GIVEN** `catch(e: …)`, `catch (e: …)`, `.catch { }`, `runCatching`, `mapCatching`, `recoverCatching`, `retry` or `retryWhen` in code **WHEN** scanned **THEN** each is found; **GIVEN** catch only in strings, comments or a longer name **THEN** nothing | `UseCaseRulesTest` |
| A9 | **GIVEN** the code **WHEN** the pre-push check runs **THEN** it is green, the screenshots verify unchanged and no unused declaration remains | pre-push check, grep |

## Decisions
Rows "Explicit API", "Compose stability", "Typed detekt", "Settings repository base" and "Architecture rule
samples" in [decisions](../../docs/architecture/decisions.md).
