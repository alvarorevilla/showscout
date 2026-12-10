# Spec — ISSUE-103 English-only app

| | |
|---|---|
| Issue | [#103](https://github.com/alvarorevilla/showscout/issues/103) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
The app ships in English only (owner decision). TVMaze serves summaries, and most titles, in English, so a Spanish
interface showed half-translated screens: Spanish labels around English content. The translation does not pay for
itself, and a phone in Spanish must still read one language: English text with English dates and numbers.

## Scope
- Remove every `values-es` resource, `StringsParityTest` and the Spanish-only tests and configurations.
- Package only English resources (`androidResources.localeFilters`), so library strings are English too.
- One app-wide formatting locale (`AppLocale`, `:core:designsystem`) for dates, day names, times and the rating; the
  air time still follows the phone's 12/24 h setting.
- TVMaze genres, statuses and languages shown as TVMaze gives them; only the mappings that still change the English
  text stay.
- README, `decisions.md`, `ux.md`, `testing.md` and the templates describe the English-only app.

## Out of scope
- Any visible change in English: screenshots stay identical.
- Old specs: they record what was decided then.

## Requirements
| Id | Requirement |
|---|---|
| R1 | No `values-es` resource, no `StringsParityTest`, no Spanish-only test or Robolectric configuration remains. |
| R2 | The APK keeps only English resources (`androidResources.localeFilters += "en"`), library strings included. |
| R3 | Dates, day names, times and numbers are formatted with one constant English locale, whatever the phone's language; the air time follows the phone's 12/24 h setting. |
| R4 | Genres, statuses and languages are shown as TVMaze gives them; a mapping stays only where it changes the English text ("Science-Fiction" → "Science fiction", "To Be Determined" → "To be determined", "In Development" → "In development"). |
| R6 | Strings with a number use English plural rules and Latin digits on any phone (resources resolved with `AppLocale`); the years range never goes through the phone's locale; only the locale package reads or picks a locale. |
| R7 | The layout is always left to right (`supportsRtl="false"`). |
| R5 | README says the app is English only and why; `decisions.md` rows "Translations", "TVMaze values in the UI", "Numbers in the UI" and "Language switch" describe the new state. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** the phone in Spanish **WHEN** the detail is shown **THEN** labels, dates, day names and the rating are in English ("Feb 20, 2022", "Sunday", "7.8") (R1, R3) | `DetailScreenTest` "GIVEN the phone in Spanish WHEN the detail is shown THEN labels, dates and numbers in English"; `ScoutRatingTest`, `SearchScreenTest` "GIVEN the phone in Spanish WHEN a rating is shown THEN decimal point" |
| A2 | The full check and the E2E compile stay green; screenshots unchanged (R1–R4) | `./gradlew spotlessCheck detekt testDebugUnitTest -Proborazzi.test.verify=true koverVerify koverHtmlReport :app:compileDebugAndroidTestKotlin` |
| A4 | **GIVEN** the phone in Russian **WHEN** a 51-minute runtime is shown **THEN** "51 minutes"; **GIVEN** the phone in Arabic **THEN** years "2008–2013" and the hint "Type at least 2 characters" (R6) | `DetailScreenTest` "GIVEN the phone in Russian WHEN a runtime is shown THEN English plural and digits", "GIVEN the phone in Arabic WHEN an ended show is shown THEN years in Latin digits"; `SearchScreenTest` "GIVEN the phone in Arabic WHEN one character is typed THEN the hint in English digits"; `LocaleRulesTest` |
| A3 | **GIVEN** the debug APK **WHEN** its resources are listed **THEN** no `-es` configuration (R2) | `aapt2 dump resources` on `app-debug.apk` |

## Decisions
- [Translations](../../docs/architecture/decisions.md), [TVMaze values in the UI](../../docs/architecture/decisions.md),
  [Numbers in the UI](../../docs/architecture/decisions.md), [Language switch](../../docs/architecture/decisions.md)
  (updated); [Layout direction](../../docs/architecture/decisions.md) (new).
