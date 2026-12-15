# Spec — ISSUE-62 Brand style (palette, splash, icon, typography)

> Superseded by #64: light and dark follow the system until the theme switch is first used, then the stored choice (R2); the splash follows the theme: dark amber on off-white in light, amber on graphite in dark (R6).

| | |
|---|---|
| Issue | [#62](https://github.com/alvarorevilla/showscout/issues/62) |
| Milestone | v0.6.0 |
| Status | Approved |

## Context
The app looked like any Material 3 sample: an indigo palette (`#4355B9`), dynamic color on Android 12+ (wallpaper colors, so blue or purple on each phone), lilac-tinted greys in skeletons, an indigo splash with only the TV icon, and Roboto everywhere. Several color roles were not set, so Material's baseline purple leaked through. Owner decisions: an amber-on-graphite palette, no dynamic color, the name "ShowScout" centred on the splash, and Manrope for titles.

## Scope (owner decisions)
- Palette "Cine": amber accent on graphite and off-white neutrals; light primary is a darker amber for text contrast,
  filled buttons use the amber container in both themes.
- No dynamic color (`ScoutTheme` loses its `dynamicColor` parameter).
- Splash: wordmark "ShowScout" (Manrope Bold as vector paths) in amber, centred on graphite.
- Manrope SemiBold (static instance, Latin subset) for display, headline and title styles; Bold only as the
  splash outlines.
- New launcher icon colors; window background per theme.

## Out of scope
Animations or a custom splash screen; new screens.

## Requirements
| Id | Requirement |
|---|---|
| R1 | Brand palette "Cine": amber accent (`#F5A524`), pure neutral greys, a graphite (`#121212`) dark background and an off-white (`#FAFAF8`) light background. Every color role is set; no Material baseline default remains (except error and scrim). |
| R2 | No dynamic color: the brand palette applies on every Android version. Light and dark still follow the system. |
| R3 | Contrast: body text and links ≥ 4.5:1, UI parts (borders, the star) ≥ 3:1, in both themes. |
| R4 | Filled buttons are amber with dark text in both themes. |
| R5 | Titles (display, headline, title) use Manrope (bundled, OFL); body and label text stay Roboto. |
| R6 | Splash: graphite background with the name "ShowScout" in amber, centred, on every version (core-splashscreen). No other splash screen. |
| R7 | Launcher icon in the new palette: an amber TV mark on graphite; the themed (monochrome) layer still works. The window background matches the theme, with no flash. |
| R8 | Skeletons and loading states use the neutral greys. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** both schemes **WHEN** compared with Material's baseline **THEN** no default role remains | `ScoutColorsTest` |
| A2 | **GIVEN** Android 12+ **WHEN** the theme is applied **THEN** brand colors, not wallpaper colors | `ScoutThemeTest` (Robolectric, SDK 34) |
| A3 | **GIVEN** both schemes **WHEN** measuring contrast **THEN** the R3 ratios hold | `ScoutColorsTest` |
| A4 | **GIVEN** the typography **WHEN** read **THEN** titles use Manrope, body uses Roboto | `ScoutThemeTest` |
| A5 | **GIVEN** the app **WHEN** launched on the phone **THEN** graphite splash with "ShowScout", then the screen with no blue flash; icon on the launcher | device check |
| A6 | **GIVEN** every screen **WHEN** rendered **THEN** new references reviewed, light and dark | screenshot tests (re-recorded) |

## Decisions
docs/architecture/decisions.md: "Brand palette", "Dynamic color", "Splash", "Typography".
