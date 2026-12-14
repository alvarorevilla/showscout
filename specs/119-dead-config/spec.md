# Spec — ISSUE-119 Remove the unused build configuration

| | |
|---|---|
| Issue | [#119](https://github.com/alvarorevilla/showscout/issues/119) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
A sweep of the whole repository for anything unused: declarations in production, test and `testing` code (with uses counted apart from declarations of the same name), Android resources (and whether production uses them, not only tests), test fixtures and posters, screenshot references, version-catalog entries, convention plugins, module and library dependencies, docs and templates, manifest permissions, Android Lint and Kotlin compiler warnings (0). Everything is used except two pieces of build configuration and one test-only list in production code (found by R8's usage report of the release APK).

## Scope
- `api(projects.core.testing)` removed from the feature `testing` modules; `:feature:shows:testing` declares `kotlinx-coroutines-core`, which it got through it.
- Four multiplatform globs removed from the detekt configuration.
- `ScoutIcons.all` moved from production into the screenshot test that uses it.

## Out of scope
The duplicate MockK test dependency in `:core:network` is removed in #117 (it was added there; it did not reach `develop` and was removed in #121). Other code R8 reports as unused at run time is used at compile time (constants, DI bindings, previews) or by design (`SettingsEffect`, the effect type of a screen without effects).

## Requirements
| Id | Requirement |
|---|---|
| R1 | The feature `testing` modules no longer re-export the whole test stack with `api(projects.core.testing)`: every module that uses them declares `testImplementation(projects.core.testing)` itself. `:feature:settings:testing` needs nothing else (coroutines come from its domain); `:feature:shows:testing` declares the one library its fakes use, `kotlinx-coroutines-core`. |
| R2 | detekt's `TooGenericExceptionCaught` excludes only source sets this project has (`test`, `androidTest`), not the Kotlin Multiplatform ones (`commonTest`, `jvmTest`, `androidUnitTest`, `androidInstrumentedTest`). |
| R3 | No production code exists only for tests: the icon list the design-system screenshot test draws (`ScoutIcons.all`, found by R8's usage report of the release APK) moves into that test. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** R1 **WHEN** every module and test compiles and the unit tests run **THEN** all green | pre-push check |
| A2 | **GIVEN** R2 **WHEN** detekt runs **THEN** no new finding | `./gradlew detekt` |
| A3 | **GIVEN** R3 **WHEN** the screenshot tests verify **THEN** the icon set image is unchanged | `DesignSystemScreenshotTest` (`-Proborazzi.test.verify=true`) |

## Decisions
None: no convention changes. No behaviour changes, so there is no failing-test commit; the pre-push check and the screenshot verification prove it.
