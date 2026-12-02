# Conventions — git workflow

- **GitFlow:** `main` (releases, tagged) · `develop` (integration) · `feature/<issue>-<slug>` · `bugfix/<issue>-<slug>` · `release/<version>`.
- **One issue → one branch → one PR** into `develop`. Releases merge `release/x.y.z` into `main` and are tagged `vx.y.z`.
- **Conventional Commits** in English: `feat(data): add show search cache`, `test(domain): cover search use case`, `docs: …`, `chore: …`.
- Commits and PRs are authored by the repository owner only; no co-author trailers.
- **No CI:** before every push, run locally and push only when green:

```
./gradlew spotlessCheck detekt testDebugUnitTest koverHtmlReport
```
