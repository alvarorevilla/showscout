# Layer — domain (`:feature:shows:domain`, `:feature:settings:domain`)

## Responsibilities
- Define the feature's model (`Show`) and the contract for getting it (`ShowRepository`).
- Hold business rules: an operation's rule in its use case (the highly rated ranking), a rule on a value in its type
  (`SearchQuery` owns the query's normalization and length rules).
- Nothing else: no Android UI, Retrofit, Compose, serialization or caching.

Why: the domain is the most stable part of the app. Keeping it free of frameworks means a TVMaze schema change, a new cache or a new screen never touches it, and its tests are plain, fast unit tests.

## Allowed dependencies
| May depend on | Must not depend on |
|---|---|
| `:core:architecture:domain` (`Outcome`, `DataError`, `UseCase`) | `:feature:shows:data`, `:feature:shows:presentation` |
| `javax.inject` (`@Inject` constructors) | Retrofit, OkHttp, kotlinx.serialization, Compose, `ViewModel` |
| Kotlin stdlib, coroutines (`Flow` in the settings port) | Any other feature |

## Packages
| Package | Contents |
|---|---|
| `model` | `Show` (immutable data class; essential fields `id`, `name` non-null; `isRunning`), `ShowStatus` (sealed, with `Other(raw)`), `Schedule`, `SearchQuery` (value class, private constructor: `parse` → `Blank` / `TooShort` / `Valid`, `normalize`, `MIN_LENGTH`, `MAX_LENGTH`) |
| `repository` | `ShowRepository` (interface): `search(query: SearchQuery)`, `getIndex()`, `getById(id)` |
| `usecase` | `SearchShowsUseCase`, `GetHighlyRatedShowsUseCase`, `GetShowUseCase` (implement `UseCase<P, R>`) |
| (root) | `typealias ShowOutcome<T> = Outcome<T, DataError>`: the result of every shows operation, beside the packages that use it |

Settings: `ThemeMode` (`System`, `Light`, `Dark`, with the theme rule `isDark(systemDark)`), `AppSettings(themeMode)`,
`SettingsRepository` (`settings: Flow<AppSettings>`, `setThemeMode`), `ObserveSettingsUseCase` (a plain
`operator fun invoke(): Flow<AppSettings>`, decision "Settings observation") and `SetThemeModeUseCase`.

## Rules
- Entities MUST be immutable `data class`es with `val`s only; optional data is nullable, essential data non-null.
- The repository interface MUST live here; its implementation MUST live in data.
- Use cases MUST implement `UseCase<P, R>`, expose a single `invoke`, and be injected with `@Inject constructor`.
- Business rules live in the domain: an operation's rule in its use case (the highly rated ranking), a rule on a value in its type (`SearchQuery`: a text shorter than 2 chars after normalizing cannot become a query, so it never reaches the repository; `Show.isRunning`; `ThemeMode.isDark`; `DataError.isConnectivity`).
- Use cases MUST NOT catch; they propagate the repository `Outcome`.
- Every public function returning data MUST return `ShowOutcome<T>`. The one exception is settings (decision "Preference errors"): a preference failure has a sound fallback and is logged, so its port returns `Flow<AppSettings>` and `Unit`.
- Magic numbers MUST be named constants (`SearchQuery.MIN_LENGTH = 2`).
- Values from the API with a rule attached MUST be typed, not compared as strings in other layers (`ShowStatus`).
- Depends only on `:core:architecture:domain`, `javax.inject` and coroutines.

## Pitfalls
- The module is pure Kotlin/JVM: an `android.*` import does not compile, and `LayerRulesTest` also rejects it.
- Adding UI-formatted fields (e.g. `"2012 · Drama"`) to `Show`: formatting belongs in `ShowUiModel`.
- Adding DTO-shaped fields (`image.medium`) instead of meaningful names (`posterSmallUrl`).
- A use case that only forwards to the repository is fine; do not add logic just to justify it, and do not skip it from the ViewModel.
- Writing the length rules anywhere but `SearchQuery`: it is the one source of truth; the ViewModel calls
  `SearchQuery.parse` to show `TooShort` at once, and the field's cap reads `SearchQuery.MAX_LENGTH`.

## Concurrency and cancellation
- Domain **lets cancellation pass through**: use cases are plain `suspend` functions, never catch, never create scopes and never switch dispatchers.
- Main-safety is not domain's job: `BaseDataSource.safeCall` moves work to IO once, so a use case can be called from the main thread.
→ [cancellation](../architecture/cancellation.md)

## Errors
Domain **propagates** errors: repositories return `Outcome<T, DataError>` and use cases return it unchanged (the highly rated ranking maps a `Success`). No `try/catch`, no exceptions for control flow. → [errors](../architecture/errors.md)

## Enforced by architecture tests
Konsist ([test-architecture](../templates/tests/test-architecture.md)) fails the build when:
- a domain file imports anything from data, presentation, `android.*` or Compose;
- a use case does not implement `UseCase`.
Other rules on this page are checked in review.

## Tests
- `SearchShowsUseCaseTest` with `FakeShowRepository` from `:feature:shows:testing` (plus a MockK mock where the statement asks for one): success propagation, failure propagation, cancellation.
- `SearchQueryTest`: blank, too short, normalized, capped (emoji-safe, no trailing space); `ShowTest`: `isRunning`.
- `GetHighlyRatedShowsUseCaseTest`, `GetShowUseCaseTest`; `ThemeModeTest`, `AppSettingsTest`, `SettingsUseCasesTest` with `FakeSettingsRepository`.

## Related
Templates: [entity](../templates/classes/entity.md) · [use case](../templates/classes/use-case.md) · [repository](../templates/classes/repository.md) · [use-case base](../templates/archetype/use-case.md) · [outcome](../templates/archetype/outcome.md) · tests: [test-use-case](../templates/tests/test-use-case.md) · [fake](../templates/tests/fake.md) · architecture: [errors](../architecture/errors.md) · [modules](../architecture/modules.md)
