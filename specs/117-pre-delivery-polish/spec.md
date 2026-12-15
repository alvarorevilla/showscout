# Spec — ISSUE-117 Pre-delivery polish from the final review

> Superseded by #131: the internal names are renamed too (`HighlyRated`, `GetHighlyRatedShowsUseCase`).

| | |
|---|---|
| Issue | [#117](https://github.com/alvarorevilla/showscout/issues/117) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
Findings of the pre-delivery review (overall, Kotlin/Compose and test reviewers) chosen by the owner:
the start-screen heading promises more than it ranks, and two failures can pass unseen. A debug APK linked from the README lets a reviewer try the app without Android Studio 2026.2.

## Scope
- The start-screen heading renamed; the screenshots that show it recorded again.
- A warning when the network callback cannot be registered, and when TVMaze items are dropped.
- The README links the debug APK attached to the latest release. (The loading delay is already pinned: `DelayedLoadingTest` asserts 150 ms.)

## Out of scope
The demo GIF is recorded again in the release (#115), since it shows the heading. Internal names stay.

## Requirements
| Id | Requirement |
|---|---|
| R1 | The start-screen heading reads "Highly rated" (it ranks page 0 of the TVMaze index, not all of TVMaze). Internal names (`TopRated`, `GetTopRatedShowsUseCase`) stay. |
| R2 | If registering the default-network callback throws, the network monitor logs a warning, emits the value it seeded and ends; the app does not crash. |
| R3 | When TVMaze sends items that cannot be mapped (search or index), the remote data source logs how many it dropped; the valid ones are still returned. |
| R4 | The README's "How to run" links the APK attached to the latest release. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a blank query **WHEN** the top list shows **THEN** the heading is "Highly rated" | `SearchScreenTest`, screenshots `search_top_rated_*` |
| A2 | **GIVEN** registration throws **WHEN** collecting `isOnline` **THEN** the seeded value, no exception, one warning | `ConnectivityManagerNetworkMonitorTest` |
| A3 | **GIVEN** a response with an invalid item **WHEN** searching or loading the index **THEN** the valid shows and one warning with the dropped count | `ShowRemoteDataSourceImplTest` |

## Decisions
Rows "Start-screen heading", "Network callback failure" and "Dropped API items" in
[decisions](../../docs/architecture/decisions.md).
