# Spec — ISSUE-99 Whole-project review fixes

> Superseded by #129: `SearchQuery.parse` caps every request, not the use case; the field still mirrors the cap while typing (`SearchQueryCap`) (R5).

| | |
|---|---|
| Issue | [#99](https://github.com/alvarorevilla/showscout/issues/99) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
Two independent whole-project reviews found small gaps: places that break the repository's own rules (specific
assertions, test names with a WHEN, one public type per file, no bare `it` in long blocks, rationale instead of
process in KDoc), docs that no longer match the code, and one unguarded edge case: TVMaze sometimes sends blank
strings, which the mapper keeps, so the detail could show an empty row or a broken link.

## Scope
- Tests: specific `kotlin.test` assertions; `StringLiteralRulesTest` on `kotlin.test`; a WHEN in every test name.
- `Recovery` in its own file; `SearchKey` and `DetailKey` in their own files.
- KDoc wording in production code; named lambda parameters in `ShowMapper` and `DetailFormatting`.
- `ShowMapper` maps blank status, language, network name, official site and IMDb id to `null`.
- `decisions.md` ("Search query limits", new "Air time zone"), `git-workflow.md` and the task-workflow skill
  (`refactor/` prefix), and the templates that copy the changed code.

## Out of scope
- Any other behaviour change.

## Requirements
| Id | Requirement |
|---|---|
| R1 | Tests use the specific `kotlin.test` assertion: no `assertEquals(true/false/null, …)`; `StringLiteralRulesTest` uses `kotlin.test`, never `org.junit.Assert`. |
| R2 | Every test name has a WHEN: `ScoutSearchFieldTest` "GIVEN an empty field THEN there is no clear button". |
| R3 | One public type per file: `Recovery` moves out of `ErrorUi.kt`; `SearchKey` and `DetailKey` move out of `ShowsNavigation.kt`. |
| R4 | No process wording in production code: "(found by the detail tests)" in `NetworkMonitor.kt`. |
| R5 | `decisions.md` "Search query limits" matches the code: the use case caps every request; the field mirrors it while typing (`SearchQueryCap`). |
| R6 | No bare `it` in multi-line blocks or nested chains (`ShowMapper`, `DetailFormatting`). |
| R7 | `git-workflow.md` lists the `refactor/` branch prefix. |
| R8 | Blank API strings (status, language, network, official site, IMDb id) map to `null`, so no empty row or broken link is shown. |
| R9 | `decisions.md` records the owner's choice to show the air time as the broadcaster's local time, without converting it. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a show whose status, language, network, site and IMDb id are blank **WHEN** mapped **THEN** they are `null` (R8) | `ShowMapperTest` "GIVEN a show whose text fields are blank WHEN mapped THEN they are null" |
| A2 | Everything else: no behaviour change; the full check and the E2E stay green (R1–R7, R9) | `./gradlew spotlessCheck detekt testDebugUnitTest -Proborazzi.test.verify=true koverVerify koverHtmlReport :app:compileDebugAndroidTestKotlin` |

## Decisions
- [Search query limits](../../docs/architecture/decisions.md) (reworded to match the code).
- [Air time zone](../../docs/architecture/decisions.md) (new).
