# Spec — ISSUE-28 Project skills and PR reviewer agent

| | |
|---|---|
| Issue | [#28](https://github.com/alvarorevilla/showscout/issues/28) |
| Milestone | v0.2.0 |
| Status | Approved |

## Context
Recurring instructions and research are written once as short project skills, so agents follow them without
reminders and without re-investigating. A read-only review agent gives every PR an independent review, since there
is no CI and no second developer.

## Scope
- Skills in `.claude/skills/<name>/SKILL.md`: `new-code`, `new-template`, `add-dependency`, `verify`, `device-check`,
  `ask-decision`, `write-docs`, `release`.
- Agent `.claude/agents/pr-reviewer.md`.
- `task-workflow` uses `pr-reviewer` before each PR and delegates releases to `release`; `CLAUDE.md` index.

## Out of scope
Changing the workflow rules themselves.

## Requirements
| Id | Requirement |
|---|---|
| R1 | The eight skills exist, one folder each. |
| R2 | Each skill is short (≤ 30 lines), imperative and unambiguous. |
| R3 | `new-template`: a class kind without a template stops the work; an issue is created and the template is written first, asking the owner at each step. |
| R4 | `pr-reviewer` is read-only and reviews a branch diff against `CLAUDE.md`, the templates and the spec. |
| R5 | `task-workflow` runs `pr-reviewer` before opening a PR and delegates releases to `release`. |
| R6 | `CLAUDE.md` lists the skills by group and the agent. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** any skill **THEN** it has ≤ 30 lines | `wc -l` |
| A2 | **GIVEN** a class kind with no template **WHEN** an agent follows `new-code` **THEN** it switches to `new-template` before writing code | Review |
| A3 | **GIVEN** this branch **WHEN** `pr-reviewer` runs **THEN** it reports findings without modifying files | Run on this branch |
