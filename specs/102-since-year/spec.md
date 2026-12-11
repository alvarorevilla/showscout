# Spec — ISSUE-102 Running shows read "Since 2022"

| | |
|---|---|
| Issue | [#102](https://github.com/alvarorevilla/showscout/issues/102) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
The detail header shows "2022–" for a show without an end date. A bare dash reads as unfinished and TalkBack reads it
aloud as "dash". A show without an end date is not always running either: TVMaze also leaves it empty for ended shows
without a date, shows to be determined and shows in development. The header must say "running" only for a running show.

## Scope
- `ShowDetailUiModel` keeps the years as raw parts (`Years`: a range, a single year, or "since" a year), chosen by the
  mapper from the premiere, the end date and the status `Running`.
- The detail header formats them: "Since 2022" from a string resource, "2008–2013" and "2015" with `Int.toString`.
- Preview data and the docs that described "2022–". No screenshot reference changes: none shows a running show.

## Out of scope
- The search row (it shows the premiere year only).
- The status in Details (unchanged).

## Requirements
| Id | Requirement |
|---|---|
| R1 | A running show (status `Running`) with a premiere reads "Since 2022" (string resource). |
| R2 | A show with no end date that is not running (`Ended` without a date, `To Be Determined`, `In Development`) reads only its premiere year, "2022". |
| R3 | Unchanged: "2022–2026" with an end year; "2015" when it ended the year it started; nothing without a premiere. An end date wins over the status. |
| R4 | TalkBack reads the same text as shown (no bare dash read aloud). |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a running show from 2022 **WHEN** the detail is shown **THEN** it reads "Since 2022" (R1, R4) | `ShowDetailUiModelTest` "GIVEN a running show WHEN mapped THEN since its premiere year"; `DetailScreenTest` "GIVEN a running show WHEN shown THEN since its premiere year", "GIVEN the header WHEN read by TalkBack THEN one item without the visual separator", "GIVEN the phone in Arabic WHEN a running show is shown THEN since in Latin digits" |
| A2 | **GIVEN** a show with no end date that is not running **WHEN** shown **THEN** it reads "2022" (R2) | `ShowDetailUiModelTest` "GIVEN no end date and not running WHEN mapped THEN only the premiere year" |
| A3 | **GIVEN** a show from 2008 to 2013 **WHEN** shown **THEN** it reads "2008–2013"; one year when it ended the year it started; nothing without a premiere (R3) | `ShowDetailUiModelTest` "GIVEN an ended show WHEN mapped THEN start and end years", "GIVEN a show that ended the year it started WHEN mapped THEN one year", "GIVEN no premiere WHEN mapped THEN no years", "GIVEN a running show with an end date WHEN mapped THEN start and end years"; `DetailScreenTest` "GIVEN the phone in Arabic WHEN an ended show is shown THEN years in Latin digits", "GIVEN the phone in Arabic WHEN a show ended the year it started THEN Latin digits" |

## Decisions
- [Years of a running show](../../docs/architecture/decisions.md) (owner decision, #102).
