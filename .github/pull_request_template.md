<!-- Title: [ISSUE-<number>] <description>, e.g. [ISSUE-12] Search screen. Every PR comes from an issue. -->
## What
Short description of the change.

## Why
Link to the issue and the reason.

## How to test
Steps or commands.

## Checklist
<!-- Tick a box only after verifying it. The issue is linked through its branch: no `Closes #` needed. -->
- [ ] Spec first (`specs/<n>-<slug>/spec.md`), then failing tests, then code
- [ ] Pre-push check green locally (`./gradlew spotlessCheck detekt detektMain detektTest testDebugUnitTest -Proborazzi.test.verify=true koverVerify koverHtmlReport`)
- [ ] Checked on the phone (`device-check`): result in this PR
- [ ] Screenshots re-recorded only for intended visual changes
- [ ] No new warnings; follows `CLAUDE.md` and `docs/templates`
- [ ] Docs updated if needed

