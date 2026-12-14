# Spec — ISSUE-79 Remove dead code and the Lint error in the screenshot helper

| | |
|---|---|
| Issue | [#79](https://github.com/alvarorevilla/showscout/issues/79) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
A dead-code review before v1.0.0 checked Android Lint unused resources, declarations referenced nowhere (tests and
fixtures included), orphan test files (screenshot references, posters, JSON fixtures, assets), unused dependencies and
compiler warnings. It found two leftovers. Android Lint also reports one error introduced in #16: `captureScout` seeds
the posters inside a `remember` that returns `Unit` (`RememberReturnType`).

## Scope
- Remove the unused constant `LIMIT` from `ScoutSearchFieldTest`.
- Remove `androidTestImplementation(libs.androidx.test.ext.junit)` from `:app`: no E2E test uses it directly; it still
  arrives through `compose-ui-test-junit4`.
- Seed the posters before `setContent`, outside the composition.

## Out of scope
- Adding Lint to the pre-push check (owner decision: no).

## Requirements
| Id | Requirement |
|---|---|
| R1 | `ScoutSearchFieldTest` declares no unused constant. |
| R2 | `:app` declares no test dependency its tests do not use directly. |
| R3 | No `remember` returns `Unit`: the posters are seeded outside the composition. |
| R4 | No reference screenshot changes; the E2E suite still compiles and passes. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** the project **WHEN** `lintDebug` runs **THEN** no error | `./gradlew lintDebug` |
| A2 | **GIVEN** the screenshot tests **WHEN** verified **THEN** every reference matches | `testDebugUnitTest -Proborazzi.test.verify=true` |
| A3 | **GIVEN** the phone **WHEN** the E2E runs **THEN** green | `connectedDebugAndroidTest` |

## Decisions
Lint stays out of the pre-push check (owner decision, recorded in [decisions](../../docs/architecture/decisions.md)).
