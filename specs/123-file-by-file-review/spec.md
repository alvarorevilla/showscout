# Spec — ISSUE-123 File-by-file review before delivery

| | |
|---|---|
| Issue | [#123](https://github.com/alvarorevilla/showscout/issues/123) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
A file-by-file review of the whole repository (384 files: code, tests, build, docs) before delivery. No bug in the app's logic; one accessibility bug, process wording left in code, docs that drifted from the code, tests that check less than their names say, and readability of the file a reviewer reads most.

## Scope
- R1 to R6 below, one commit per group after the failing tests.

## Out of scope
Behaviour changes other than R1.

## Requirements
| Id | Requirement |
|---|---|
| R1 | The empty and error states scroll when they do not fit (landscape, large font), so Retry is always reachable. |
| R2 | No process wording in code, tests or build config (decision titles, "owner decision", "the statement's"): only the technical why. |
| R3 | Docs and templates match the code (module dependencies, dispatchers, caches, MVI roles, version, ranges, test patterns). |
| R4 | Tests check what their names say (mapper invalid time/end date, visible subtitle, two keystrokes in separate frames, rating text, logged tag and message, colour constants, string-literal scanner). |
| R5 | `SearchViewModel` reads in one pass: one text sync per action, a short structured KDoc, no clashing names; KDoc never repeats a constant's value. |
| R6 | Polish: design-system components reuse `ScoutIconButton`; MVI events are internal; the catalog is grouped and sorted; plain README wording. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** an error state in a short window **WHEN** shown **THEN** Retry can be scrolled into view and tapped | `ScoutErrorTest` |
| A2 | **GIVEN** a TVMaze time "25:99" or end date "garbage" **WHEN** mapped **THEN** null, not a failure | `ShowMapperTest` |
| A3 | **GIVEN** "fro" then "from" in separate frames **WHEN** results were shown **THEN** the results come back | `SearchCancellationTest` |
| A4 | **GIVEN** every change **WHEN** the pre-push check runs **THEN** green; screenshots change only where intended | pre-push check |

## Decisions
None new: every change follows existing decisions and conventions.
