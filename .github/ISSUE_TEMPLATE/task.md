---
name: Task
about: One deliverable unit of work (one branch, one PR)
title: "<type>: <summary>"
labels: task
assignees: alvarorevilla
---

> Milestone: vX.Y.Z · Branch: `feature/issue-<n>-<slug>` (create it from this issue)

## Context
Which part of the app and why.

## Spec (SDD)
Copied to `specs/<n>-<slug>/spec.md` as the first commit of the branch.

| Id | Requirement |
|---|---|
| R1 | One verifiable statement per row. |

| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** … **WHEN** … **THEN** … | test / command / device check |

## Acceptance criteria
- [ ] Spec committed first, then failing tests (red), then code (green)
- [ ] Pre-push check green locally
- [ ] Docs/templates updated if a convention changed

## Out of scope

## Parent epic
#<epic>
