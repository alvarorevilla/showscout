---
name: release
description: Use to publish a ShowScout release vX.Y.Z (closing a milestone).
---

# Release vX.Y.Z
1. Issue "release vX.Y.Z" (milestone vX.Y.Z), assigned to the owner.
2. `git checkout -b release/X.Y.Z origin/develop`; set `appVersionName = "X.Y.Z"` in `app/build.gradle.kts` if needed.
3. `verify`, then the full phone checklist (`device-check`); write the results in the PR.
4. PR into `main`: title `[ISSUE-<n>] Release vX.Y.Z`, release notes in the body. The owner merges with a merge commit.
5. After merge, `git fetch origin`, then:
   - `git tag -a vX.Y.Z -m "vX.Y.Z — <name>" origin/main && git push origin vX.Y.Z`
   - `gh release create vX.Y.Z --title "vX.Y.Z — <name>" --notes-file <notes> --verify-tag`
   - `git checkout develop && git pull && git merge --no-ff origin/main && git push origin develop`
6. Close the issue by hand (PRs into `main` do not close issues) and the milestone:
   `gh api -X PATCH repos/alvarorevilla/showscout/milestones/<number> -f state=closed`
   Closed milestones are not found by name; use their number.
