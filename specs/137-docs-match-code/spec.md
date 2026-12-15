# Spec — ISSUE-137 Docs and templates match the code

| | |
|---|---|
| Issue | [#137](https://github.com/alvarorevilla/showscout/issues/137) |
| Milestone | v1.0.1 |
| Status | Approved |

## Context
Some docs and templates no longer match the code: test templates that call old signatures, statements that
contradict the sources, quoted test names that do not exist and specs whose content later work replaced. The reader
reads everything, so a doc that disagrees with the code costs more than a missing one. The brief asks for simple,
clear code: only docs change here.

## Scope
- Test templates hold the current source of their real file (package and imports aside).
- Every other template code block is checked by script against its source: identical, or labelled as an excerpt.
- Statements that contradict the code are fixed in the architecture, layer, convention and template docs.
- `README.md`: the pre-push command of `CLAUDE.md` and the APK labelled as a debug build for trying the app.
- Quoted test names exist verbatim in the test sources.
- Superseded specs carry one line under the title: `> Superseded by #N: <what changed>`; their content stays.
- Module templates are copies of a real build file or labelled excerpts.
- No history or anecdote wording; the version table and branch prefixes of `git-workflow.md` are current.

## Out of scope
A doc test that compares template blocks with their sources (more machinery; owner decision): templates are updated
by hand. Any change to code, build or resource files.

## Requirements
| Id | Requirement |
|---|---|
| R1 | Every test template code block equals its real source (package and imports aside). |
| R2 | Statements that contradict the code are fixed. |
| R3 | `README.md` pre-push command includes `koverHtmlReport`; the downloadable APK is a debug build for trying the app. |
| R4 | Quoted test names exist verbatim in the test sources. |
| R5 | Superseded specs carry a `> Superseded by #N` note. |
| R6 | Module templates are copies or marked as excerpts. |
| R7 | No history or anecdote wording; `git-workflow.md` version table and branch prefixes up to date. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** each template code block **WHEN** compared with its source without package and import lines **THEN** it is identical or labelled as an excerpt | comparison script |
| A2 | **GIVEN** each statement listed in the issue **WHEN** checked against the code **THEN** it matches | review against the sources |
| A3 | **GIVEN** the README **WHEN** read **THEN** its pre-push command equals `CLAUDE.md`'s and the APK is a debug build | review |
| A4 | **GIVEN** each quoted test name **WHEN** searched in the test sources **THEN** it is found verbatim | `grep` |
| A5 | **GIVEN** the docs **WHEN** links and anchors are checked **THEN** all resolve | `DocsLinksTest` |
| A6 | **GIVEN** the branch **WHEN** diffed **THEN** no `.kt`, `.kts` or `.xml` file changed | `git diff --stat -- '*.kt' '*.kts' '*.xml'` |
| A7 | **GIVEN** the branch **WHEN** checked **THEN** the pre-push check is green | pre-push check |

## Decisions
No new decision.
