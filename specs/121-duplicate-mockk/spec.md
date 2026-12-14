# Spec — ISSUE-121 Drop the duplicate MockK test dependency

| | |
|---|---|
| Issue | [#121](https://github.com/alvarorevilla/showscout/issues/121) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
The final dead-code pass on `develop` after #118 and #120 found one leftover: `:core:network` declares `testImplementation(libs.mockk)`, which `testImplementation(projects.core.testing)` already provides (`api(libs.mockk)`). The fix was committed to the #117 branch after PR #118 had been merged, so it never reached `develop`.

## Scope
- One line removed from `core/network/build.gradle.kts`.

## Out of scope
Nothing else: the rest of the sweep is already in `develop` (#118, #120).

## Requirements
| Id | Requirement |
|---|---|
| R1 | `:core:network` gets MockK only through `:core:testing`; no duplicate declaration. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** R1 **WHEN** `:core:network`'s tests run **THEN** they compile and pass | pre-push check |

## Decisions
None. Build configuration only, so there is no failing-test commit; the pre-push check proves it.
