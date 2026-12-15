# Spec — ISSUE-70 Clean code audit follow-ups

> Superseded by #129, #131: the search limits live in `SearchQuery` (#129); `SettingsActions` is `ThemeSwitch` behind `ThemeSettings` (#131).

| | |
|---|---|
| Issue | [#70](https://github.com/alvarorevilla/showscout/issues/70) |
| Milestone | v0.6.0 |
| Status | Approved |

## Context
An independent clean code and architecture audit of the whole repository (after #64) found no blockers (layers, ports and adapters, cancellation and pure reducers hold). It did find duplicated rules, an undocumented exception to "errors are values", stale comments and some inconsistencies. Owner decisions are below.

## Out of scope
New features.

## Requirements
| Id | Requirement |
|---|---|
| R1 | The "stored theme, else the system's" rule is written once: the activity works out `darkTheme`, and `SettingsActions` takes `darkTheme: Boolean` and a `modifier`, not the domain `AppSettings`. |
| R2 | Preference read/write failures are logged with `Logger`. A decision records why they are not `Outcome` values: the user cannot fix them, and the app keeps the system or session theme (owner decision). |
| R3 | The auto-retry-when-online check exists once (a shared helper), not copied in both ViewModels. |
| R4 | Search limits live together in the domain: `MAX_QUERY_LENGTH` and the emoji-safe `cap` move next to `MIN_QUERY_LENGTH` in `SearchShowsUseCase`. The design system's `ScoutSearchField` becomes generic (no cap); the ViewModel, the source of truth of the query, caps it (owner decision). |
| R5 | Shared test doubles use one pattern: a `:testing` module per feature, as Now in Android does. `:feature:shows:testing` stays; `FakeSettingsRepository` moves from the settings domain's `testFixtures` to a new `:feature:settings:testing` (17 → 18 modules) (owner decision). |
| R6 | The theme toggle carries the target theme: the inversion is written once, and the use case stores what it receives. |
| R7 | Clean-ups: no stale comments (the removed language switch, "both caches" in `CacheTtl`, "placeholder screen" in `MainActivityTest`, "14 modules" in the decisions); `ToggleUseCasesTest` renamed; `@Singleton` only where there is state; `localizedLanguage` remembered; a `modifier` parameter on `DetailsSection`, `Links` and `Section`; no nested `launch` in `SettingsViewModel`; `ShowRemoteDataSource` internal. |
| R8 | Behaviour unchanged: all tests, screenshots and the E2E stay green. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a stored or system theme **WHEN** the screen shows **THEN** the switch, the window and the theme agree | existing tests and E2E |
| A2 | **GIVEN** an unreadable or unwritable preferences file **WHEN** read or written **THEN** a log entry and the system or session theme | `DataStoreThemeSourceTest` |
| A3 | **GIVEN** an error with `RetryWhenOnline` **WHEN** back online **THEN** a single helper decides the retry | ViewModel tests |
| A4 | **GIVEN** 101 characters or an emoji at the limit **WHEN** typed **THEN** capped by the domain rule, the field showing the capped text | `SearchShowsUseCaseTest`, `SearchViewModelTest`, phone (105 typed → 100 shown) |
| A5 | **GIVEN** the full check, screenshots and E2E **WHEN** run **THEN** green | `verify`, E2E on the phone |

## Decisions
docs/architecture/decisions.md: "Preference errors", "Search query limits", "Shared test doubles".
