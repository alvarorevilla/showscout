---
name: task-workflow
description: Use for any ShowScout task — creating an issue, its branch, spec, commits and PR, or a release.
---

# ShowScout task workflow
Repo `alvarorevilla/showscout`. Owner `alvarorevilla` authors everything; no co-author or tool footers.

1. **Issue** from `.github/ISSUE_TEMPLATE/task.md`, with its SDD spec (requirements + GIVEN/WHEN/THEN):
   `gh issue create --title "<type>: <summary>" --label task --label <area> --milestone <vX.Y.Z> --assignee alvarorevilla --body-file <file>`
2. **Branch from the issue** (links it in *Development*):
   `gh issue develop <n> --name feature/issue-<n>-<slug> --base develop` (`bugfix/` or `docs/` when it applies)
3. **Commits, in this order:**
   1. `docs(spec): <slug>` → `specs/<n>-<slug>/spec.md` from `docs/templates/spec.md`
   2. `test(<scope>): …` → failing tests for the scenarios (red)
   3. `feat(<scope>): …` → code that makes them pass (green)
   4. `docs: …` → docs/templates if a convention changed
4. **Check before pushing:** `./gradlew spotlessCheck detekt testDebugUnitTest -Proborazzi.test.verify=true koverHtmlReport`.
   UI, navigation or network changes: also `./gradlew connectedDebugAndroidTest` on the connected phone.
5. **PR:** `gh pr create --base develop --title "[ISSUE-<n>] <Description>" --assignee alvarorevilla --label <labels> --milestone <vX.Y.Z> --body-file <file>`.
   Body from `.github/pull_request_template.md`; tick a box only after verifying it. No `Closes #`: the branch is linked.
6. **After merge:** check the issue closed; delete the branch.

**Release vX.Y.Z:** issue "release vX.Y.Z" → `release/X.Y.Z` from `develop` → device checklist (`docs/conventions/testing.md`)
→ PR `[ISSUE-<n>] Release vX.Y.Z` into `main` → tag `vX.Y.Z` → `gh release create` → merge `main` into `develop`
→ close the issue by hand (PRs into `main` do not close issues).

**Pitfalls:** `gh pr edit` fails here, use `gh api -X PATCH repos/alvarorevilla/showscout/pulls/<n>`.
Never rename the branch of an open PR (GitHub closes it). In zsh, pass each `gh` flag literally, not from a variable.
