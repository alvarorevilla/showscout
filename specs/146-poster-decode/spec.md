# Spec — ISSUE-146 Poster decode

| | |
|---|---|
| Issue | [#146](https://github.com/alvarorevilla/showscout/issues/146) |
| Milestone | v1.0.1 |
| Status | Approved |

## Context
The preload decodes a poster at most at 1024 px. `ScoutAsyncImage` asks Coil for the original size, and Coil
serves a cached image only to a request that it satisfies. TVMaze original posters are often 2000×3000, so on the
detail screen the preloaded copy missed the cache and the poster was decoded again at full size.

## Scope
- The preload and `ScoutAsyncImage` use one poster request: same size, precision and scale.

## Out of scope
Lazy OkHttp creation, an HTTP cache, skeleton animation cost (owner decision on simplicity).

## Requirements
| Id | Requirement |
|---|---|
| R1 | A preloaded poster is drawn from the memory cache, at the size the preload decoded. |
| R2 | One function builds the poster request for both the preload and the image. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a poster larger than 1024 px, preloaded **WHEN** the image is drawn **THEN** it is drawn from the memory cache | `ScoutAsyncImageTest` "GIVEN a large preloaded poster WHEN drawn THEN it comes from the memory cache" |
| A2 | **GIVEN** a small poster **WHEN** preloaded **THEN** it keeps its own size | `CoilImagePreloaderTest` (existing) |
| A3 | **GIVEN** the app on the phone **WHEN** a detail with a 2000×3000 poster is shown **THEN** no gray flash, and graphics memory does not grow | device check, screenshots unchanged |
| A4 | **GIVEN** a list poster **WHEN** shown **THEN** nothing changes | screenshots unchanged, device check |

## Decisions
Row "Poster preload size" in docs/architecture/decisions.md.
