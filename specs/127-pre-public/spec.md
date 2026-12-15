# Spec — ISSUE-127 Pre-public fixes

> Superseded by #129, #130: the refactors it left out are done: the `SearchQuery` and `ShowStatus` domain types (#129) and one shared `@Singleton` network monitor (#130).

| | |
|---|---|
| Issue | [#127](https://github.com/alvarorevilla/showscout/issues/127) |
| Milestone | v1.0.1 |
| Status | Approved |

## Context
Ten independent reviews before making the repository public (QA on the phone, accessibility, docs, tests, clean
code, Kotlin/Compose, security, performance, architecture, formal concurrency). No defect breaks the brief; these
fixes and one layout change were chosen from their findings.

## Scope
- A concurrency edge of the search field: a keyboard Search followed by a return to the previous text within one
  snapshot apply.
- Accessibility: live region for loading and results, accessible name of the search field with text, focus after
  Clear, link role, a single heading on the detail screen.
- Robustness and rules: Konsist rules that cannot pass on an empty scope, new module and `runCatching` rules,
  qualified `material3` uses, link validation (`http(s)` official site, `tt\d+` IMDb id), `.claude/worktrees/`
  ignored, tests for identical concurrent searches, a malformed JSON body and a real HTTP timeout.
- Docs that match the code, superseded specs noted, device scripts guarded.
- Detail layout: the Official site and IMDb links move under the genres in the header.

## Out of scope
Rewriting the commit email; design refactors not chosen (SearchQuery/ShowStatus types, shared NetworkMonitor, theme
"follow system").

## Requirements
| Id | Requirement |
|---|---|
| R1 | Concurrency: typing B, pressing Search and returning to A within one snapshot apply still searches A (no Loading left hanging). |
| R2 | Accessibility: loading and results are announced (polite live region with the count); the search field keeps an accessible name while it holds text; Clear keeps focus on the field; links have the link role; the detail title is a heading once. |
| R3 | Robustness and rules: Konsist rules fail on an empty scope; rules for "core never depends on a feature, features never on each other" and "no runCatching in suspend code"; the "no material3 in features" rule also catches qualified uses; "Official site" only for http(s) URLs; the IMDb id must match `tt\d+`; `.claude/worktrees/` ignored; tests for identical concurrent requests (documents current behaviour), a malformed JSON body (Unknown), a real HTTP timeout (Timeout). |
| R4 | Docs match the code (errors.md messages, Timeout in archetype.md, templates, requirements test names, superseded specs noted, device scripts guarded). |
| R5 | Detail layout: the Official site and IMDb links sit under the genres in the header, aligned with the header text (same start), not at the end of the screen. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** B searched by keyboard Search **WHEN** the field returns to A in the same frame **THEN** A is searched | `SearchCancellationTest` |
| A2 | **GIVEN** results arrive **WHEN** shown **THEN** a polite live region announces them | `SearchScreenTest` |
| A3 | **GIVEN** a show with links **WHEN** the detail renders **THEN** the links are under the genres | `DetailScreenTest`, screenshots |
| A4 | **GIVEN** the search field with text **WHEN** read by a screen reader **THEN** it keeps its name and its text; **WHEN** Clear is pressed **THEN** the field has focus | `ScoutSearchFieldTest` |
| A5 | **GIVEN** a link button **WHEN** read by a screen reader **THEN** it has the link role | `ScoutLinkButtonTest` |
| A6 | **GIVEN** a non-http(s) official site or a malformed IMDb id **WHEN** mapped **THEN** no link is offered | `ShowMapperTest` |
| A7 | **GIVEN** a malformed JSON body or a response that never arrives **WHEN** the remote call runs **THEN** `Unknown` / `Timeout` | `ShowRemoteDataSourceImplTest` |
| A8 | **GIVEN** a feature importing another feature, a core module importing a feature, `runCatching` in suspend code or a qualified `material3` use **WHEN** the rules run **THEN** they fail (self-tests on samples) | `:architecture-tests` |
| A9 | **GIVEN** every change **WHEN** the pre-push check runs **THEN** green | pre-push check |

## Decisions
Rows "Link role", "Search announcements", "Link validation", "Field writes and the snapshotFlow" and "Detail links in the header" in
[decisions](../../docs/architecture/decisions.md).
