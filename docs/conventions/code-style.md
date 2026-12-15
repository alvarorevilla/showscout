# Conventions — code style & static analysis

## Summary
Official Kotlin style, enforced by Spotless + ktlint (formatting) and detekt with Compose rules (static analysis).
Style is not debated in review: if the tools pass and the rules below hold, the style is correct.

## Commands
```
./gradlew spotlessApply                 # format in place (ktlint android_studio style + Compose rules)
./gradlew spotlessCheck detekt          # verify style + static analysis (part of the pre-push check)
```

## Formatting
- Android Studio style (ktlint `android_studio`, set in build-logic; there is no `.editorconfig`): 4 spaces, 100 columns, no trailing commas, no wildcard imports.
- One public type per file; the file is named after the type (`SearchState.kt`, `SearchEvent.kt`, `SearchEffect.kt`).
- Named constants for every magic number (`DEBOUNCE_MS = 350L`, `SearchQuery.MIN_LENGTH = 2`, `CACHE_TTL = 5.minutes`), in a `companion object` (public only when another class applies the same rule) or as top-level `private const val`.
- Exhaustive `when` over sealed types without a catch-all `else`.

## Strings and constants
- **No string literals in code, tests included:** every string is a named constant (`const val` in `SCREAMING_CASE`, private to the file or in a dedicated object). The name says what the value is; it is defined once.
- **User-visible text** lives in `res/values/strings.xml`, never in constants.
- Enforced by `StringLiteralRulesTest` (Konsist, every `.kt` file including tests and build-logic): any literal outside a `const val` fails, with file and line. Pure templates of other values (`"$KEY$index"`) are allowed. detekt's `StringLiteralDuplication` also fails on duplicates.

## Naming
| Kind | Pattern | Example |
|---|---|---|
| Use case | `VerbNounUseCase` | `SearchShowsUseCase`, `GetTopRatedShowsUseCase`, `GetShowUseCase` |
| Repository | `XRepository` / `XRepositoryImpl` | `ShowRepository`, `ShowRepositoryImpl` |
| Data sources | `XRemoteDataSource(Impl)`, `XYCacheDataSource` | `ShowSearchCacheDataSource` |
| DTO | `XDto` | `ShowDto`, `SearchResultDto` |
| MVI | `XState`, `XContent`, `XEvent`, `XEffect`, `XViewModel` | `SearchContent` |
| Compose | `XRoute` (stateful), `XScreen` (stateless) | `SearchRoute`, `SearchScreen` |
| Navigation | `XKey`, `xEntries` | `DetailKey`, `showsEntries` |
| Mappers | `toDomain()`, `toUiModel()`, `toDetailUiModel()` | `ShowDto.toDomain()` |
| Test doubles | `FakeX`, fixtures `aX(...)` | `FakeShowRepository`, `aShow()` |
| Design system | `Scout` + Material name | `ScoutButton`, `ScoutTopAppBar`, `ScoutSearchField`, `ScoutAsyncImage`, `ScoutTheme`, `ScoutIcons` |
| Screen states (`:core:ui`) | `Scout` + state | `ScoutEmpty`, `ScoutError` |
| Loading skeletons (feature) | composable + `Skeleton`, in the same file | `ShowRowSkeleton` next to `ShowRow` |

## Visibility
- Implementations, mappers, DTO-facing APIs and stateless screens are `internal` unless another module needs them.
- Prefer `val` and immutable collections in public APIs; `MutableStateFlow` / `Channel` stay `private`.
- **Interfaces only at boundaries**: the repositories (domain ↔ data), the remote data source (to allow a fake) and the ports to platform services (`AppDispatchers`, `NetworkMonitor`, `Logger`, `ImagePreloader`). Use cases, mappers, caches and ViewModels are concrete classes.
- **Port and adapter naming**: `ShowRepository` (interface, domain) / `ShowRepositoryImpl` (`internal`, data), bound with one `@Binds` line in the data DI module next to the implementation.

## Forbidden
| Pattern | Why | Use instead |
|---|---|---|
| `!!` (anywhere, tests and scripts included; `NotNullAssertionRulesTest`) | Crashes on unexpected null; in tests, an NPE instead of a failure message | `?:`, `requireNotNull` inside `safeCall`, nullable types; in tests `checkNotNull` / `assertNotNull` / `assertIs` |
| `GlobalScope` | Unstructured, never cancelled | `viewModelScope` |
| `runBlocking` on main | Freezes the UI | `suspend` + coroutines |
| Hardcoded dispatchers in tested classes | Breaks virtual time | `AppDispatchers` |
| `collectAsState` | Collects while in background | `collectAsStateWithLifecycle` |
| `runCatching` in suspend code | Swallows `CancellationException` | `safeCall` / explicit `try` with rethrow |
| Swallowing `CancellationException` | Breaks cancellation | Rethrow it |
| DTOs/entities in the UI | Couples UI to data | `ShowUiModel` |
| Logic inside `@Provides` | Untestable DI | Construct only; logic in classes |
| Work in `ViewModel.init {}` | Runs before the UI observes | `onInitialize()` |
| Hardcoded user-facing text | Scattered, untestable copy; no plurals or placeholders | String resources |

## Compose
- Compose stability: rely on strong skipping; add `@Immutable` only when the compiler reports an unstable type.
- Every composable that emits UI takes `modifier: Modifier = Modifier` as the first optional parameter.
- Previews: one per state, light and dark where colors matter.

## Comments
- KDoc only on public archetype APIs and non-obvious decisions; explain *why*, not *what*.
- No commented-out code; no `TODO` without an issue number.

## Pitfalls
- Suppressing a detekt rule with `@Suppress` instead of fixing it requires a comment with the reason.
- Running only `spotlessApply` and forgetting `detekt`: run the full pre-push check from [git-workflow](git-workflow.md).

## Related
[testing](testing.md) · [ux](ux.md) · [git-workflow](git-workflow.md) · [decisions](../architecture/decisions.md) · [templates](../templates/README.md)
