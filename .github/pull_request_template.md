<!-- Title: [ISSUE-<number>] <description>, e.g. [ISSUE-12] Search screen. Every PR comes from an issue. -->
## What
Short description of the change.

## Why
Link to the issue and the reason.

## How to test
Steps or commands.

## Checklist
- [ ] Tests first (`test(...)` commit before `feat(...)`)
- [ ] Pre-push check green locally (`./gradlew spotlessCheck detekt testDebugUnitTest -Proborazzi.test.verify=true koverHtmlReport`)
- [ ] Screenshots re-recorded only for intended visual changes
- [ ] No new warnings; follows `CLAUDE.md` and `docs/templates`
- [ ] Docs updated if needed

Closes #
