# Conventions — code style & static analysis

## Summary
Official Kotlin style, enforced by Spotless + ktlint (formatting), detekt with type resolution (static analysis) and
the Kotlin compiler (progressive mode, warnings as errors).
Style is not debated in review: if the tools pass and the rules below hold, the style is correct.

## Commands
```
./gradlew spotlessApply                               # format (ktlint android_studio style + Compose rules)
./gradlew spotlessCheck detekt detektMain detektTest  # style + static analysis with types (in the pre-push check)
./gradlew compileDebugKotlin -PcomposeReports         # Compose stability reports, in each build/compose-reports
```

## Formatting
- Android Studio style (ktlint `android_studio`, set in build-logic; there is no `.editorconfig`): 4 spaces, 100 columns, no trailing commas, no wildcard imports.
- One public type per file; the file is named after the type (`SearchState.kt`, `SearchEvent.kt`, `SearchEffect.kt`).
- Named constants for every magic number (`DEBOUNCE_MS = 350L`, `SearchQuery.MIN_LENGTH = 2`, `cacheTtl = 5.minutes`), in a `companion object` (public only when another class applies the same rule) or as top-level `private const val`.
- Constant names: `const val` in `SCREAMING_CASE`; a top-level `val` that cannot be `const` (a `Duration`, a `Regex`, a list) in `lowerCamelCase` (`cacheTtl`, `whitespace`, `ratingRange`); Compose values (colors, sizes, fonts) in `PascalCase` (`Amber`, `StarSize`, `Manrope`), as the Compose API guidelines name them.
- Lines of code and KDoc at most 100 columns, test names included: a long name says too much for one test.
- Exhaustive `when` over sealed types without a catch-all `else`.

## Strings and constants
- **No string literals in code, tests included:** every string is a named constant (`const val` in `SCREAMING_CASE`, private to the file or in a dedicated object). The name says what the value is; it is defined once.
- **Two exceptions, where a name adds only noise:** a log message (a literal on a line that calls `.warn(`, `Logger`'s only method: `logger.warn(TAG, "Invalid TVMaze items dropped: $dropped of $size")`) and preview data (files in a `preview` package, numbers passed as named arguments). Each is used once and reads better whole. The log `TAG` stays a constant: it is an identifier, not a message.
- **User-visible text** lives in `res/values/strings.xml`, never in constants.
- Enforced by `StringLiteralRulesTest` (Konsist, every `.kt` file including tests and build-logic): any literal outside a `const val` fails, with file and line. Pure templates of other values (`"$KEY$index"`) are allowed, and so are the two exceptions: a literal on a line that calls `.warn(` (`Logger`'s only method; by convention the tag stays a constant) and files under a `preview` directory of a source set. detekt's `StringLiteralDuplication` also fails on duplicates, except in `**/preview/**`.

## Naming
| Kind | Pattern | Example |
|---|---|---|
| Use case | `VerbNounUseCase` | `SearchShowsUseCase`, `GetHighlyRatedShowsUseCase`, `GetShowUseCase` |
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

- **One name per concept:** a show has a `name` (never a title, also in navigation: `DetailKey.name`,
  `DetailRoute(knownName = …)`); search text is *normalized*, not trimmed; the start screen's list is *highly rated*
  (`GetHighlyRatedShowsUseCase`, `SearchContent.HighlyRated`, `search_highly_rated`); `TvMazeApi` and
  `ShowRemoteDataSource` share `searchShows` / `getShowIndex` / `getShowById`.
- **Events are past-tense facts** (`RetryClicked`, `ShowClicked`); **effects are commands** that do not reuse a domain
  noun (`DisplayMessage`, `NavigateBack`).
- **Booleans:** a flag with an `is` form keeps it wherever it is passed (`isReturning`, `isRunning`, `isDebug`).
- **Log tags:** the logging class's name (`TAG = "ShowRemoteDataSourceImpl"`).
- **String keys:** feature or module prefix and what the text is, no abbreviations (`scout_back`, `search_title`;
  no `cd_` for content descriptions).
- **Fakes:** names say how a value is chosen or counted (`defaultSearchResult`, `searchResultsByQuery`,
  `searchDelayMsByQuery`, `indexRequestCount`, `searchedQueries`).
- **US spelling** in code, comments, docs and strings (behavior, labeled, centered, gray, canceled, canceling). API
  names keep their own spelling (`isCancelled`, `CancellationException`).

## Visibility
- **`public` is never written** (owner decision): it is Kotlin's default, so a declaration is public by leaving the
  modifier out; `PublicModifierRulesTest` fails on a written one (detekt's `RedundantVisibilityModifier` reports nothing
  in the detekt version the project runs). A declaration no other module uses is
  `internal` or `private`. See decision "Visibility modifiers".
- Implementations, mappers, DTO-facing APIs and stateless screens are `internal` unless another module needs them.
- Prefer `val` and immutable collections in public APIs; `MutableStateFlow` / `Channel` stay `private`. Test doubles too:
  they record into a private `MutableList` and expose a `List` copy (`RecordingLogger.warnings`,
  `FakeShowRepository.searchedQueries`).
- **One entry point per presentation module** for `:app`: `showsEntries` for shows; the
  ViewModels, states, events and results are `internal`.
- **Built only where the invariant is checked:** a data class whose `copy()` could pair values wrongly gets an `internal
  constructor` and `@ConsistentCopyVisibility` (`ErrorUi`, built only by `toErrorUi()`).
- **Internal for tests:** a declaration its own module's tests read is `internal` instead of `private` (`buildOkHttpClient`,
  `loggerFor`, `KEY_QUERY`, `ScoutAsyncImageTestTags`): `internal` already keeps it out of other
  modules, so no `@VisibleForTesting` (lint-only, and absent from the JVM modules). One that another module's tests read
  stays public and its KDoc says which (`NetworkJson`, `LOADING_DELAY_MS`, `SearchTestTags`, `DetailTestTags`).
- **Extensions only on receivers they belong to:** a helper for one caller is a plain function (`framePadding(padding)`,
  `lineHeightOf(style)`, `mediumDateText(date)`), not an extension offered on every `PaddingValues`, `TextStyle` or
  `LocalDate`; the test reconnection is a member of `TestNetworkMonitor`.
- **Interfaces only at boundaries**: the repositories (domain ↔ data), the remote data source (to allow a fake) and the ports to platform services (`AppDispatchers`, `NetworkMonitor`, `Logger`, `ImagePreloader`). Use cases, mappers, caches and ViewModels are concrete classes. Hilt modules are interfaces too, for another reason: they only declare `@Binds` functions, with providers in a companion object.
- **Port and adapter naming**: `ShowRepository` (interface, domain) / `ShowRepositoryImpl` (`internal`, data), bound with one `@Binds` line in the data DI module next to the implementation.

## Forbidden
| Pattern | Why | Use instead |
|---|---|---|
| `!!` (anywhere, tests and scripts included; `NotNullAssertionRulesTest`) | Crashes on unexpected null; in tests, an NPE instead of a failure message | `?:`, `requireNotNull` inside `safeCall`, nullable types; in tests `checkNotNull` / `assertNotNull` / `assertIs` |
| `public` (anywhere, tests and scripts included; `PublicModifierRulesTest`) | Kotlin's default: it repeats what the code already says | Leave the modifier out, or narrow to `internal` / `private` |
| `GlobalScope` (`ForbiddenCallsRulesTest`) | Unstructured, never canceled | `viewModelScope` |
| `runBlocking` (`ForbiddenCallsRulesTest`; allowed only in the tests listed in [testing](testing.md)) | Freezes the thread it runs on | `suspend` + coroutines; `runTest` in tests |
| Hardcoded dispatchers in tested classes | Breaks virtual time | `AppDispatchers` |
| `collectAsState` (`ForbiddenCallsRulesTest`) | Collects while in background | `collectAsStateWithLifecycle` |
| `runCatching` in suspend code | Swallows `CancellationException` | `safeCall` / explicit `try` with rethrow |
| Swallowing `CancellationException` | Breaks cancellation | Rethrow it |
| DTOs/entities in the UI | Couples UI to data | `ShowUiModel` |
| Logic inside `@Provides` | Untestable DI | Construct only; logic in classes |
| Work in `ViewModel.init {}` | Runs before the UI observes | `onInitialize()` |
| Hardcoded user-facing text | Scattered, untestable copy; no plurals or placeholders | String resources |

## Compose
- Compose stability: rely on strong skipping and on `compose-stability.conf` (root; `List<_>`, stable when its elements are, `LocalDate`, `LocalTime`,
  `DataError`: types from modules the Compose compiler does not compile, never mutated here). Add `@Immutable` only when
  the compiler reports an unstable type that reaches a composable (`-PcomposeReports`); a new foreign type that is
  immutable goes in the file instead.
- Every composable that emits UI takes `modifier: Modifier = Modifier` as the first optional parameter.
- Previews: one per state, light and dark where colors matter.

## Comments
- **KDoc states intent in 1–3 lines**, and only where the name and signature do not already say it: a KDoc that
  restates the name goes, and obvious private helpers get none. A reader skims any file and sees its intent in seconds.
- **Rejected alternatives never go in code** (KDoc or comments); they live in docs, mainly
  [decisions](../architecture/decisions.md). A KDoc may end with `See decision "X".` when the reason is not obvious.
- **Inline `//` comments only for a non-obvious why**, in one line where possible. The guard labels stay as written:
  `// required by the brief: …` marks what the statement asks for, `// hardening: …` a protection beyond it.
- Tests: one KDoc line per class saying what it proves; a test's name is its documentation. A comment explains only a
  non-obvious setup, in one line.
- No commented-out code; no `TODO` without an issue number.

## Pitfalls
- Suppressing a detekt rule with `@Suppress` instead of fixing it requires a comment with the reason.
- Running only `spotlessApply` and forgetting `detekt`: run the full pre-push check from [git-workflow](git-workflow.md).
- Running `detekt` alone: it reads sources without types, so the coroutine, return-value and nullability rules only
  run in `detektMain` and `detektTest`.

## Related
[testing](testing.md) · [ux](ux.md) · [git-workflow](git-workflow.md) · [decisions](../architecture/decisions.md)
