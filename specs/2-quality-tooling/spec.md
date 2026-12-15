# Spec — ISSUE-2 Quality tooling and architecture tests

> Superseded by #132: detekt 2 with type resolution; the pre-push check also runs `detektMain` and `detektTest`.

| | |
|---|---|
| Issue | [#2](https://github.com/alvarorevilla/showscout/issues/2) |
| Milestone | v0.2.0 |
| Status | Approved |

## Context
There is no CI: every quality gate runs locally before each push, so it must be automated, fast and part of one
command. The architecture rules must also be executable, so that no later task can break them silently.

## Scope
- **Spotless + ktlint 1.8** (`android_studio` style) with the **Compose rules for ktlint** on every Kotlin source and
  build script.
- **detekt 1.23.8**: default rules plus a project config adapted to Compose; 0 issues allowed, no baseline.
- **Kover**: report aggregated over all modules and a verify rule of **≥ 80 % line coverage** on logic (generated
  code, DI modules, composables, theme and `:app` excluded).
- **`:architecture-tests`** (pure JVM) with **Konsist** rules from
  [test-architecture](../../docs/templates/tests/test-architecture.md).
- **Roborazzi + Robolectric** configured for Compose modules; references in `src/test/screenshots/`.
- Pure JVM modules answer to `testDebugUnitTest`, so one command runs every test.

## Out of scope
Screenshot tests themselves (#11–#13). CI.

## Requirements
| Id | Requirement |
|---|---|
| R1 | `spotlessCheck` fails on badly formatted Kotlin or a Compose rule violation, in any module or build script. |
| R2 | `detekt` fails on any issue in any module; the config accepts idiomatic Compose (PascalCase composables, etc.). |
| R3 | `koverVerify` fails when line coverage of the logic is below 80 %; `koverHtmlReport` aggregates every module. |
| R4 | The Konsist rules run inside `testDebugUnitTest` and fail when a rule is broken. |
| R5 | `recordRoborazziDebug` / `-Proborazzi.test.verify=true` are available in Compose modules. |
| R6 | The pre-push check is one command: `./gradlew spotlessCheck detekt testDebugUnitTest -Proborazzi.test.verify=true koverVerify koverHtmlReport`. |
| R7 | All tools are configured once, in `build-logic` (root included, through `showscout.root`); versions in the catalog (latest stable). |
| R8 | Every string in Kotlin code (production, tests and build-logic) is a named constant; a Konsist rule fails on any other literal. detekt also analyses build-logic. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** the current code **WHEN** the pre-push check runs **THEN** it passes | Command |
| A2 | **GIVEN** a Kotlin file with wrong formatting **WHEN** `spotlessCheck` runs **THEN** it fails | Temporary break, then reverted |
| A3 | **GIVEN** a detekt violation (e.g. a magic number in logic) **WHEN** `detekt` runs **THEN** it fails | Temporary break, then reverted |
| A4 | **GIVEN** a domain file importing a data package **WHEN** `testDebugUnitTest` runs **THEN** `LayerRulesTest` fails | Temporary break, then reverted |
| A5 | **GIVEN** a feature file importing `androidx.compose.material3` **WHEN** `testDebugUnitTest` runs **THEN** the design system rule fails | Temporary break, then reverted |
| A6 | **GIVEN** a Compose module **WHEN** listing its tasks **THEN** `recordRoborazziDebug` exists | `./gradlew :core:designsystem:tasks` |
| A7 | **GIVEN** a string literal (also a URL containing `//`) in a test or in build-logic **WHEN** `testDebugUnitTest` runs **THEN** `StringLiteralRulesTest` fails naming file and line; a `'"'` char literal does not | Temporary break, then reverted |
| A8 | **GIVEN** untested logic **WHEN** `koverVerify` runs **THEN** it fails below 80 % | Temporary break, then reverted |
| A9 | **GIVEN** a detekt violation in build-logic **WHEN** `detekt` runs **THEN** the root task fails | Temporary break, then reverted |

## Decisions
ktlint `android_studio` style; detekt strict without baseline; Kover 80 % on logic; Compose rules through ktlint
because the current ones require detekt 2.0 (alpha). Recorded in [decisions](../../docs/architecture/decisions.md).
