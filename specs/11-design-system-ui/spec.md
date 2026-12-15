# Spec — ISSUE-11 Design system and core UI

> Superseded by #85, #103: English only, no Spanish strings (#103); `ScoutSearchField` takes a `TextFieldState` and the cap is `SearchQueryCap` in the feature (#85).

| | |
|---|---|
| Issue | [#11](https://github.com/alvarorevilla/showscout/issues/11) |
| Milestone | v0.5.0 |
| Status | Approved |

## Context
The visual foundation shared by every screen. Features build UI only with `Scout*` components and screen states, so
look, accessibility and error handling are defined once.

## Scope
`:core:designsystem` (the only module that uses Material 3 directly):
- `ScoutIcons`: Material Symbols (Outlined) as vector drawables, only the icons the app uses (owner decision).
- `ScoutButton` (48 dp minimum), `ScoutTopAppBar` (title as heading, optional back), `ScoutSearchField` (single
  line, 100-character cap, keyboard Search action that hides the keyboard, clear button), `ScoutAsyncImage` (Coil,
  placeholder / error image, never an empty box), `ScoutSkeleton` (shimmer without an external library).
- Strings (en/es) for the content descriptions it owns.

`:core:ui`:
- `ErrorUi`, `Recovery`, exhaustive `DataError.toErrorUi()`.
- `ScoutEmpty`, `ScoutError` (message in a polite live region; Retry or Back by
  recovery; tells the user a network error retries when the connection returns).
- `ObserveEffects`: collects one-off effects only while STARTED, on `Dispatchers.Main.immediate` (documented
  exception to the dispatchers rule).
- Strings (en/es).

`:app`: Coil's singleton `ImageLoader` uses the app's single `OkHttpClient` (decision "Images").

## Out of scope
Screens (#12, #13), navigation (#14). Loading skeletons: each screen draws its own, next to the real composable it
imitates (`ShowRowSkeleton` beside `ShowRow` in #12, the detail skeleton in #13), from `ScoutSkeleton` blocks
(owner decision: a generic loading list cannot match every screen's layout).

## Requirements
| Id | Requirement |
|---|---|
| R1 | Every `DataError` maps to a message and a recovery: `Network` → retry when online, `NotFound` → back, others → retry. Exhaustive, no `else`. |
| R2 | `ScoutError` shows Retry or Back by recovery, announces the message politely, and says a network error retries by itself. |
| R3 | `ScoutSearchField` never holds more than 100 characters; the keyboard Search action calls `onSearch` and hides the keyboard; the clear button appears only with text and empties it. |
| R4 | Interactive components have 48 dp targets and content descriptions; titles are headings. |
| R5 | `ObserveEffects` delivers each effect once, in order, and does not collect while the lifecycle is below STARTED. |
| R6 | Every `Scout*` component and screen state has a screenshot test in light and dark, and previews in light and dark. |
| R7 | Every user-visible string exists in English and Spanish. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** each `DataError` **WHEN** mapped **THEN** its message and recovery | `ErrorUiTest` |
| A2 | **GIVEN** a network / not-found / server error **WHEN** `ScoutError` renders **THEN** Retry + auto-retry note / Back / Retry, and the callback fires | `ScoutErrorTest` |
| A3 | **GIVEN** 101 characters typed **THEN** the field holds 100 | `ScoutSearchFieldTest` |
| A4 | **GIVEN** text **WHEN** pressing the keyboard Search action **THEN** `onSearch` is called | same |
| A5 | **GIVEN** an empty field **THEN** no clear button; **GIVEN** text **WHEN** clear **THEN** empty | same |
| A6 | **GIVEN** a top bar with back **WHEN** tapped **THEN** `onBack`; its title is a heading; a button is at least 48 dp tall | `ScoutTopAppBarTest`, `ScoutButtonTest` |
| A7 | **GIVEN** effects sent while STOPPED **WHEN** the lifecycle reaches STARTED **THEN** each is delivered once, in order | `ObserveEffectsTest` |
| A8 | **GIVEN** each component and state **WHEN** rendered light and dark **THEN** it matches its reference image | Roborazzi tests |
| A9 | **GIVEN** the values and values-es string files **THEN** they declare the same names | `StringsParityTest` |
| A10 | **GIVEN** the phone **THEN** the app launches with no crash | `device-check` |
