# Spec — ISSUE-31 Device check on every PR

| | |
|---|---|
| Issue | [#31](https://github.com/alvarorevilla/showscout/issues/31) |
| Milestone | v0.2.0 |
| Status | Approved |

## Context
Owner rule: every PR is verified on the connected phone, not only UI changes, and the phone is kept awake while the
check runs. A first check changed a device setting (auto-rotate) without restoring it, so settings must be saved
and restored.

## Scope
`device-check` skill (with `keep-awake.sh` and `device-settings.sh`), `task-workflow` and `verify` skills, `docs/conventions/testing.md`, `git-workflow.md`, PR template, `decisions.md`; E2E runs on the connected phone instead of an emulator.

## Out of scope
The release checklist itself (unchanged).

## Requirements
| Id | Requirement |
|---|---|
| R1 | `device-check` runs for every PR: install, launch, light/dark, font 200 %, landscape, logcat, plus the scenarios the PR touches. |
| R2 | While it runs, a background loop sends `adb shell input keyevent KEYCODE_WAKEUP` every 5 minutes; it is stopped afterwards. |
| R3 | Device settings changed during the check are read first and restored to their previous values. |
| R4 | `task-workflow`, `verify`, `testing.md` and the PR template require the device result in every PR. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** any PR **WHEN** following `task-workflow` **THEN** the device check is a required step | Review |
| A2 | **GIVEN** the check **WHEN** it ends **THEN** night mode, font scale, rotation and airplane mode are as before | Run on the phone for this PR |
| A3 | **GIVEN** the skill **THEN** it has ≤ 30 lines | `wc -l` |
