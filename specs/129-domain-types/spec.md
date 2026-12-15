# Spec — ISSUE-129 Domain types for status, query, theme and retry

> Superseded by #130, #131: `GetTopRatedShowsUseCase` is `GetHighlyRatedShowsUseCase` (#131); the search ViewModel is rebuilt around `followField` (#130).

| | |
|---|---|
| Issue | [#129](https://github.com/alvarorevilla/showscout/issues/129) |
| Milestone | v1.0.1 |
| Status | Approved |

## Context
Part 1 of 4 of the strict-review follow-up. Five reviews found that business rules live in strings and
primitives, so they spill into presentation: the screen compares TVMaze's raw status with `"Running"`,
the search rules are static helpers that presentation calls about sixteen times while the repository
trusts a comment that the query "arrives normalized", the theme is a tri-state `Boolean?`, the
ViewModels read the retry rule back out of the UI model, the IMDb URL is built far from the id it is
validated with, and `Outcome` branches are written by hand. This task moves each rule into a domain
type, with no visible change.

## Scope
- `ShowStatus` (domain) parsed in `ShowMapper`; `Show.isRunning`; presentation maps the type to texts.
- `SearchQuery` (domain value type) with `parse` → `Blank` / `TooShort` / `Valid(query)`; the use case
  and the repository port take it; presentation call sites updated mechanically.
- `ThemeMode { System, Light, Dark }` with `isDark(systemDark)`; `SetThemeModeUseCase`; DataStore reads
  and writes the existing boolean key.
- `DataError.isConnectivity`; the ViewModels decide the automatic retry from the `DataError` the state
  holds; `ErrorUi` only renders.
- `Show.imdbUrl` built by the mapper next to the id validation.
- `Outcome.map` and `Outcome.onSuccess`, used by `GetTopRatedShowsUseCase`, `BaseRepository` and both
  ViewModels.
- Docs: decisions, layer docs, templates and CLAUDE.md.

## Out of scope
- Renaming `RateLimited` / `Server(code)`; a `ShowId` wrapper (rejected in the issue).
- Any visible change: texts, screenshots and the theme switch's UX stay the same.
- Rebuilding the search ViewModel (#130), visibility and naming cleanup (#131), build flags (#132).

## Requirements
| Id | Requirement |
|---|---|
| R1 | `Show.status` is a domain `ShowStatus` (`Running`, `Ended`, `ToBeDetermined`, `InDevelopment`, `Other(raw)`) built by `ShowMapper`; "Since YYYY" is decided by `Show.isRunning`; presentation never compares raw TVMaze strings and shows the same texts as before. |
| R2 | `SearchQuery` is a value type with a private constructor; `SearchQuery.parse` is the one place for normalization (trim, single spaces), the 100-char cap (emoji-safe, never ending in a space) and the 2-char minimum, returning `Blank`, `TooShort` or `Valid`. `SearchShowsUseCase` and `ShowRepository.search` take a `SearchQuery`; presentation uses its constants and functions. |
| R3 | `AppSettings.themeMode: ThemeMode { System, Light, Dark }` with `ThemeMode.isDark(systemDark)`; `SetThemeModeUseCase` takes a `ThemeMode`; the stored boolean key keeps its meaning (absent → System, `true` → Dark, `false` → Light). |
| R4 | `DataError.isConnectivity` (true only for `Network`) decides the automatic retry when back online; the ViewModels read it from the `DataError` in their state; `ErrorUi` has no retry rule. |
| R5 | `ShowMapper` builds `Show.imdbUrl` from a validated id; presentation only displays it. |
| R6 | `Outcome.map` and `Outcome.onSuccess` replace the hand-written branches in `GetTopRatedShowsUseCase`, `BaseRepository`, `SearchViewModel` and `DetailViewModel`. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** TVMaze statuses **WHEN** mapped **THEN** each known one is its `ShowStatus`, an unknown one is `Other(raw)` and a blank one `null` (R1) | `ShowMapperTest` "GIVEN each TVMaze status WHEN mapped THEN its ShowStatus" |
| A2 | **GIVEN** a show **WHEN** its status is `Running` **THEN** `isRunning` is true, and false for any other status or none (R1) | `ShowTest` |
| A3 | **GIVEN** each status **WHEN** shown in the detail **THEN** the text is as before ("Running", "Ended", "To be determined", "In development", any other as received) (R1) | `DetailScreenTest`, `ShowDetailUiModelTest`, screenshots unchanged |
| A4 | **GIVEN** an empty, blank, one-character or valid text **WHEN** parsed **THEN** `Blank`, `TooShort` or `Valid` with the normalized, capped query (R2) | `SearchQueryTest` |
| A5 | **GIVEN** a `SearchQuery` **WHEN** searched **THEN** the repository receives it unchanged; failures and cancellation propagate (R2) | `SearchShowsUseCaseTest` |
| A6 | **GIVEN** each `ThemeMode` **WHEN** `isDark` is asked **THEN** System follows the system, Light is never dark, Dark always (R3) | `ThemeModeTest`, `AppSettingsTest` |
| A7 | **GIVEN** stored data from the previous version (absent, `true`, `false`) **WHEN** read **THEN** System, Dark, Light; **WHEN** a mode is written **THEN** the same key holds the same value (System removes it) (R3) | `DataStoreThemeSourceTest` |
| A8 | **GIVEN** each `DataError` **WHEN** asked whether it waits for the network **THEN** only `Network` does (R4) | `DataErrorTest`, `ErrorUiTest` |
| A9 | **GIVEN** a network error on screen **WHEN** back online **THEN** the search and the detail retry once, as before (R4) | `SearchViewModelTest`, `DetailViewModelTest` (existing retry tests) |
| A10 | **GIVEN** a valid IMDb id **WHEN** mapped **THEN** `imdbUrl` is its title URL; an invalid id or scheme gives `null` (R5) | `ShowMapperTest` |
| A11 | **GIVEN** a success or a failure **WHEN** `map` or `onSuccess` is applied **THEN** only a success is transformed or acted on (R6) | `OutcomeTest` |
| A12 | Everything else: no behaviour or visible change | `./gradlew spotlessCheck detekt testDebugUnitTest -Proborazzi.test.verify=true koverVerify koverHtmlReport compileDebugAndroidTestKotlin` |

## Decisions
- [Show status](../../docs/architecture/decisions.md) (new; "Years of a running show" and "TVMaze values in the UI" updated).
- [Search query type](../../docs/architecture/decisions.md) (new; "Minimum query length" and "Search query limits" updated).
- [Theme mode](../../docs/architecture/decisions.md) (new; "Theme switch" and "Preference errors" updated).
- [Outcome combinators](../../docs/architecture/decisions.md) (new).
- [Retry when online](../../docs/architecture/decisions.md) (new).
- [Link validation](../../docs/architecture/decisions.md) (updated: the mapper builds the IMDb URL).
- [Unused API](../../docs/architecture/decisions.md) (updated: `Outcome.map` is used again).
