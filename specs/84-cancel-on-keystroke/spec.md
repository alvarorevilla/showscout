# Spec — ISSUE-84 Cancel the search on every keystroke; never show an older result

> Superseded by #130, #131: `followField` reads the field and `SearchLoadPlanner` runs the loads (#130); the start list is "highly rated" and the query "normalized", not "trimmed" (#131).

| | |
|---|---|
| Issue | [#84](https://github.com/alvarorevilla/showscout/issues/84) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
Audit before v1.0.0 (reproduced with tests): the running search is cancelled only when the new text leaves the 350 ms debounce, not when it changes. In that window an older answer (a search, or the top-rated list) is shown under the new text. Keyboard Search, Retry and the reconnect auto-retry on an error screen re-run the last searched query, not the text in the field. The statement requires the in-flight request to be cancelled on a new search and no previous results ever shown.

## Scope
- The query change itself starts a new load (and cancels the running one); the debounce runs inside the new load.
- Results carry the query they belong to; the reducer drops any other.
- Keyboard Search, Retry and the reconnect retry use the text in the field.

## Out of scope
- The query as `TextFieldState` (#85).

## Requirements
| Id | Requirement |
|---|---|
| R1 | Any change of the (trimmed) query cancels the running load at once; the debounce runs inside the new load. |
| R2 | The reducer ignores a result whose query is not the current one (safety net). |
| R3 | Keyboard Search, Retry and the reconnect auto-retry act on the text in the field. |
| R4 | The restored query (process death) and keyboard Search skip the debounce. |
| R5 | Strict (owner decision): when the trimmed text changes, the previous content goes at once: `TooShort` for one character, `Loading` (skeleton) otherwise, until the new answer. |
| R6 | A change that keeps the trimmed text (a trailing space) restarts nothing. |
| R7 | Docs and README describe the new pipeline. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** "girls" answers in 200 ms **WHEN** "gossip" is typed while it runs **THEN** "girls" is cancelled and its results never show | `SearchCancellationTest` |
| A2 | **GIVEN** the top-rated list loads in 200 ms **WHEN** a query is typed at 100 ms **THEN** the list never shows under the query | `SearchCancellationTest` |
| A3 | **GIVEN** an error for "girls" **WHEN** "gossip" is typed and Search pressed **THEN** only "gossip" is searched, at once | `SearchCancellationTest` |
| A4 | **GIVEN** an error and a new query waiting for its debounce **WHEN** the connection returns **THEN** the old query is not re-run | `SearchCancellationTest` |
| A5 | Cancellation is asserted, not inferred: the fake records the cancelled queries | `FakeShowRepository` + tests |
| A6 | **GIVEN** results **WHEN** the text changes **THEN** they disappear at once (Loading or TooShort) | `SearchCancellationTest` |
| A7 | **GIVEN** results **WHEN** a trailing space is typed **THEN** no new request, results kept | `SearchCancellationTest` |
| A8 | **GIVEN** a new text **WHEN** an older result arrives late **THEN** the reducer drops it | `SearchCancellationTest` |
| A9 | **GIVEN** "girls" searched **WHEN** the text goes to "girl" and back **THEN** it is a new load: searched again, never stuck on the skeleton | `SearchCancellationTest` |

## Decisions
[Search while typing](../../docs/architecture/decisions.md) (owner decision: strict).
