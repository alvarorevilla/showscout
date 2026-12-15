# Spec — ISSUE-65 Keep the skeleton until the posters are loaded

> Superseded by #130, #131, #138: the load, preload and fold run in `loadWithSkeleton` (#130); "highly rated", not "top rated" (#131); posters decode at most at 1024 px (#138); `FakeImagePreloader` lives in the shows presentation tests.

| | |
|---|---|
| Issue | [#65](https://github.com/alvarorevilla/showscout/issues/65) |
| Milestone | v0.6.0 |
| Status | Approved |

## Context
The skeleton disappeared as soon as the data arrived, and each poster popped in afterwards. The owner wants the skeleton to stay until the screen is complete, images included, in both the list and the detail. Owner decisions:
- the ViewModel preloads the visible posters with Coil after the data arrives, then shows everything at once;
- the wait for images is capped at 3 s; a failed image counts as done.

## Scope
- `:core:architecture:presentation`: the `ImagePreloader` port, `preloadImages` (parallel, distinct, capped at
  `IMAGE_WAIT_MS` = 3 s) and `VISIBLE_ROWS`-style limits stay in the features.
- `:app`: `CoilImagePreloader` on the app's `ImageLoader` (`enqueue` + `await`: a download is not cancelled by the cap
  or by a newer query, so the cache still warms up).
- Search and detail ViewModels preload inside `withDelayedLoading`, after a successful load.
- `:core:testing`: `FakeImagePreloader` (records URLs, virtual delay).

## Out of scope
Preloading rows below the fold; image sizes or a CDN.

## Requirements
| Id | Requirement |
|---|---|
| R1 | Search and top-rated results: the skeleton stays until the data **and** the posters of the first 8 rows (the ones on screen) are loaded. |
| R2 | Detail: the skeleton stays until the data **and** the large poster are loaded. |
| R3 | The wait for images is capped at 3 s, then the screen shows; missing images keep loading with their placeholder. A failed image counts as done. |
| R4 | The 150 ms rule covers data and images together: if both arrive in under 150 ms, no skeleton. |
| R5 | Preloading belongs to the same load: a newer query, a Retry or leaving the screen cancels the wait. Failures (no data) do not preload. |
| R6 | Images are loaded through the app's single image loader (shared OkHttp client), so the screen then draws them from cache. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** several URLs **WHEN** preloading **THEN** in parallel, duplicates once, at most 3 s, empty list at once | `PreloadImagesTest` |
| A2 | **GIVEN** results with posters **WHEN** they arrive **THEN** Loading until the first 8 posters are preloaded, then Success | `SearchViewModelTest` |
| A3 | **GIVEN** a show **WHEN** loaded **THEN** Loading until its large poster is preloaded | `DetailViewModelTest` |
| A4 | **GIVEN** fast data and images **WHEN** loading **THEN** no skeleton; **GIVEN** a failure **THEN** no preload | ViewModel tests |
| A4b | **GIVEN** slow posters **WHEN** a newer query or a Retry arrives **THEN** the wait is cancelled and only the newer result shows (R5) | `SearchViewModelTest`, `DetailViewModelTest` |
| A4c | **GIVEN** a huge poster and a missing one **WHEN** preloaded by the app **THEN** cached at a reduced size, the failure does not block (R3, R6) | `CoilImagePreloaderTest` |
| A4d | **GIVEN** a poster already in memory **WHEN** first drawn **THEN** no placeholder over it (R6) | `ScoutAsyncImageTest` |
| A5 | **GIVEN** the phone **WHEN** searching and opening a detail **THEN** the screen appears complete, with no poster popping in | device check |

## Decisions
docs/architecture/decisions.md: "Skeleton until images".
