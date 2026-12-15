# Spec — ISSUE-87 Docs drift and a short README

> Superseded by #107 (README shape): the eight screenshots moved to `docs/screenshots.md`; no future-improvements section.

| | |
|---|---|
| Issue | [#87](https://github.com/alvarorevilla/showscout/issues/87) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
Audit before v1.0.0: many places in the docs no longer match the code (pipeline shape, module and cache counts, theme
switch, the `ui-model` and `screen` templates, test names), and the README is long for a statement that asks for "a
brief README explaining the chosen public API, how to run the app and the main decisions (cache, cancellation,
architecture)". Owner decision: a short README, what the statement asks for first and the extras after, with the detail
in `docs/` and linked.

## Scope
- `README.md` rewritten short: what it is and the GIF, the screenshot table, API, how to run, the three decisions
  (cancellation, cache, architecture), tests, extras beyond the statement, the missing-poster note, future improvements,
  license.
- The requirements → solved in → proven by table moves to `docs/requirements.md`, re-verified against the tests.
- Every statement in `CLAUDE.md`, `docs/**/*.md` and `.claude/skills/*/SKILL.md` checked against the code; what is false
  or stale is fixed.

## Out of scope
- Any code change. Specs of closed issues stay as historical records.

## Requirements
| Id | Requirement |
|---|---|
| R1 | Every checked doc statement (CLAUDE.md, docs/, skills) matches the code. |
| R2 | The templates (`ui-model`, `screen`, `viewmodel`, `effect` and any other checked) match the real code shape, with no commented-out code. |
| R3 | The README is short (about 100 lines) with the structure above; no counts that go stale; the requirements table moves to `docs/requirements.md` and is linked from the README and `docs/README.md`. |
| R4 | Every relative link resolves, and the README shows the eight screenshot-test references. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** the README and the docs **WHEN** their links are resolved **THEN** every target exists and the README shows search, detail and error in light and dark (R3, R4) | `DocsLinksTest` |
| A2 | **GIVEN** each quoted test name in `docs/requirements.md` **WHEN** searched in the sources **THEN** it exists verbatim (R1, R3) | command (`grep -rF`) |

## Decisions
- [README shape](../../docs/architecture/decisions.md): short, statement first, extras after, table in `docs/requirements.md` (owner decision).
