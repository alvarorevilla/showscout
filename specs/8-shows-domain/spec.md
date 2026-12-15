# Spec — ISSUE-8 Shows domain

> Superseded by #129: `SearchQuery` owns normalization and the length rules; the use case and the port take a `SearchQuery`.

| | |
|---|---|
| Issue | [#8](https://github.com/alvarorevilla/showscout/issues/8) |
| Milestone | v0.4.0 |
| Status | Approved |

## Context
The business layer of the shows feature: the `Show` entity, the `ShowRepository` port and the use cases, plus the
shared test doubles used by domain and presentation tests. Domain knows no infrastructure: data implements the port.

## Scope
`:feature:shows:domain`:
- `model`: `Show` and `Schedule`; dates and times typed with `java.time` (owner decision): `premiered`/`ended` as
  `LocalDate`, `Schedule(days: List<DayOfWeek>, time: LocalTime?)`.
- `repository`: `ShowRepository` with `search(query)` and `getById(id)`.
- `error`: `typealias ShowOutcome<T> = Outcome<T, DataError>`.
- `usecase`: `SearchShowsUseCase` (queries shorter than 2 characters after trimming are not searched),
  `GetShowUseCase`.

`:feature:shows:testing`: `FakeShowRepository` and `aShow(...)` fixtures.

## Out of scope
Mapping from the API (#9), caches and the repository implementation (#10).

## Requirements
| Id | Requirement |
|---|---|
| R1 | `SearchShowsUseCase` trims the query; under 2 characters it returns `Success(emptyList())` without calling the repository. |
| R2 | A valid query reaches `repository.search` exactly once, trimmed; its `Outcome` is returned unchanged (success or failure). |
| R3 | `GetShowUseCase` delegates to `repository.getById` and returns its `Outcome` unchanged. |
| R4 | Use cases never catch (cancellation propagates; Konsist `UseCaseRulesTest` forbids `runCatching`/`catch`); domain imports nothing from data, presentation or Android (Konsist). |
| R5 | `FakeShowRepository` records every call, returns configurable results (global and per query) and supports virtual delays. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** the repository returns shows **WHEN** searching **THEN** they are returned | `SearchShowsUseCaseTest` (fake) |
| A2 | **GIVEN** an empty, blank or 1-character query **THEN** empty success and the repository is not called | `SearchShowsUseCaseTest` (fake) |
| A3 | **GIVEN** a repository failure **WHEN** searching **THEN** the same failure is returned | `SearchShowsUseCaseTest` (fake) |
| A4 | **GIVEN** a padded valid query **WHEN** invoked **THEN** `repository.search` is called exactly once with the trimmed query | `SearchShowsUseCaseTest` (**MockK**: the statement's "domain tests with mocked repositories") |
| A5 | **GIVEN** an id **WHEN** `GetShowUseCase` runs **THEN** the repository is asked for that id and its success or failure is returned | `GetShowUseCaseTest` |
| A6 | **GIVEN** the phone **THEN** the app still launches with no crash | `device-check` |
| A7 | **GIVEN** the search is cancelled **WHEN** the use case runs **THEN** the cancellation propagates | `SearchShowsUseCaseTest`; Konsist `UseCaseRulesTest`; a `runCatching` mutation fails both |
| A8 | **GIVEN** generic and non-generic parents **WHEN** the rules match parent names **THEN** both match; an unrelated class does not | `HelperRulesTest` |
