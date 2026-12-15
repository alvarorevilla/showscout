# Spec — ISSUE-13 Detail screen

> Superseded by #102, #103, #131, #140: a running show reads "Since 2022", any other show without an end date only "2022", never "2022–" (#102); dates, numbers and labels in English on any phone (#103); the effect is `DisplayMessage` (#131); the rating reads "out of 10" (#140).

| | |
|---|---|
| Issue | [#13](https://github.com/alvarorevilla/showscout/issues/13) |
| Milestone | v0.5.0 |
| Status | Approved |

## Context
The statement asks for a detail screen with at least three fields; we show the full set. Only the show id travels to
the screen; it loads its own data (`GET shows/{id}`, cached for 5 minutes), so it also works after process death.

## Scope
`:feature:shows:presentation` (package `presentation.detail`):
- `DetailState` / `DetailContent` (Starting, Loading, Error, Success), `DetailEvent`, `DetailEffect`.
- `DetailViewModel` with **assisted injection** of the id: loads on first observation; Loading only after 150 ms
  (Starting renders nothing before that); Retry cancels a load in flight; network errors retried by themselves when
  back online; `NotFound` → Back; Back → `NavigateBack`; a link no app can open → `ShowMessage`.
- `ShowDetailUiModel` + `Show.toDetailUiModel()`: years ("2012–2017", "2012–", "2012"), genres, IMDb URL; dates,
  days, time and numbers stay raw and are formatted by the UI in the user's language.
- `DetailRoute` / `DetailScreen` (owner decisions): poster beside the header (name, years, rating · network, genres);
  "Summary" in full; "Details" with status, premiere and end dates in the user's language, language, runtime
  (plural), schedule; official site and IMDb links. Missing fields are hidden. `DetailSkeleton` in the same file,
  sharing the header's sizes.
- English and Spanish strings; `DetailTestTags`.

`:core:designsystem`: `ScoutRating` (star + value in the user's language + "Rating 8.0" label), used by the search
row and the detail. Owner rule: **a component used in two places moves to the design system**.

`:app`: a temporary host (search ↔ detail with the system Back) so the screen can be checked on the phone, replaced
by Navigation 3 in #14.

## Out of scope
Navigation 3, back stack and double-tap protection (#14). E2E (#15).

## Requirements
| Id | Requirement |
|---|---|
| R1 | On first observation the show is loaded; Success shows every available field and hides the missing ones. |
| R2 | Loading (skeleton) only if the answer takes more than 150 ms; before that nothing flashes. |
| R3 | Failure → Error with message and recovery; Retry loads again and cancels a load in flight. |
| R4 | `NotFound` offers Back (no Retry); a network error retries by itself when back online. |
| R5 | Back (top bar or the error's Back) emits `NavigateBack` once. |
| R6 | Official site and IMDb open in the browser; if no app can open them, a snackbar, never a crash. |
| R7 | Dates, schedule days and time, runtime and rating follow the user's language; so do genres, status and language (owner decision, found reviewing Spanish), unknown values as received. |
| R9 | At 200 % font no word is broken: detail rows stack label over value from 1.5×. |
| R8 | The title is a heading; section titles are headings; the skeleton is one "Loading show" node. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** an id **WHEN** observed **THEN** it loads and shows Success | `DetailViewModelTest` |
| A2 | **GIVEN** an answer in 100 ms **THEN** never Loading; in 1 s **THEN** Starting, then Loading after 150 ms, then Success | same |
| A3 | **GIVEN** a failure **WHEN** Retry **THEN** loads again; **GIVEN** a slow retry **WHEN** Retry again **THEN** the last wins | same |
| A4 | **GIVEN** `NotFound` **THEN** Error with GoBack; **GIVEN** a network error **WHEN** back online **THEN** reloaded; a server error is not | same |
| A5 | **GIVEN** Back **THEN** one `NavigateBack`; **GIVEN** a failed link **THEN** one `ShowMessage` | same |
| A6 | **GIVEN** shows with and without end date, premiere, genres, IMDb **THEN** years, genres and URL as specified | `ShowDetailUiModelTest` |
| A7 | **GIVEN** the screen **WHEN** tapping back, Retry, Back of NotFound, the links (working and failing) **THEN** the matching event / URL | `DetailScreenTest` |
| A8 | **GIVEN** Spanish **THEN** dates, schedule, rating, genres, status and language in Spanish; **GIVEN** English **THEN** in English | `DetailScreenTest`, `SearchScreenTest` |
| A12 | **GIVEN** 200 % font **WHEN** the full show renders **THEN** labels above values, no broken word | `DetailScreenScreenshotTest` |
| A9 | **GIVEN** each state (Loading, Error, NotFound, full show, minimal show) **WHEN** rendered light and dark **THEN** it matches its reference | `DetailScreenScreenshotTest` |
| A10 | **GIVEN** a rating **THEN** `ScoutRating` shows it in the user's language with its label, in search and detail | `ScoutRatingTest` |
| A11 | **GIVEN** the phone **THEN** search → detail → back works with real data, offline, rotation, process death | `device-check` |
