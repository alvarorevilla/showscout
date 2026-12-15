---
name: task-workflow
description: Use for any ShowScout task — creating an issue, its branch, spec, commits and PR, or a release.
---

# ShowScout task workflow
Repo `alvarorevilla/showscout`. Owner `alvarorevilla` authors everything; no co-author or tool footers.

1. **Issue** from `.github/ISSUE_TEMPLATE/task.md`, with its SDD spec (requirements + GIVEN/WHEN/THEN):
   `gh issue create --title "<type>: <summary>" --label task --label <area> --milestone <vX.Y.Z> --assignee alvarorevilla --body-file <file>`
2. **Branch from the issue** (links it in *Development*). Then: before code `new-code`, before choices `ask-decision`.
   `gh issue develop <n> --name feature/issue-<n>-<slug> --base develop` (`bugfix/`, `refactor/` or `docs/` when it applies)
3. **Commits, in this order:**
   1. `docs(spec): <slug>` → `specs/<n>-<slug>/spec.md` from `docs/templates/spec.md`
   2. `test(<scope>): …` → failing tests for the scenarios (red)
   3. `feat(<scope>): …` → code that makes them pass (green)
   4. `docs: …` → docs/templates if a convention changed
4. **Check before pushing:** `./gradlew spotlessCheck detekt detektMain detektTest testDebugUnitTest -Proborazzi.test.verify=true koverVerify koverHtmlReport`.
   Every PR: `device-check` on the connected phone; its result goes in the PR.
5. **Review:** run the `pr-reviewer` agent on the branch; fix its findings before opening the PR.
6. **PR:** `gh pr create --base develop --title "[ISSUE-<n>] <Description>" --assignee alvarorevilla --label <labels> --milestone <vX.Y.Z> --body-file <file>`.
   Body from `.github/pull_request_template.md`; tick a box only after verifying it. No `Closes #`: the branch is linked.
7. **After merge:** check the issue closed; delete the branch.

**Releases:** use the `release` skill.

**Pitfalls:** `gh pr edit` fails here, use `gh api -X PATCH repos/alvarorevilla/showscout/pulls/<n>`.
Never rename the branch of an open PR (GitHub closes it). In zsh, pass each `gh` flag literally, not from a variable.
