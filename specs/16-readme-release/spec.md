# Spec — ISSUE-16 Final README and release 1.0.0

| | |
|---|---|
| Issue | [#16](https://github.com/alvarorevilla/showscout/issues/16) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
The README is a deliverable: the reviewer reads it first. It must show that every requirement of the statement is met,
where, and which test proves it, and explain the decisions on cache, cancellation and architecture.

## Scope
- README in English: what the app does, screenshots, requirements table, API, decisions (cache, cancellation,
  architecture), how to run, testing, future improvements, TVMaze credit and licence.
- Screenshots: the Roborazzi reference images (search, detail, error; light and dark) plus a short GIF recorded on the
  phone (cold start, top-rated list, search, detail and back).
- A test that fails if the README or the docs link to a file that does not exist.
- Screenshot tests with generated posters (`ScoutFakePosters`, seeded into Coil's memory cache before each capture), so the
  README's stills show posters; one row and the minimal detail keep no poster, to show the placeholder.
- The screenshot reference `search_idle` renamed after the state it shows (top rated with no rated shows).
- Release 1.0.0 with the `release` skill (its own issue).

## Out of scope
- App changes.

## Requirements
| Id | Requirement |
|---|---|
| R1 | The README maps every requirement of the statement to where it is solved and the test that proves it. |
| R2 | The README explains the API, how to run, the cache, cancellation and architecture decisions, and future improvements. |
| R3 | Screenshots of search, detail and error in light and dark come from the Roborazzi references; a GIF shows the real app. |
| R4 | Every relative link in the README and the docs points to a file that exists. |
| R5 | Every test named in the requirements table exists and is green. |
| R6 | Screenshot references show posters where the data has one, generated in the test, never downloaded. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** the README and the docs **WHEN** their relative links are resolved **THEN** every target exists | `DocsLinksTest` "GIVEN the README and the docs WHEN their links are resolved THEN every target exists" |
| A2 | **GIVEN** the requirements table **WHEN** each linked test runs **THEN** it passes | Pre-push check + `connectedDebugAndroidTest` |
| A4 | **GIVEN** a row or detail with a poster URL **WHEN** captured **THEN** the generated poster is drawn, not the placeholder | `SearchScreenScreenshotTest`, `DetailScreenScreenshotTest` references |
| A3 | **GIVEN** the README on GitHub **WHEN** it is read **THEN** the screenshots and the GIF show | Owner review of the PR |

## Decisions
[README language, README requirement coverage, README screenshots](../../docs/architecture/decisions.md).
