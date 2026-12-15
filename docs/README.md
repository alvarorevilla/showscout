# Documentation

ShowScout documentation for contributors and reviewers. Every doc states the **why**, the **rules** (MUST / MUST NOT) and the **pitfalls**.
When code and docs disagree, fix one of them in the same PR.

## Start here
1. [architecture/overview](architecture/overview.md) — the big picture in five minutes.
2. [architecture/modules](architecture/modules.md) — where code lives and what may depend on what.
3. [architecture/archetype](architecture/archetype.md) — the base classes every feature reuses.
4. [architecture/data-flow](architecture/data-flow.md) — one search, end to end.
5. The layer doc for the code you are touching: [domain](layers/domain.md) · [data](layers/data.md) · [presentation](layers/presentation.md).
6. [conventions/testing](conventions/testing.md) and [conventions/git-workflow](conventions/git-workflow.md) before your first commit.
7. The matching template in [templates](templates/README.md) before writing any new class or module.

## Requirements
[requirements](requirements.md): every requirement of the statement, where it is solved and the test that proves it.
[screenshots](screenshots.md): every screen in light and dark, from the screenshot tests, and what the app does beyond the statement.

## Architecture
| Doc | What you learn |
|---|---|
| [overview](architecture/overview.md) | Goals, layers, and the reading order for the rest |
| [modules](architecture/modules.md) | The 18 modules, their types, the dependency graph and why it is split this way |
| [archetype](architecture/archetype.md) | `BaseMviViewModel`, `UseCase`, `BaseDataSource`, `BaseRepository`, `InMemoryCache`, `Outcome`, `DataError`, `AppDispatchers`, `NetworkMonitor`, `Logger`, `ErrorUi` |
| [data-flow](architecture/data-flow.md) | How a keystroke becomes a request, a cached result and a new state |
| [cancellation](architecture/cancellation.md) | `flatMapLatest` pipeline, debounce, retry, and why stale results never appear |
| [cache](architecture/cache.md) | Three cache data sources (search, detail, start-screen index) over `InMemoryCache`: TTL 5 min, at most 50 entries, `Mutex`, injected `TimeSource` |
| [errors](architecture/errors.md) | `Outcome<T, DataError>`, exception mapping in `safeCall`, error → message |
| [navigation](architecture/navigation.md) | Navigation 3, feature-owned entries, assisted injection of the show id |
| [decisions](architecture/decisions.md) | Every decision with its reason and the rejected alternative |

## Layers
| Doc | What you learn |
|---|---|
| [domain](layers/domain.md) | Entities, repository contract, use cases and their business rules |
| [data](layers/data.md) | API, DTOs, mappers, remote/cache data sources, repository implementation, Hilt module |
| [presentation](layers/presentation.md) | MVI contract (State / Event / Effect / reducer), routes and screens, UI models |

## Conventions
| Doc | What you learn |
|---|---|
| [code-style](conventions/code-style.md) | Formatting, naming, forbidden patterns, Spotless/ktlint/detekt commands |
| [testing](conventions/testing.md) | Test pyramid, which test proves which requirement, fakes, virtual time, E2E |
| [git-workflow](conventions/git-workflow.md) | GitFlow branches, Conventional Commits, PR flow, the local pre-push check |
| [ux](conventions/ux.md) | Screen states, accessibility checklist, i18n rules, theme |

## Templates
| Doc | What you learn |
|---|---|
| [templates](templates/README.md) | Copy-ready code for every base class, feature class, test and module type |

## Quick reference
```
./gradlew spotlessApply      # format
./gradlew spotlessCheck detekt detektMain detektTest testDebugUnitTest -Proborazzi.test.verify=true koverVerify koverHtmlReport
                             # pre-push check (no CI)
./gradlew connectedDebugAndroidTest                                # E2E on the connected phone
./gradlew installDebug                                             # run the app
```

## Rules for these docs
- Keep names identical to the code and templates; rename both together.
- A changed decision MUST update [decisions](architecture/decisions.md) and the affected doc in the same PR.
- Use relative links only, and keep each doc short and scannable.
