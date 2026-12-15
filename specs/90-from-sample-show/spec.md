# Spec — ISSUE-90 FROM as the sample show

> Superseded by #132: the pre-push check is the one in `CLAUDE.md` (`detektMain`, `detektTest` and `koverHtmlReport` included).

| | |
|---|---|
| Issue | [#90](https://github.com/alvarorevilla/showscout/issues/90) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
Owner request: the sample show everywhere (tests, fixtures, previews, templates, docs) is **FROM** (TVMaze id 54723)
and the sample search is "from", instead of Girls (id 139) and "girls". The README, the GIF and the screenshots
already show real data; the tests should speak the same language.

## Scope
- Data-test resources and E2E assets: `search_from.json` and `show_54723.json` replace `search_girls.json` and
  `show_139.json`; the derived fixtures (invalid items, odd fields) are rebuilt from the FROM data.
- `shows_page_0.json` (data tests and E2E): the Girls entry is replaced by another real page-0 show.
- Unit, UI, screenshot and E2E tests, shared fixtures (`ShowFixtures`), production previews and KDoc.
- `docs/`, `docs/templates/`, `README.md`.

## Out of scope
- Specs of closed issues: they stay as historical records.
- Any behaviour change: only the sample data changes.

## Requirements
| Id | Requirement |
|---|---|
| R1 | No live file (code, tests, fixtures, previews, templates, docs, README) uses Girls/girls/Gilmore as sample data. Specs of closed issues stay as historical records. |
| R2 | Fixtures stay real TVMaze responses: `search_from.json`, `show_54723.json`; derived fixtures (invalid items, odd fields) rebuilt from them. |
| R3 | The start-screen fixture (`shows_page_0.json`) keeps real page-0 shows; the Girls entry is replaced by another page-0 show, so FROM never appears on the start screen. |
| R4 | Every test keeps what it proves; expected values follow the real FROM data. |
| R5 | Screenshot references re-recorded only where the sample text or data changed. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** the new FROM data **WHEN** the full check runs **THEN** it is green (R2, R4, R5) | pre-push check (`spotlessCheck detekt testDebugUnitTest -Proborazzi.test.verify=true koverVerify`) |
| A2 | **GIVEN** the FROM fixtures on the device **WHEN** the E2E suite runs **THEN** it is green, waiting only for titles unique to each result set (R3, R4) | `connectedDebugAndroidTest` on the phone |
| A3 | **GIVEN** the repository **WHEN** `grep -ri "girls\|gilmore"` runs outside the specs of closed issues and this spec **THEN** it finds nothing (R1) | command |

## Decisions
None: a data change requested by the owner.
