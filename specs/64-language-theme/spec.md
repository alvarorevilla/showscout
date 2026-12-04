# Spec — ISSUE-64 Language and theme switches on the main screen

| | |
|---|---|
| Issue | [#64](https://github.com/alvarorevilla/showscout/issues/64) |
| Milestone | v0.6.0 |
| Status | Approved |

## Context
The owner wants two buttons at the top right of the main screen: the flag of the current language (Spanish ↔ English)
and a light/dark switch. Owner decisions: the flag shows the **current** language, as vector icons; the language uses
Android's **per-app language** (`AppCompatDelegate.setApplicationLocales`); the theme is a **light ↔ dark** toggle that
follows the system until first used and is **stored** with DataStore; the theme icon shows the **current** theme (sun in
light, moon in dark). No new screen. Where the code lives was delegated to the developer (see Decisions).

## Scope
- `feature/settings/domain`: `AppLanguage`, `AppSettings` (language + stored dark theme, `null` = follow the system),
  `SettingsRepository` (port), `ObserveSettingsUseCase`, `ToggleLanguageUseCase`, `ToggleThemeUseCase`.
- `feature/settings/data`: `SettingsRepositoryImpl` over two sources: the app language (AppCompat per-app locales)
  and the stored theme (Preferences DataStore), with its Hilt module.
- `feature/settings/presentation`: `SettingsViewModel` (MVI) and `SettingsActions` (the two buttons).
- `:core:designsystem`: `ScoutIconButton`, `ScoutFlagButton` + `ScoutFlag` (Spain, United Kingdom), sun and moon
  icons (Material Symbols); `ScoutTopAppBar` gains an `actions` slot.
- `:app`: `MainActivity` becomes an `AppCompatActivity` (per-app language before Android 13), applies the stored
  theme (the splash stays until it is read, so no theme flash), and gives `SettingsActions` to the search screen through
  `showsEntries(searchActions = …)`. `locales_config.xml` lists English and Spanish for system settings; the APK keeps
  only those two locales.

## Out of scope
More languages; a settings screen; "follow system" as a third state.

## Requirements
| Id | Requirement |
|---|---|
| R1 | The search top bar shows two actions at the top right: the current language's flag and the current theme's icon. |
| R2 | Tapping the flag switches Spanish ↔ English at once and the choice survives restarts. Before the first tap the app follows the phone's language (Spanish if the phone is in Spanish, English otherwise). |
| R3 | Android 13+ lists the app's languages in system settings (`locales_config`). |
| R4 | Tapping the theme icon switches light ↔ dark at once (the opposite of what is shown); the choice is stored and survives restarts. Before the first tap the app follows the system. |
| R5 | The stored theme is applied before the first frame: the splash stays until it is read. |
| R6 | Accessibility: each action says its current state and what the tap does ("Language: Spanish. Switch to English"), with a 48 dp touch target. |
| R7 | The query and the results survive a language or theme change. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a language **WHEN** toggled **THEN** the other one is set | `ToggleUseCasesTest` |
| A2 | **GIVEN** what is shown (light or dark) **WHEN** toggled **THEN** the opposite is stored | `ToggleUseCasesTest` |
| A3 | **GIVEN** no stored theme **WHEN** read **THEN** `null` (follow the system); **WHEN** stored **THEN** it survives a new instance; **GIVEN** a corrupt file **THEN** `null`, no crash | `DataStoreThemeSourceTest` |
| A3b | **GIVEN** the app following the phone **WHEN** the language changes outside the switch **THEN** the new language is emitted | `AppCompatLanguageSourceTest` |
| A4 | **GIVEN** locale tags (none, `es`, `es-MX`, `en`, `fr`) and a phone language **WHEN** resolved **THEN** the right `AppLanguage` | `AppLanguageTest` |
| A5 | **GIVEN** the ViewModel **WHEN** settings arrive or actions are tapped **THEN** state and use cases as expected | `SettingsViewModelTest` |
| A6 | **GIVEN** the actions **WHEN** rendered **THEN** the right flag and icon with their labels; taps send the events; 48 dp | `SettingsActionsTest`, screenshots |
| A6b | **GIVEN** English and a query **WHEN** the flag is tapped **THEN** Spanish texts, same activity (Android 13+), query kept (R7) | `SettingsSwitchesTest` (E2E) |
| A6c | **GIVEN** light **WHEN** switched to dark **THEN** colors fade over 300 ms | `ScoutThemeTest` |
| A7 | **GIVEN** the phone **WHEN** switching language and theme, then restarting **THEN** both kept, query kept, no flash | device check |

## Decisions
docs/architecture/decisions.md: "Settings feature", "Language switch", "Theme switch".
