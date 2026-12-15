# Spec — ISSUE-86 Presentation polish (effects, edge-to-edge, a11y, consistency)

> Superseded by #103, #131: English only, so the click label has no Spanish (#103); the event is `RetryClicked`, and the automatic retry calls the ViewModel's own `retry()`, not `onEvent(Retry)` (#131).

| | |
|---|---|
| Issue | [#86](https://github.com/alvarorevilla/showscout/issues/86) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
Audit before v1.0.0 against Google's UI-layer, edge-to-edge, lists and accessibility guidance. `ObserveEffects`
collects effects one after another with a suspending handler, and the routes show the snackbar inside it: a
navigation queued after a message waited about 4 s. The docs said `WhileSubscribed(5000)` stops the screen's work,
but the reconnect watcher ran in `viewModelScope` and could retry with nobody watching. Search and detail fed their
results back in two different ways. The lists stopped above the navigation bar instead of scrolling under it, rows
had no click label, air times ignored the phone's 12/24 h setting, and `:core:ui` used Material directly.

## Scope
- `ObserveEffects` takes a non-suspending handler; the routes show the snackbar in their own coroutine.
- `BaseMviViewModel.whileObserved()`: work collected inside the `state` upstream, so it runs only while the state is
  observed (stops 5 s after the last observer leaves, restarts with the next one). Search and detail run the
  reconnect watcher there.
- `DetailViewModel` applies its results with `dispatch`; both screens recover from a reconnection with
  `onEvent(Retry)`.
- Edge-to-edge lists: the scaffold's bottom inset becomes `contentPadding` of the search list and bottom padding of
  the detail's scrolling content; non-scrolling states (hint, empty, error) keep it as padding.
- `contentType` on the search list items; rows get an `onClickLabel` ("open details" / "abrir detalle"); the air
  time follows the phone's 12/24 h setting.
- `:core:ui` uses `ScoutText` / `ScoutIcon` / `ScoutTheme`; `ScoutButton` uses `ScoutText` and `ScoutTheme`;
  `IdleContent` / `search_idle_hint` renamed after what they show (no rated shows); `ScoutAsyncImage` collects the
  painter state with `collectAsStateWithLifecycle` (`lifecycle-runtime-compose`, already in the catalog).

## Out of scope
- Loads already started (a search, a detail load, the field's `snapshotFlow`) keep running in `viewModelScope` when
  nobody observes: they finish or are cancelled by a newer load or by `onCleared`.

## Requirements
| Id | Requirement |
|---|---|
| R1 | A snackbar never delays navigation effects: the effect handler cannot suspend; the snackbar runs in its own coroutine. `ObserveEffects` keeps STARTED, `Main.immediate`, delivered once. |
| R2 | The reconnect watcher runs only while the state is observed; no automatic retry request is made with no observer. The docs state what `WhileSubscribed` stops and what it does not. |
| R3 | Search and detail apply internal results with `dispatch` and recover from a reconnection with `onEvent(Retry)`. Behaviour unchanged. |
| R4 | The search list and the detail content draw behind the navigation bar; the bottom inset is content padding, so the last item clears the bar. Top bar and keyboard handling unchanged. |
| R5 | Search list items declare `contentType`; a row has the click label "open details" (English and Spanish); the detail air time follows the 12/24 h setting. |
| R6 | `:core:ui` and `ScoutButton` use `ScoutText` / `ScoutIcon` / `ScoutTheme`; `IdleContent` and its string are named after the no-rated-shows state; no `collectAsState` remains. Screenshots unchanged by this requirement. |
| R7 | Coming back to a screen whose error waits for the network, when the connection returned while away: one retry at once (owner decision after review). Not on the first observation. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a message effect then a navigation effect **WHEN** delivered **THEN** navigation happens at once, the snackbar still shows | `SearchScreenTest`, `DetailScreenTest` "GIVEN a message effect then a navigation effect…" |
| A2 | **GIVEN** a network error and no observer **WHEN** the connection returns **THEN** no request | `SearchViewModelTest`, `DetailViewModelTest` "GIVEN a network error and no observer…" |
| A3 | **GIVEN** observed work **WHEN** unobserved for over 5 s **THEN** it stops until the next collector | `BaseMviViewModelTest` |
| A4 | **GIVEN** a network error **WHEN** back online **THEN** the detail reloads through Retry (unchanged behaviour) | `DetailViewModelTest` "GIVEN a network error WHEN back online…" |
| A5 | **GIVEN** a navigation bar **WHEN** the search list or the detail is scrolled to the end **THEN** content scrolls under the bar and the last item clears it; with the keyboard open the error's Retry stays above it | Device check (gesture and 3-button navigation, light and dark); screenshot references |
| A6 | **GIVEN** a row **WHEN** read by TalkBack **THEN** its click action is labelled "open details" | `SearchScreenTest` |
| A7 | **GIVEN** 21:00 **WHEN** formatted with 24 h **THEN** "21:00"; with 12 h **THEN** "9:00 PM" style | `DetailFormattingTest` |
| A8 | **GIVEN** no rated shows **WHEN** rendered **THEN** the renamed hint and the credit | `SearchScreenTest` |
| A9 | Every `:core:ui` and design system screenshot unchanged by R6 | `verifyRoborazziDebug` |
| A10 | **GIVEN** a network error and the connection back while nobody observed **WHEN** the screen is observed again **THEN** one retry | `SearchViewModelTest`, `DetailViewModelTest` |

## Decisions
[Effect handler, Observed work, Reconnect path, Edge-to-edge lists, Air time format](../../docs/architecture/decisions.md)
(owner decision for edge-to-edge lists).
