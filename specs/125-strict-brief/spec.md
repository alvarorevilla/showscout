# Spec — ISSUE-125 Strict reading of the brief

| | |
|---|---|
| Issue | [#125](https://github.com/alvarorevilla/showscout/issues/125) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
A final adversarial review against the brief (seven independent reviewers, 39 concurrency scenarios, 66 mutations). Every requirement is met and proven; three things are worth fixing before delivery because the brief values them specially (correct concurrency and cancellation, testing):

- Read literally, "results of previous searches must not be shown": the field updates at once, the screen state a few dispatches later; an old answer landing in that window can show for under a frame under the new text.
- A timeout (TVMaze slow, the phone online) is an `IOException`, so it shows "You're offline" and waits for a reconnection that never comes.
- Three mutations survive the suite (an expired entry not freed on read, cutting before normalizing, Retry searching the old text after its debounce instead of at once).

## Scope
- The search screen pairs the content with the field's current text.
- `DataError.Timeout`, mapped once in `safeCall` and once in `toErrorUi()`.
- Three tests from the mutation run.

## Out of scope
A response whose items are all invalid stays an empty result (logged): it only happens if TVMaze breaks its own
schema.

## Requirements
| Id | Requirement |
|---|---|
| R1 | The search screen shows content only when it belongs to the text in the field now; otherwise it shows what a new search shows (skeleton or the too-short hint). |
| R2 | A timeout (`InterruptedIOException`, OkHttp's socket and call timeouts) is `DataError.Timeout`: "TVMaze isn't responding" with Retry; `Network` stays for no connection. |
| R3 | Tests kill the three surviving mutations. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** results of "from" **WHEN** the field already shows another text **THEN** none of them is shown | `SearchScreenTest` |
| A2 | **GIVEN** a socket timeout **WHEN** a call fails **THEN** `Timeout`, shown as the server message with Retry, no wait for reconnection | `BaseDataSourceTest`, `ErrorUiTest` |
| A3 | **GIVEN** each surviving mutation **WHEN** the suite runs **THEN** a test fails | `InMemoryCacheTest`, `SearchShowsUseCaseTest`, `SearchCancellationTest` |

## Decisions
Rows "Content under the field" and "Timeout" in [decisions](../../docs/architecture/decisions.md).
