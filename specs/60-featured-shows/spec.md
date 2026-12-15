# Spec — ISSUE-60 Top-rated shows on the start screen

> Superseded by #117, #131: the heading reads "Highly rated" (#117); the code says `HighlyRated` and `GetHighlyRatedShowsUseCase` (#131). Page 0 of the index holds up to 250 shows (its count changes as TVMaze adds shows), not a fixed 240.

| | |
|---|---|
| Issue | [#60](https://github.com/alvarorevilla/showscout/issues/60) |
| Milestone | v0.6.0 |
| Status | Approved |

## Context
On first launch the app showed only a hint. The owner wants shows on screen from the start, so the user understands
at once what the app does. TVMaze has no popularity or alphabetical listing; the closest is its index,
`GET /shows?page=0`: 240 shows ordered by id, same shape as the detail (Breaking Bad, Game of Thrones, The Wire…).

## Scope (owner decisions)
- Empty query → the **top-rated shows**: page 0 of the index sorted by rating. Shown whenever the field is empty
  (first launch, cleared field, restored empty query), not only the first time.
- Domain: `GetTopRatedShowsUseCase` (the ranking is a business rule). Data: `TvMazeApi.getShowIndex(page)`,
  `ShowRemoteDataSource.getIndex(page)`, `ShowRepository.getIndex()` cache-first with its own
  `ShowIndexCacheDataSource` (same `CACHE_TTL`).
- Presentation: `SearchContent.Idle` becomes `SearchContent.TopRated(shows)`; empty-query loads go through the same
  cancellable pipeline as searches. A "Top rated" heading above the list, the TVMaze credit at its end. If no show
  has a rating, the old hint and credit are shown.

## Out of scope
More pages of the index (infinite scroll), today's schedule, filters.

## Requirements
| Id | Requirement |
|---|---|
| R1 | Top rated = page 0 of the index, rating descending (ties keep the index order), shows without a rating left out, at most 50. |
| R2 | With an empty query the screen shows a "Top rated" heading, the rows and, at the end, the TVMaze credit. |
| R3 | The index is cache-first with `CACHE_TTL`: within it, a second load makes no request; failures are not cached. |
| R4 | The first state of an empty query is Loading (first launch has no cache); the list loads at once, with no debounce. Later loads show the skeleton only after 150 ms. |
| R5 | A failed load shows the error with Retry; it is retried automatically when back online. |
| R6 | The load is cancellable: typing a query cancels it, and clearing the field cancels the search. |
| R7 | One character still shows "type at least 2 characters"; searches with 2+ characters are unchanged. |
| R8 | A tap on a top-rated row opens its detail. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** the index **WHEN** the use case runs **THEN** sorted by rating, ties in index order, unrated out, at most 50; failures untouched | `GetTopRatedShowsUseCaseTest` |
| A2 | **GIVEN** the real page 0 **WHEN** loading the index **THEN** its shows and the request `/shows?page=0` | `ShowRemoteDataSourceImplTest` |
| A3 | **GIVEN** a cached index **WHEN** loading it again before the TTL **THEN** no request; after the TTL or a failure, a new one | `ShowRepositoryImplTest` |
| A4 | **GIVEN** first launch **WHEN** the ViewModel starts **THEN** Loading, then TopRated without waiting for the debounce | `SearchViewModelTest` |
| A5 | **GIVEN** search results **WHEN** the field is cleared **THEN** TopRated again | `SearchViewModelTest` |
| A6 | **GIVEN** a failed load **WHEN** Retry or back online **THEN** loaded again | `SearchViewModelTest` |
| A7 | **GIVEN** a slow load **WHEN** a query is typed **THEN** the load is cancelled and only search results show; **GIVEN** a slow search **WHEN** the field is cleared **THEN** only the top-rated list shows | `SearchViewModelTest` |
| A7b | **GIVEN** the field cleared **WHEN** the list loads fast / slowly **THEN** no skeleton / skeleton after 150 ms | `SearchViewModelTest` |
| A8 | **GIVEN** TopRated **WHEN** rendered **THEN** heading, rows, credit; a tap opens the detail; an empty list shows the hint | `SearchScreenTest`, `SearchScreenScreenshotTest` |
| A9 | **GIVEN** the app on the phone **WHEN** launched **THEN** the top-rated list from the (mock) index, then search and detail as before | `SearchToDetailTest` (E2E), device check |

## Decisions
docs/architecture/decisions.md: "Start screen".
