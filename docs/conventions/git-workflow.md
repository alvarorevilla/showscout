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
| `release/<version>` | Stabilize a release | `develop` | `main` (tag) and back into `develop` |

Naming: `<issue>` is the issue number, `<slug>` is kebab-case, short and descriptive.
Examples: `feature/12-show-search-cache`, `bugfix/27-stale-search-results`, `release/1.0.0`.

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

## Pull requests
1. Create the issue; branch `feature/<issue>-<slug>` from an up-to-date `develop`.
2. Commit in small steps: `test(...)` then `feat(...)` / `fix(...)`.
3. Run the pre-push check (below); push only when green.
4. Open one PR into `develop`. Title in Conventional Commit format; body: what, why, how it was tested, and `Closes #<issue>`.
5. Update docs/templates in the same PR when a rule or decision changes.
6. Merge after self-review; delete the branch.

Releases: branch `release/x.y.z` from `develop`, merge into `main`, tag `vx.y.z`, merge back into `develop`.

## Pre-push check (no CI)
```
./gradlew spotlessCheck detekt testDebugUnitTest koverHtmlReport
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
