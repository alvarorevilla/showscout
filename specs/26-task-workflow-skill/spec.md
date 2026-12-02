# Spec — ISSUE-26 Project skill for the task workflow

| | |
|---|---|
| Issue | [#26](https://github.com/alvarorevilla/showscout/issues/26) |
| Milestone | v0.2.0 |
| Status | Approved |

## Context
Every task follows the same steps. A short project skill lets any AI agent follow them without reminders.

## Scope
- `.claude/skills/task-workflow/SKILL.md`.
- Task issue template with the SDD spec; PR template without `Closes #` (branches are linked from the issue).
- `CLAUDE.md` points to the skill.

## Out of scope
Changing the workflow itself (documented in [git-workflow](../../docs/conventions/git-workflow.md)).

## Requirements
| Id | Requirement |
|---|---|
| R1 | The skill states, with exact commands: issue, branch, spec, commits, check, PR, merge, release. |
| R2 | The skill is short (under 40 lines) and imperative. |
| R3 | The task issue template includes Requirements and GIVEN/WHEN/THEN Acceptance scenarios. |
| R4 | The PR template asks to tick a box only after verifying it, and has no `Closes #`. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a new task **WHEN** an agent loads the skill **THEN** it can create the issue, branch and PR with the right names | Review |
| A2 | **GIVEN** a new issue from the template **THEN** it has Requirements and Acceptance scenarios | Review |
| A3 | **GIVEN** the skill file **THEN** it has fewer than 40 lines | `wc -l` |
