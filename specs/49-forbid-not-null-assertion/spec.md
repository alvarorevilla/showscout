# Spec — ISSUE-49 Forbid `!!` everywhere

> Superseded by #132: detekt 2 runs with type resolution (`detektMain`, `detektTest`); the `!!` rule stays.

| | |
|---|---|
| Issue | [#49](https://github.com/alvarorevilla/showscout/issues/49) |
| Milestone | v0.5.0 |
| Status | Approved |

## Context
Owner rule: no `!!` in the code, tests included. None exists today and the style guide forbids it, but nothing
enforces it: detekt's `UnsafeCallOnNullableType` needs type resolution, which the `detekt` task does not run, so a `!!`
even in production code passes the pre-push check (checked with a temporary probe). Type resolution in detekt 1.23
does not support Kotlin 2.5.

## Scope
`:architecture-tests`: `NotNullAssertionRulesTest` scans every `.kt` and `.kts` file of the project (production,
tests, test-support modules, build-logic, Gradle scripts) and fails on `!!` outside strings, chars and comments. The
tokenizer of `StringLiteralRulesTest` is shared, so both rules read Kotlin the same way. Docs: code-style, decisions,
test-architecture template.

## Requirements
| Id | Requirement |
|---|---|
| R1 | A `!!` in any Kotlin source or Gradle script fails `testDebugUnitTest`, naming file and line. |
| R2 | The current code passes the pre-push check. |
| R3 | `!!` inside a string, a char literal or a comment is not reported; inside a string template `${...}` it is (that is code). |
| R4 | Every architecture rule re-runs when any `.kt`/`.kts` file changes (found while proving R1: Gradle reused the last result, so a violation in another module passed the normal check). |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a `!!` in production code **WHEN** the check runs **THEN** it fails | Temporary break, then reverted |
| A2 | **GIVEN** a `!!` in a unit test **WHEN** the check runs **THEN** it fails | Temporary break, then reverted |
| A3 | **GIVEN** a `!!` in a test-support module, in build-logic and in a `.kts` script **WHEN** the check runs **THEN** it fails | Temporary break, then reverted |
| A4 | **GIVEN** the current code **THEN** the pre-push check passes | Command |
| A5 | **GIVEN** `"!!"` in a string and `!!` in a comment **THEN** not reported | `NotNullAssertionRulesTest` |
| A6 | **GIVEN** a green run **WHEN** a `!!` is added to a production file and the check runs without `--rerun` **THEN** the rules run and fail | Temporary break, then reverted |
