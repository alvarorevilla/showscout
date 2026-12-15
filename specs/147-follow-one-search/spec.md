# Spec — ISSUE-147 Follow one search

| | |
|---|---|
| Issue | [#147](https://github.com/alvarorevilla/showscout/issues/147) |
| Milestone | v1.0.1 |
| Status | Approved |

## Context
A reviewer of the test wants to check the cancellation quickly. Today the search path spans four modules and several
helpers, and no page walks it from the keystroke to the screen.

## Scope
- `docs/architecture/cancellation.md` opens with "Follow one search": each step, with links to the files.
- It names what the brief needs and what hardens it, and names the extras beyond the brief.
- The README gains one line that links to it. The README stays short (owner decision).

## Out of scope
Any code change; simplifying the pipeline (owner decision: explain, do not simplify).

## Requirements
| Id | Requirement |
|---|---|
| R1 | "Follow one search" lists each step from keystroke to screen, with a link to its file. |
| R2 | It says which guards the brief needs (the cancel in the call, the attempt filter) and which only harden. |
| R3 | The extras beyond the brief are named as extras: theme, automatic retry, image preload, highly rated list. |
| R4 | The README gains at most one line. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** the docs **WHEN** links are checked **THEN** every link resolves | `DocsLinksTest` |
| A2 | **GIVEN** the README **WHEN** compared with develop **THEN** at most one line more | review |
