# Spec — ISSUE-140 Accessibility and code-style consistency

| | |
|---|---|
| Issue | [#140](https://github.com/alvarorevilla/showscout/issues/140) |
| Milestone | v1.0.1 |
| Status | Approved |

## Context
The final audit found a few accessibility gaps (a row subtitle cut at large font, a theme switch read as a plain
button, a bare rating number), wording that tells history instead of reasons, visibility leftovers and long KDoc in
the search and detail pipeline. The brief asks for simple, clear code: only docs, tests and small local fixes.

## Scope
- The row subtitle wraps from font scale 1.5×, one line below it; search references at font 200 %.
- The theme switch has switch semantics (`Role.Switch` and a state description).
- The rating is read as "Rating 8.2 out of 10".
- Writing: rejected alternatives as hypotheticals, "name" for a show, lines of at most 100 columns, no stale
  comment about the use case normalizing the query.
- Visibility: `ThemeMode.isDark` internal, `appResources` private, the test Hilt modules and runner internal, no
  redundant `internal` on members of internal declarations.
- Comments only: the long KDoc of the search and detail pipeline trimmed to what the code does; each removed
  *Rejected:* paragraph lands in a row of `docs/architecture/decisions.md`.

## Out of scope
Merging `SearchLoadPlanner` and `LatestAttemptRunner`; function refactors (Boolean flags to enums, a typed status
mapper, extracting the remaining Search/Detail copies, changing signatures); the 100-character counter, a new
live-region node for the count, delayed loading announcements and the detail arrival announcement (owner decision
on simplicity). TalkBack focus after Clear and the doubled placeholder are checked on the phone, not changed here.

## Requirements
| Id | Requirement |
|---|---|
| R1 | Row subtitle not cut at large font; theme switch with `Role.Switch` and its state; rating read "out of 10". |
| R2 | Writing only: hypotheticals for rejected alternatives, "name" for a show, ≤ 100 columns, no stale comment. |
| R4 | Visibility leftovers removed; no behaviour change. |
| R5 | Comments only: no code line of the pipeline changes; no reasoning lost. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** font scale 2 **WHEN** a row with a long subtitle is shown **THEN** the subtitle wraps, not cut | `SearchScreenTest`, `SearchScreenScreenshotTest` (`search_success_font_200`) |
| A2 | **GIVEN** normal font **WHEN** the search screen is rendered **THEN** every existing reference is unchanged | `SearchScreenScreenshotTest` |
| A3 | **GIVEN** the theme on screen **WHEN** the switch is read **THEN** role Switch and "Dark theme on" / "Dark theme off" | `ThemeSwitchTest` |
| A4 | **GIVEN** a rating **WHEN** read by TalkBack **THEN** "Rating 8.5 out of 10" | `ScoutRatingTest`, `DetailScreenTest` |
| A5 | **GIVEN** the visibility changes **WHEN** everything compiles **THEN** the pre-push check and `compileDebugAndroidTestKotlin` are green | pre-push check |
| A6 | **GIVEN** the pipeline files **WHEN** diffed **THEN** only comment lines changed | `git diff -- '*.kt'` |
| A7 | **GIVEN** the phone with TalkBack **WHEN** the switch, Clear, a rating and rows at large font are used **THEN** read as above | device check |

## Decisions
The *Rejected:* paragraphs moved out of the pipeline KDoc extend their rows in
[decisions](../../docs/architecture/decisions.md); no new decision.
