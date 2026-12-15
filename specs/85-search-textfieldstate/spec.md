# Spec — ISSUE-85 Search query as TextFieldState

> Superseded by #129, #130: the cap reads `SearchQuery.MAX_LENGTH` (#129); `followField` follows every committed write, Search included (#130).

| | |
|---|---|
| Issue | [#85](https://github.com/alvarorevilla/showscout/issues/85) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
Google's text-field guidance: do not drive a text field from a reactive stream such as a `StateFlow`; the round trip
through a coroutine can lose characters or move the cursor. Use the state-based `TextFieldState`. Today the query goes
ViewModel → `StateFlow` → `collectAsStateWithLifecycle` → `OutlinedTextField(value)`. Owner decision: migrate.

## Scope
- `SearchViewModel` owns a `TextFieldState`; the field edits it directly; the pipeline reads it with `snapshotFlow`.
- The text is persisted in `SavedStateHandle` under the same key (no experimental `saveable` API, no new dependency).
- The 100-character cap (emoji-safe, `SearchShowsUseCase.cap`) is an `InputTransformation`, applied while typing.
- `ScoutSearchField` takes a `TextFieldState` and an optional `InputTransformation`.
- Keyboard Search first syncs the current text, so it always searches what the field shows.

## Out of scope
- Other fields (there are none).

## Requirements
| Id | Requirement |
|---|---|
| R1 | The search text is a `TextFieldState` owned by the ViewModel; the UI never sends the text as an event. |
| R2 | The text survives process death (`SavedStateHandle`). |
| R3 | Typing beyond 100 characters keeps 100; an emoji across the limit is dropped whole. |
| R4 | Behaviour of #84 unchanged: cancellation at the keystroke, strict content, debounce, Search, Retry. |
| R5 | `ScoutSearchField` keeps clear, keyboard Search and placeholder. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** the field **WHEN** text is typed **THEN** the pipeline sees it (debounced search) | `SearchViewModelTest`, `SearchCancellationTest` |
| A2 | **GIVEN** typed text **WHEN** the ViewModel is recreated from saved state **THEN** the text is back and searched once | `SearchViewModelTest` |
| A3 | **GIVEN** the search screen **WHEN** 101 characters or an emoji across the limit are typed **THEN** 100 kept, emoji whole | `SearchScreenTest` |
| A4 | **GIVEN** text **WHEN** the clear button is tapped **THEN** the field is empty | `ScoutSearchFieldTest` |
| A5 | **GIVEN** typed text **WHEN** keyboard Search right after typing **THEN** that text is searched at once | `SearchCancellationTest` |

## Decisions
[Search field state](../../docs/architecture/decisions.md) (owner decision).
