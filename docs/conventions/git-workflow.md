# Conventions — git workflow

## Summary
GitFlow with one issue → one branch → one PR into `develop`, Conventional Commits in English, and a local pre-push check (there is no CI).
Commits and PRs are authored by the repository owner only; no co-author trailers.

## Branches
| Branch | Purpose | Created from | Merges into |
|---|---|---|---|
| `main` | Released code, tagged `vx.y.z` | — | — |
| `develop` | Integration | `main` | `release/*` |
| `feature/issue-<n>-<slug>` | New functionality | `develop` | `develop` |
| `bugfix/issue-<n>-<slug>` or `fix/issue-<n>-<slug>` | Fix on `develop` | `develop` | `develop` |
| `refactor/issue-<n>-<slug>` | Refactors and review fixes | `develop` | `develop` |
| `docs/issue-<n>-<slug>` | Documentation only | `develop` | `develop` |
| `release/<version>` | Stabilize a release | `develop` | `main` (tag) and back into `develop` |

Naming: `<issue>` is the issue number, `<slug>` is kebab-case, short and descriptive.
Examples: `feature/issue-12-search-screen`, `bugfix/issue-27-stale-search-results`, `refactor/issue-99-review-fixes`, `docs/issue-21-error-handling`, `release/0.2.0`.

Branches are created **from the issue** (`gh issue develop <n> --name <branch> --base develop`), so GitHub lists them in the issue's *Development* section and links the PR automatically. `develop` is the default branch on GitHub, so merged PRs close their issue.

**Every PR comes from an issue.** No issue, no branch, no PR. Releases too: each release has its own issue (e.g. "release v0.2.0").

## Commits — Conventional Commits
Format: `type(scope): summary` — imperative, lower case, no trailing period, ≤ 72 chars. Body (optional) explains *why*.

| Type | Use for |
|---|---|
| `feat` | New behavior |
| `fix` | Bug fix |
| `test` | Tests only (TDD: comes before the matching `feat`/`fix`) |
| `refactor` | Behavior-preserving change |
| `docs` | Documentation only |
| `build` | Gradle, convention plugins, version catalog |
| `chore` | Maintenance with no code impact |

Scopes: `domain`, `data`, `presentation`, `core`, `app`, `build`, `docs` (or a module name).

Examples:
```
test(domain): cover search use case min query length
feat(domain): add search shows use case
test(data): cover show search cache ttl
feat(data): add show search cache
fix(presentation): ignore results from canceled searches
docs: explain cancellation pipeline
build: add kover convention plugin
```

## Versioning and releases
- **Semantic Versioning.** Below `1.0.0` the project is in development; `1.0.0` is the delivery of the technical test.
- **One milestone per phase**, closed by a release:

| Version | Phase | Issues |
|---|---|---|
| `v0.1.0` | Foundation: docs, `CLAUDE.md`, code and GitHub templates | — |
| `v0.2.0` | Scaffolding: modules, convention plugins, quality tooling, architecture tests | #1, #2 |
| `v0.3.0` | Core archetype: domain, testing, data, MVI, network | #3–#7 |
| `v0.4.0` | Shows domain and data: search, cache, repository | #8–#10 |
| `v0.5.0` | UI: design system, search, detail, navigation, E2E | #11–#15 |
| `v0.6.0` | Highly rated shows on the start screen, brand, theme switch, skeletons, polish | #57–#74 |
| `v1.0.0` | Delivery: cancellation at the keystroke, cache clock and size, docs, final README and release | #16, #56, #79–#125 |
| `v1.0.1` | Final review: domain types, one owner of the search text, cleanup, strict build, image memory, reliability, accessibility, docs that match the code, final audit fixes, poster decoded once, process files archived | #127, #129–#132, #137–#140, #145–#148 |
| `v1.1.0` | Clarity: theme follows the system, KDoc states intent, guards labeled in code, tests prove their names, cache end to end | #154–#156, #159, #160, #170–#172, #176 |
| `v1.1.1` | Review fixes: README states who cancels, decisions trimmed, retry rule in one module, dead code removed, packages by role, plain literals in logs and previews | #180–#182, #186, #187, #192, #194 |
| `v1.1.2` | Final review fixes: use-case tests on mocked repositories, no test-only member in the detail, a newer message replaces the snackbar, docs aligned with the code | #196, #198 |
| `v1.1.3` | Design tokens and shared helpers: spacing and corners in `ScoutTheme`, skeleton line and loading announcement in the design system, shared test fixtures and rule helpers | #203, #205 |
| `v1.1.4` | README: straight to the build, and where the brief's core lives | #210 |

- **Before releasing:** the device checklist in [testing](testing.md#verification-on-a-physical-device) is run on a real phone and its result written in the release PR.
- **Release flow:** `release/x.y.z` from `develop` → version bump and release notes → merge into `main` and back into `develop` → tag `vx.y.z` on `main`.
- Every tag is a stable point: it compiles and the pre-push check is green.

## Pull requests
1. Create the issue with its SDD spec (requirements + GIVEN/WHEN/THEN scenarios); create the branch from the issue.
2. **Test first:** commit the failing tests for the issue's scenarios (`test(...)`, red).
3. **Code second:** commit the implementation (`feat(...)` / `fix(...)`, green), in small steps.
4. Run the pre-push check (below); push only when green. Every PR is also checked on the phone ([device check](testing.md#verification-on-a-physical-device)).
5. Open one PR into `develop`, assigned to the repository owner. **Title: `[ISSUE-<number>] <description>`**; body from the PR template with every checkbox ticked only after it was verified. The issue is linked through its branch (no `Closes #`), and closes when the PR is merged.
6. Update the docs in the same PR when a rule or decision changes.
7. Merge after self-review; delete the branch.

Releases: issue "release vx.y.z" → branch `release/x.y.z` from `develop` → PR `[ISSUE-<number>] Release vx.y.z` into `main` → tag `vx.y.z` → merge back into `develop`.

## Pre-push check (no CI)
```
./gradlew spotlessCheck detekt detektMain detektTest testDebugUnitTest -Proborazzi.test.verify=true koverVerify koverHtmlReport
```
Run before every push and push only when green. Then check the PR on the connected phone as in [testing](testing.md#verification-on-a-physical-device) (E2E tests included when the PR has them).

## Rules
- MUST follow one issue → one branch → one PR into `develop`.
- MUST use Conventional Commits in English.
- Commits and PRs MUST be authored by the repository owner only; MUST NOT include `Co-authored-by` or similar trailers.
- MUST NOT push to `main` or `develop` directly.
- MUST NOT push with a failing pre-push check.
- MUST NOT commit secrets, local config, or build outputs.

## Pitfalls
- Mixing unrelated changes in one PR makes it hard to review and revert; open another issue.
- Skipping the check "because it's only docs": the check is fast and protects `develop`.
- Branching from a stale `develop` causes avoidable conflicts; pull first.

## Related
[testing](testing.md) · [code-style](code-style.md) · [decisions](../architecture/decisions.md)
