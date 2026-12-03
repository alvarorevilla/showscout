# Class — use case

`:feature:shows:domain` · pkg `domain.usecase` · implements `UseCase<P, R>`

## Purpose
Holds one business operation and its rules. `SearchShowsUseCase` decides when a query is worth searching;
`GetShowUseCase` loads one show by id. ViewModels depend on use cases, never on repositories.

## Why it is designed this way
- **Implements the archetype `UseCase<P, R>`** (`suspend operator fun invoke(params: P): R`,
  [archetype](../archetype/use-case.md)). Every use case has the same shape and is called like a function
  (`searchShows(query)`); `Unit` is used as `P` when there are no parameters.
- **Business rules live here, not in the UI or the repository.** A query shorter than 2 characters returns
  `Success(emptyList())` without calling the repository: it saves a request that would produce noise and keeps the
  rule testable in pure JVM. The ViewModel applies the same threshold only to avoid emitting `Loading`.
- **Does not catch.** Errors are already values (`Outcome<T, DataError>`) produced by `BaseDataSource`; the use case
  propagates them unchanged. A `try/catch` here would duplicate the mapping and risk swallowing
  `CancellationException`, which would break search cancellation ([errors](../../architecture/errors.md)).
  *Rejected:* use cases that throw domain exceptions — control flow by exceptions is invisible in signatures.
- **Depends on the `ShowRepository` interface**, so tests use `FakeShowRepository` and run instantly.
- **Main-safe without its own dispatcher:** thread switching happens once in `BaseDataSource.safeCall`.
- **Constructor-injected with `@Inject`, no Hilt module needed;** the domain stays free of Android dependencies.

## Rules
- One operation per class, named `<Verb><Noun>UseCase`; implement `UseCase<P, R>` with `R` = `ShowOutcome<T>`.
- Normalize input (`trim()`), apply rules, then delegate to the repository.
- No `try/catch`, no `runCatching`, no `withContext`, no Android or UI types.
- Thresholds and limits are named constants.

## Template
```kotlin
/** Shortest query worth a request; shorter ones match almost everything. */
private const val MIN_QUERY_LENGTH = 2

/**
 * Searches shows by free text.
 *
 * Business rule: queries shorter than [MIN_QUERY_LENGTH] after trimming are not searched and
 * yield an empty success, so the repository and the network are never called for them.
 * Failures from the repository are propagated untouched; this class never catches.
 */
class SearchShowsUseCase @Inject constructor(
    private val repository: ShowRepository,
) : UseCase<String, ShowOutcome<List<Show>>> {

    override suspend fun invoke(params: String): ShowOutcome<List<Show>> {
        val query = params.trim()
        if (query.length < MIN_QUERY_LENGTH) return Outcome.Success(emptyList())
        return repository.search(query)
    }

}
```
`GetShowUseCase` follows the same shape: `UseCase<Int, ShowOutcome<Show>>` delegating to `repository.getById(params)`.

## How to test it
Instantiate with `FakeShowRepository`, call `invoke` inside `runTest` and assert the `Outcome`; verify short queries
never reach the repository. See [test-use-case](../tests/test-use-case.md) and [fake](../tests/fake.md).

## Common mistakes it prevents
- Business rules duplicated in composables or ViewModels and untested.
- Swallowed `CancellationException` or double error mapping from defensive `try/catch`.
- ViewModels coupled to the repository and its caching details.
