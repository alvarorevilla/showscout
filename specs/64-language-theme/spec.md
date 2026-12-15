# Spec — ISSUE-64 Theme switch on the main screen

> Superseded by #70, #103, #129, #131: no Spanish strings (#103); `FakeSettingsRepository` lives in `:feature:settings:testing` (#70); `SetThemeModeUseCase` with `ThemeMode` (#129); the switch is `ThemeSwitch` behind `ThemeSettings`, not `SettingsActions` (#131).

| | |
|---|---|
| Issue | [#64](https://github.com/alvarorevilla/showscout/issues/64) |
| Milestone | v0.6.0 |
| Status | Approved (scope changed during the work, see below) |

## Context
The owner asked for two buttons at the top right of the main screen: a language flag (Spanish ↔ English) and a
light/dark switch. Owner decisions for the theme: a **light ↔ dark** toggle showing the **current** theme (sun in light,
moon in dark), following the system until first used and **stored** with DataStore. No new screen; where the code lives
was delegated to the developer.

**Change of scope (owner decision).** The language switch was built and then removed: TVMaze serves summaries in
English only (no language parameter) and Spanish titles for few shows, so switching language in the app would
translate little. The app keeps English and Spanish resources and follows the phone's language, as before.

## Scope
- `feature/settings/domain`: `AppSettings` (stored dark theme, `null` = follow the system), `SettingsRepository` (port),
  `ObserveSettingsUseCase`, `ToggleThemeUseCase`; `FakeSettingsRepository` in its test fixtures.
- `feature/settings/data`: `SettingsRepositoryImpl` over the stored theme (Preferences DataStore, a process-wide
  delegate, corrupt or unreadable files mean "follow the system").
- `feature/settings/presentation`: `SettingsViewModel` (MVI, the theme shown at once, stored after) and
  `SettingsActions` (the theme switch).
- `:core:designsystem`: `ScoutIconButton`, sun and moon icons (Material Symbols), an `actions` slot in `ScoutTopAppBar`
  (transparent, so it switches theme with the screen).
- `:app`: `MainActivity` is an `AppCompatActivity` whose `localNightMode` follows the app's theme (and, on Android 12+,
  `UiModeManager.setApplicationNightMode`, so the splash uses it too); the splash stays until the theme is applied; the
  window and system bars follow the app's theme; language and light/dark changes redraw in place (`configChanges`).
  The switch reaches the search top bar through `showsEntries(searchActions = …)`.

## Out of scope
An in-app language switch (removed, see above); a settings screen; "follow system" as a third state.

## Requirements
| Id | Requirement |
|---|---|
| R1 | The search top bar shows the current theme's icon at the top right. |
| R4 | Tapping it switches light ↔ dark in one frame (screen, top bar and system bars together); the choice is stored and survives restarts. Before the first tap the app follows the system. |
| R5 | The stored theme is applied before the first frame: the splash stays until it is applied, and the splash itself follows the theme. |
| R6 | Accessibility: the label says the current theme and what the tap does ("Theme: light. Switch to dark"), 48 dp target. |
| R7 | The query and the results survive a theme change or a change of the phone's language (no recreation). |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A2 | **GIVEN** what is shown (light or dark) **WHEN** toggled **THEN** the opposite is stored | `ToggleUseCasesTest` |
| A3 | **GIVEN** no stored theme **WHEN** read **THEN** `null`; **WHEN** stored **THEN** it survives a new instance; **GIVEN** a corrupt file **THEN** `null`, no crash | `DataStoreThemeSourceTest` |
| A5 | **GIVEN** the ViewModel **WHEN** settings arrive or the theme is tapped **THEN** state at once, stored after | `SettingsViewModelTest` |
| A6 | **GIVEN** the switch **WHEN** rendered **THEN** the right icon and label; taps send the event; 48 dp | `SettingsActionsTest`, screenshots |
| A6b | **GIVEN** a query **WHEN** the theme is switched twice **THEN** same activity, query kept | `ThemeSwitchTest` (E2E) |
| A6c | **GIVEN** light **WHEN** switched to dark **THEN** dark on the next frame (theme and top bar) | `ScoutThemeTest`, `ScoutTopAppBarTest` |
| A6d | **GIVEN** light or dark **WHEN** the splash shows **THEN** its colors follow | `SplashThemeTest` |
| A7 | **GIVEN** the phone **WHEN** switching the theme and restarting **THEN** kept, no flash, bars matching (30 fps recordings) | device check |

## Decisions
docs/architecture/decisions.md: "Settings feature", "Language switch" (removed), "Theme switch", "Splash".
