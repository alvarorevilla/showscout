# CLAUDE.md — ShowScout

Repository conventions for any contributor (human or assistant). Details live in [`docs/`](docs/README.md); keep both in sync.

## Project
Android app to search TV shows over the public TVMaze API (search → list → detail). Jetpack Compose, multi-module (feature × layer + core), Hilt, Navigation 3, Retrofit 3 + kotlinx.serialization, Coil.

## Architecture (see `docs/architecture/`)
- 13 modules; dependencies point inward; `:app` is the composition root; `core` never depends on a feature. → [modules](docs/architecture/modules.md)
- Archetype of base classes: `BaseMviViewModel`, `UseCase`, `BaseDataSource`, `BaseRepository`, `InMemoryCache`, `Outcome`, `DataError`. → [archetype](docs/architecture/archetype.md)
- Repository interface in domain, implementation in data. Mappers are extension functions.
- Errors as values: `Outcome<T, DataError>`; `CancellationException` is always rethrown. → [errors](docs/architecture/errors.md)
- MVI with reducer; search through `debounce → distinctUntilChanged → combine(retry) → flatMapLatest`. → [cancellation](docs/architecture/cancellation.md)
- Separate cache data sources over `InMemoryCache` (TTL 5 min, `Mutex`, injected clock). → [cache](docs/architecture/cache.md)
- Feature-owned Navigation 3 entries; assisted injection for arguments. → [navigation](docs/architecture/navigation.md)

## How to write code
- New class or module: **copy its template** from [`docs/templates/`](docs/templates/README.md).
- One public type per file (`XState`, `XEvent`, `XEffect` separate).
- Style and forbidden patterns: [code-style](docs/conventions/code-style.md). UX rules: [ux](docs/conventions/ux.md).

## Tests
TDD, JUnit 4 + MockK + Turbine + coroutines-test, fakes over mocks, `TestTimeSource` for TTL, E2E on emulator with MockWebServer. → [testing](docs/conventions/testing.md)

## Workflow
GitFlow, one issue → one branch → one PR into `develop`, Conventional Commits, commits and PRs authored by the repository owner only (no co-author trailers). No CI: run `./gradlew spotlessCheck detekt testDebugUnitTest koverHtmlReport` before every push. → [git-workflow](docs/conventions/git-workflow.md)
