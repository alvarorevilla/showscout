# Spec — ISSUE-67 Show name in the detail top bar from the first frame

> Superseded by #131: the known name is `knownName`, not `title`: `DetailRoute(showId, knownName, onBack)` and `DetailScreen(knownName, …)`.

| | |
|---|---|
| Issue | [#67](https://github.com/alvarorevilla/showscout/issues/67) |
| Milestone | v0.6.0 |
| Status | Approved |

## Context
While the detail loads, its top bar is empty until the data arrives. The show's name is already known when the row is
tapped, so the owner wants it in the top bar from the first frame, so the loading screen is not so empty.

## Scope
- The tap carries the name: `SearchEvent.ShowClicked(showId, name)` → `SearchEffect.NavigateToDetail(showId, name)` →
  `navigateToDetail(showId, name)` → `DetailKey(showId, name)`.
- `DetailRoute(showId, title, onBack)` and `DetailScreen(title, …)`: the top bar shows the loaded show's name when there
  is one, else `title` (Starting, Loading, Error).
- The key is `@Serializable`: the name survives process death with the back stack.

## Out of scope
Other skeleton changes.

## Requirements
| Id | Requirement |
|---|---|
| R1 | The detail's top bar shows the show's name from the first frame, during Starting and Loading, and also on an error. |
| R2 | The name travels with the navigation key (`DetailKey(showId, name)`), so it also survives process death; the loaded detail's name replaces it. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a row tapped **WHEN** handled **THEN** `NavigateToDetail(id, name)` and the back stack gets `DetailKey(id, name)` | `SearchScreenTest`, `SearchViewModelTest`, `ShowsNavigationTest` |
| A2 | **GIVEN** the detail loading or failed **WHEN** rendered **THEN** the name is in the top bar; **GIVEN** loaded **THEN** the loaded name | `DetailScreenTest`, screenshots |
| A3 | **GIVEN** the back stack restored after process death **WHEN** the detail shows **THEN** the name is still there | `BackStackRestorationTest` |
| A4 | **GIVEN** the phone **WHEN** a row is tapped **THEN** the name is in the top bar over the skeleton | device check, E2E |
