# Conventions — git workflow

## Summary
GitFlow with one issue → one branch → one PR into `develop`, Conventional Commits in English, and a local pre-push check (there is no CI).
Commits and PRs are authored by the repository owner only; no co-author trailers.

## Branches
| Branch | Purpose | Created from | Merges into |
|---|---|---|---|
| `main` | Released code, tagged `vx.y.z` | — | — |
| `develop` | Integration | `main` | `release/*` |
| `feature/<issue>-<slug>` | New functionality | `develop` | `develop` |
| `bugfix/<issue>-<slug>` | Fix on `develop` | `develop` | `develop` |
| `docs/<issue>-<slug>` | Documentation only | `develop` | `develop` |
| `release/<version>` | Stabilize a release | `develop` | `main` (tag) and back into `develop` |

Naming: `<issue>` is the issue number, `<slug>` is kebab-case, short and descriptive.
Examples: `feature/12-show-search-cache`, `bugfix/27-stale-search-results`, `docs/21-error-handling`, `release/0.2.0`.

**Every PR comes from an issue.** No issue, no branch, no PR. Releases too: each release has its own issue (e.g. "release v0.2.0").

## Commits — Conventional Commits
Format: `type(scope): summary` — imperative, lower case, no trailing period, ≤ 72 chars. Body (optional) explains *why*.

| Type | Use for |
|---|---|
| `feat` | New behaviour |
| `fix` | Bug fix |
| `test` | Tests only (TDD: comes before the matching `feat`/`fix`) |
| `refactor` | Behaviour-preserving change |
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
fix(presentation): ignore results from cancelled searches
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
| `v1.0.0` | Delivery: final README and release | #16 |

- **Before releasing:** the device checklist in [testing](testing.md#verification-on-a-physical-device) is run on a real phone and its result written in the release PR.
- **Release flow:** `release/x.y.z` from `develop` → version bump and release notes → merge into `main` and back into `develop` → tag `vx.y.z` on `main`.
- Every tag is a stable point: it compiles and the pre-push check is green.

## Pull requests
1. Create the issue; branch `feature/<issue>-<slug>` from an up-to-date `develop`.
2. Commit in small steps: `test(...)` then `feat(...)` / `fix(...)`.
3. Run the pre-push check (below); push only when green.
4. Open one PR into `develop`. **Title: `[ISSUE-<number>] <description>`** (e.g. `[ISSUE-12] Search screen with cancellable search`); body: what, why, how it was tested, and `Closes #<issue>`.
5. Update docs/templates in the same PR when a rule or decision changes.
6. Merge after self-review; delete the branch.

Releases: issue "release vx.y.z" → branch `release/x.y.z` from `develop` → PR `[ISSUE-<number>] Release vx.y.z` into `main` → tag `vx.y.z` → merge back into `develop`.

## Pre-push check (no CI)
```
./gradlew spotlessCheck detekt testDebugUnitTest -Proborazzi.test.verify=true koverHtmlReport
```
Run before every push and push only when green. For UI or navigation changes also run `./gradlew connectedDebugAndroidTest` on an emulator.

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
