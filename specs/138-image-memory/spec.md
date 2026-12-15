# Spec — ISSUE-138 Image memory

| | |
|---|---|
| Issue | [#138](https://github.com/alvarorevilla/showscout/issues/138) |
| Milestone | v1.0.1 |
| Status | Approved |

## Context
The poster preload asked Coil for 1024 px with its default exact precision, so a TVMaze medium poster (210×295) was
scaled up to about 729×1024 in memory, roughly twelve times its size, for every row of every list.

## Scope
- The preload decodes a poster at most at 1024 px and never scales it up.

## Out of scope
Changing how `ScoutAsyncImage` requests images, lazy OkHttp creation, lazy HTML stripping (riskier changes to loading
that works; owner decision on simplicity).

## Requirements
| Id | Requirement |
|---|---|
| R1 | A poster smaller than 1024 px is cached at its own size. |
| R2 | A poster larger than 1024 px is still cached reduced. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a small poster **WHEN** preloaded **THEN** it is cached at its own size, not scaled up | `CoilImagePreloaderTest` "GIVEN a small poster WHEN preloaded THEN cached at its own size" |
| A2 | **GIVEN** a huge poster and a missing one **WHEN** preloaded **THEN** the first is cached, reduced | `CoilImagePreloaderTest` (existing) |
| A3 | **GIVEN** the app on the phone **WHEN** lists and a detail are shown **THEN** they look the same and use less memory | device check (`dumpsys meminfo`), screenshots unchanged |

## Decisions
Row "Poster preload size" in docs/architecture/decisions.md.
