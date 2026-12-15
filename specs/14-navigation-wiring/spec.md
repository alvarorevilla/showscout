# Spec — ISSUE-14 Navigation and wiring

> Superseded by #64, #67: the name travels too, `DetailKey(showId, name)` and `navigateToDetail(showId, name)` (#67); `showsEntries` also takes `searchActions` for the theme switch (#64).

| | |
|---|---|
| Issue | [#14](https://github.com/alvarorevilla/showscout/issues/14) |
| Milestone | v0.5.0 |
| Status | Approved |

## Context
Connects the screens into the running app with Navigation 3, replacing the temporary host of #13. Already done in
earlier tasks: the `Logger` binding (#10), `ACCESS_NETWORK_STATE` (#7) and Coil on the app's `OkHttpClient` (#11).

## Scope
`:feature:shows:presentation` (package `presentation.navigation`):
- `SearchKey` and `DetailKey(showId)`: `@Serializable` `NavKey`s owned by the feature; only the id travels.
- `showsEntries(backStack)`: the feature's entries; `navigateToDetail(showId)` pushes a detail **only from search**,
  so a double tap (or two rows tapped quickly) opens exactly one detail; `navigateBack()` pops **only a detail**, so
  two quick backs never empty the stack (found in review).

`:app`: `NavDisplay` over `rememberNavBackStack(SearchKey)` with the saveable-state and ViewModel-store entry
decorators (one ViewModel per entry, cleared when the entry leaves the stack). The temporary host and its
`BackHandler` go away; `DetailRoute` loses the per-show ViewModel key it needed there.

Single pane on every device (owner decision); a list-detail layout for large screens is a documented future
improvement.

## Out of scope
E2E (#15).

## Requirements
| Id | Requirement |
|---|---|
| R1 | Tapping a result opens its detail; Back (system or top bar) returns to search with its query and results. |
| R2 | A double tap, or two rows tapped before the transition ends, opens one detail. |
| R3 | Each detail entry has its own ViewModel, cleared when the entry is popped. |
| R4 | The back stack survives rotation and process death (keys are serializable). |
| R5 | The feature owns its keys and entries; `:app` only hosts them. |
| R6 | Two quick backs from a detail (top bar twice, or after the system back) return to search and never empty the stack. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** search on top **WHEN** `navigateToDetail` twice (same or different id) **THEN** exactly one `DetailKey` is pushed | `ShowsNavigationTest` |
| A2 | **GIVEN** a detail on top **WHEN** `navigateToDetail` **THEN** nothing is pushed | same |
| A3 | **GIVEN** search and two details **WHEN** `rememberNavBackStack`'s state is saved and restored **THEN** the same stack | `BackStackRestorationTest` |
| A6 | **GIVEN** a detail on top **WHEN** `navigateBack` twice **THEN** search remains | `ShowsNavigationTest` |
| A7 | **GIVEN** a detail **WHEN** the host's system Back runs twice **THEN** search remains (found on the phone: it crashed) | `BackStackTest` + device check |
| A4 | **GIVEN** the app **WHEN** started **THEN** the search screen is shown | `MainActivityTest` |
| A5 | **GIVEN** the phone **WHEN** search → detail → back, fast double tap, rotation, process death on the detail **THEN** one detail, state kept, no crash | `device-check` |
