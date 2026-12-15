# Spec — ISSUE-9 Shows remote data

> Superseded by #131: the API and data source methods are `searchShows`, `getShowIndex` and `getShowById`.

| | |
|---|---|
| Issue | [#9](https://github.com/alvarorevilla/showscout/issues/9) |
| Milestone | v0.4.0 |
| Status | Approved |

## Context
Talks to TVMaze and turns its JSON into domain `Show`s. The API is public and outside our control: any field can be
missing, so DTOs trust nothing and the mapper decides, once, what is valid.

## Scope
`:feature:shows:data`:
- `TvMazeApi` (`internal`): `GET search/shows?q=` and `GET shows/{id}`.
- DTOs mirroring the wire format, every field nullable.
- `ShowDto.toDomain(): Show?` — `null` without `id` or with a blank `name`; HTML stripped from `summary` with
  `HtmlCompat` (owner decision); `network` falls back to `webChannel`; `premiered`/`ended` → `LocalDate`,
  `schedule.days` → `DayOfWeek`, `schedule.time` → `LocalTime` (invalid values → `null` / dropped).
- `ShowRemoteDataSource` + `internal` `ShowRemoteDataSourceImpl` over `BaseDataSource.safeCall`; search drops invalid
  items, an invalid detail becomes `DataError.Unknown`.
- `ShowDataModule` (Hilt): `TvMazeApi` from the shared `Retrofit`, remote data source binding.
- JSON fixtures: real TVMaze responses in `src/test/resources/tvmaze`.

## Out of scope
Caches and `ShowRepositoryImpl` (#10). The `Logger` binding the impl needs is not in the graph yet: nothing
requests the impl until the repository is injected, so it must be bound before #12 (owner decides where).

## Requirements
| Id | Requirement |
|---|---|
| R1 | Search calls `search/shows` with the query URL-encoded (`law & order`, emoji) and returns the valid shows. |
| R2 | Invalid items (no id, blank name) are dropped; the rest of the list is kept. |
| R3 | The mapper fills every field of `Show` from a complete DTO, strips HTML and decodes entities, falls back to `webChannel`, and maps empty or invalid values to `null` (empty time, unknown day, malformed date, no image, no rating, no summary). |
| R4 | Detail calls `shows/{id}`; HTTP 404 → `NotFound`, 429 → `RateLimited`; an invalid detail → `Unknown`, never a crash. |
| R5 | `TvMazeApi` and `ShowRemoteDataSourceImpl` are `internal`; the impl extends `BaseDataSource` (Konsist). |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** the real `girls` response **WHEN** searching **THEN** 10 shows mapped, request `GET /search/shows?q=girls` | `ShowRemoteDataSourceImplTest` (MockWebServer) |
| A2 | **GIVEN** `law & order` and an emoji **WHEN** searching **THEN** the query arrives URL-encoded | same |
| A3 | **GIVEN** a list with an item without id and one with a blank name **WHEN** searching **THEN** only the two valid shows | same |
| A4 | **GIVEN** HTTP 429 on search / 404 on detail **THEN** `RateLimited` / `NotFound` | same |
| A5 | **GIVEN** the real detail of show 139 **WHEN** getting it **THEN** the show is returned (every field: `ShowMapperTest`), request `GET /shows/139` | same |
| A6 | **GIVEN** a detail without a name **WHEN** getting it **THEN** `Unknown` | same |
| A7 | **GIVEN** a DTO with HTML entities, no network but a web channel, empty time, an unknown day, a malformed date, no image and no rating **WHEN** mapping **THEN** clean text, web channel, `null`s and the valid day only | `ShowMapperTest` |
| A8 | **GIVEN** the phone **THEN** the app still launches with no crash | `device-check` |
