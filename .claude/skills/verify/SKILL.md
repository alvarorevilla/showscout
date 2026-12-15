---
name: verify
description: Use before every push and before saying anything is "done" or "green" in ShowScout.
---

# Verify for real
1. Run the check: `./gradlew spotlessCheck detekt detektMain detektTest testDebugUnitTest -Proborazzi.test.verify=true koverVerify koverHtmlReport`.
2. The build cache can replay old results. For the tests you changed, force them: `./gradlew :<module>:testDebugUnitTest --rerun`.
3. Read the results, not only `BUILD SUCCESSFUL`:
   `grep -ho 'tests="[0-9]*" skipped="[0-9]*" failures="[0-9]*" errors="[0-9]*"' <module>/build/test-results/testDebugUnitTest/*.xml`
   The new tests must appear, with 0 failures and 0 skipped.
4. Docs changed? Check relative links resolve and code fences are balanced.
5. Every PR: run `device-check` on the phone.
6. Report what ran and its output. If something was not run, say so.
