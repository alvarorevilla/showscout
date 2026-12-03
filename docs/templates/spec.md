# Template — Spec (SDD)

File: `specs/<n>-<slug>/spec.md` · first commit of the branch: `docs(spec): <slug>`

## Why
The spec is the contract of the task. Tests are written from its scenarios, code is written to make them pass, and
the PR is reviewed against it. Keeping it in the repo puts it next to the code it describes.

## Template
```markdown
# Spec — ISSUE-<n> <Title>

| | |
|---|---|
| Issue | [#<n>](https://github.com/alvarorevilla/showscout/issues/<n>) |
| Milestone | v0.x.0 |
| Status | Approved |

## Context
Why this task exists and what it unlocks.

## Scope
- What is built.

## Out of scope
What is explicitly not built here (and which issue does it).

## Requirements
| Id | Requirement |
|---|---|
| R1 | One verifiable statement per row. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** … **WHEN** … **THEN** … | `TestClass` "test name" / command / device check |

## Decisions
Links to the rows added to docs/architecture/decisions.md.
```

## Rules
- Every requirement is covered by at least one scenario; every scenario names what proves it.
- Test names repeat the scenario's GIVEN/WHEN/THEN.
- If the implementation changes the contract, update the spec in the same PR.
