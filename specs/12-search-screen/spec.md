# Spec — ISSUE-12 Search screen

> Superseded by #60, #103, #130: a blank query shows the highly rated list, not Idle (#60); English only (#103); the pipeline is `followField` and `SearchLoadPlanner` (#130).

| | |
|---|---|
| Issue | [#12](https://github.com/alvarorevilla/showscout/issues/12) |
| Milestone | v0.5.0 |
| Status | Approved |

## Context
The statement's search requirements: a text field, a results list, and **cancellation of a previous ongoing
search**. A slow earlier response must never overwrite a newer one.

## Scope
`:feature:shows:presentation` (package `presentation.search`):
- `SearchState` / `SearchContent` (Idle, TooShort, Loading, Empty, Error, Success), `SearchEvent`, `SearchEffect`.
- `SearchViewModel` on `BaseMviViewModel`: `merge(debounce(350), submitted) → trim → distinctUntilChanged →
  combine(retry) → flatMapLatest`; Loading only after 150 ms; query in `SavedStateHandle`; 100-character cap;
  automatic retry of a network error when back online; `ShowClicked` → `NavigateToDetail` effect.
- `ShowUiModel` + `Show.toUiModel()` (subtitle "2012 · Drama, Comedy", missing parts omitted).
- `SearchRoute` / `SearchScreen`; `ShowRow` and `ShowRowSkeleton` in the same file, sharing size constants.
- TVMaze credit as a link in the Idle footer (owner decision); a link no app can open shows a snackbar.
- English and Spanish strings; `SearchTestTags`.

`:core:designsystem` (features may not use Material directly): `ScoutText`, `ScoutIcon`, `ScoutTextButton`,
`ScoutScaffold` with `ScoutSnackbarState`, and `ScoutTheme.typography` / `ScoutTheme.colors` for text styles and
colors. Each with tests and light/dark screenshots.

`:app`: temporarily hosts `SearchRoute` as the start screen until navigation (#14) wires the detail.

## Out of scope
Detail screen (#13), navigation and back stack (#14), E2E (#15).

## Requirements
| Id | Requirement |
|---|---|
| R1 | Typing updates the field at once; the search runs 350 ms after the last keystroke, only for the last query. |
| R2 | A newer query cancels the ongoing search; its result is never shown. |
| R3 | Blank → Idle; 1 character → TooShort; empty result → Empty; failure → Error (message + recovery); results → Success. |
| R4 | Loading is shown only if the answer takes more than 150 ms. |
| R5 | Keyboard Search searches at once (no debounce) and is not searched again when the debounce fires. |
| R6 | Retry re-runs the same query; repeated Retry runs only the last attempt. A network error retries by itself when the device is back online. |
| R7 | The query survives process death (`SavedStateHandle`) and is searched again; it is capped at 100 characters. |
| R8 | Tapping a row emits `NavigateToDetail(id)` once. |
| R9 | Idle shows the hint and the TVMaze credit link; a link that cannot be opened shows a message, never a crash. |
| R10 | Rows are one accessible node; the loading skeleton is one "Loading results" node shaped like the rows. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** fast typing **WHEN** the debounce elapses **THEN** only the last query is searched | `SearchViewModelTest` |
| A2 | **GIVEN** a slow search **WHEN** a newer query arrives **THEN** only the newer results are shown | same |
| A3 | **GIVEN** each outcome **THEN** Idle / TooShort / Empty / Error / Success | same |
| A4 | **GIVEN** an answer in 100 ms **THEN** no Loading; in 1 s **THEN** Loading then Success | same |
| A5 | **GIVEN** a typed query **WHEN** keyboard Search **THEN** searched at once, and only once | same |
| A6 | **GIVEN** a failure **WHEN** Retry (twice) **THEN** the same query again, last attempt wins; **GIVEN** offline error **WHEN** back online **THEN** retried | same |
| A7 | **GIVEN** a saved query **WHEN** the ViewModel is recreated **THEN** it is shown and searched; 101 chars → 100 | same |
| A8 | **GIVEN** a click **THEN** one `NavigateToDetail` effect | same |
| A9 | **GIVEN** a show with/without year or genres **THEN** the subtitle omits missing parts | `ShowUiModelTest` |
| A10 | **GIVEN** each state **WHEN** rendered light and dark **THEN** it matches its reference | `SearchScreenScreenshotTest` |
| A11 | **GIVEN** the screen **WHEN** typing / tapping a row / Retry / the credit **THEN** the matching event | `SearchScreenTest` |
| A12 | **GIVEN** the phone **THEN** searching works end to end, including offline and rotation | `device-check` |
