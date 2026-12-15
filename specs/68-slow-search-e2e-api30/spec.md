# Spec — ISSUE-68 Slow-search E2E times out on Android 11 (API 30)

> Superseded by #90, #139: the sample search is "from" (#90); one recording dispatcher in `MockWebServerRule` answers the start screen (#139).

| | |
|---|---|
| Issue | [#68](https://github.com/alvarorevilla/showscout/issues/68) |
| Milestone | v0.6.0 |
| Status | Approved |

## Context
`SearchToDetailTest` "GIVEN a slow search WHEN a new query THEN only its results ever show" fails on the API 30
emulator (`ci_repro_emulator`, 320×640 dp). The app is not slow there: the held "girls" request is cancelled and
"lost" answers in milliseconds. The screen only fits three rows (the three shows named "Lost"), and the test waited
for "Paradise Lost", the fourth result. A lazy list does not compose rows off screen, so it never appeared. On the
Android 14 phone the row fits, so the test passed there.

## Scope
- The suite only waits for, or rules out, the first row of a result, which is on screen on any screen size: "Lost" for the new results and "GIRLS" (second row) for the stale ones, also in the other two flows, which waited for "Gilmore Girls", the third row. Not "Girls": the start screen lists it too.

## Out of scope
- App changes: the behaviour under test is correct.
- Timeout changes: the windows are unchanged.

## Requirements
| Id | Requirement |
|---|---|
| R1 | The E2E suite is green on API 30 and on the Android 14 phone. |
| R2 | The test still proves cancellation: its window stays below OkHttp's 10 s read timeout. |
| R3 | What the tests wait for, or rule out, does not depend on the screen size: it is in the first row of the results. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a held "girls" request **WHEN** "lost" is typed on API 30 **THEN** its first row ("Lost") shows within the window | `SearchToDetailTest` "GIVEN a slow search WHEN a new query THEN only its results ever show", on the API 30 emulator |
| A2 | **GIVEN** the same **WHEN** run on the Android 14 phone **THEN** it passes, and the whole E2E suite passes on both | `./gradlew connectedDebugAndroidTest` on both devices |
| A3 | **GIVEN** the pipeline does not cancel (`flatMapLatest` → `flatMapConcat`) **WHEN** the test runs **THEN** it fails: "Lost" does not show within the 5 s window | Manual mutation on the API 30 emulator |
| A4 | **GIVEN** the old search is not cancelled but only overtaken (`flatMapLatest` → `flatMapMerge`) **WHEN** "girls" is released **THEN** the test fails: "GIRLS" shows | Manual mutation on the API 30 emulator and the phone |

## Decisions
None: the fix is in the test.
