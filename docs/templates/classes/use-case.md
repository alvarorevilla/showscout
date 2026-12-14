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
- Normalize input once (`normalize`: trimmed, single spaces), bound it (`cap`), apply rules, then delegate to the repository.
- No `try/catch`, no `runCatching`, no `withContext`, no Android or UI types.
- Thresholds and limits are named constants.

## Template
```kotlin
/**
 * Any run of white space, Unicode spaces included (`\p{Z}`), so a pasted no-break space counts as
 * a space. *Rejected:* the `(?U)` flag: Android's regex engine does not support it.
 */
private const val WHITESPACE_PATTERN = "[\\s\\p{Z}]+"
private const val SPACE = " "
private val WHITESPACE = Regex(WHITESPACE_PATTERN)

/**
 * Searches shows by free text.
 *
 * Business rule: queries shorter than [MIN_QUERY_LENGTH] after trimming are not searched and yield
 * an empty success, so the repository and the network are never called for them; queries
 * longer than [MAX_QUERY_LENGTH] are cut ([cap]) before the request, never ending in a space.
 * Failures from the repository are propagated untouched; this class never catches.
 */
class SearchShowsUseCase @Inject constructor(private val repository: ShowRepository) :
    UseCase<String, ShowOutcome<List<Show>>> {

    companion object {
        /**
         * Shortest query worth a request; shorter ones match almost everything. Public so the
         * search screen applies the same business rule (TooShort) instead of a copy. Counted in
         * UTF-16 chars, like [MAX_QUERY_LENGTH]: one emoji (a surrogate pair) already counts as 2.
         */
        const val MIN_QUERY_LENGTH = 2

        /**
         * Longest query searched: keeps requests bounded. Applied here by [cap], whatever the
         * caller sends; the search field mirrors it while typing (`SearchQueryCap`).
         */
        const val MAX_QUERY_LENGTH = 100

        /**
         * The one normalization of a query: trimmed, every run of inner white space (Unicode ones
         * included) collapsed to one space. Used here and by the search screen, so both agree on
         * when two texts are the same search.
         */
        fun normalize(query: String): String = query.trim().replace(WHITESPACE, SPACE)

        /**
         * [query] cut to [MAX_QUERY_LENGTH] characters, never splitting a surrogate pair (most
         * emoji) at the limit; an emoji of several code points may lose its last ones. Applied by
         * [invoke] to the normalized query, so requests stay bounded.
         */
        fun cap(query: String): String {
            val capped = query.take(MAX_QUERY_LENGTH)
            val splitsEmoji = capped.length < query.length && capped.last().isHighSurrogate()
            return if (splitsEmoji) capped.dropLast(1) else capped
        }
    }

    override suspend fun invoke(params: String): ShowOutcome<List<Show>> {
        // Cut after normalizing; a cut that ends on a space must not send it.
        val query = cap(normalize(params)).trimEnd()
        if (query.length < MIN_QUERY_LENGTH) return Outcome.Success(emptyList())
        return repository.search(query)
    }
}
```
`GetShowUseCase` follows the same shape: `UseCase<Int, ShowOutcome<Show>>` delegating to `repository.getById(params)`;
`GetTopRatedShowsUseCase` (`UseCase<Unit, …>`) ranks the index page in the domain.

## How to test it
Instantiate with `FakeShowRepository`, call `invoke` inside `runTest` and assert the `Outcome`; verify short queries
never reach the repository. See [test-use-case](../tests/test-use-case.md) and [fake](../tests/fake.md).

## Common mistakes it prevents
- Business rules duplicated in composables or ViewModels and untested.
- Swallowed `CancellationException` or double error mapping from defensive `try/catch`.
- ViewModels coupled to the repository and its caching details.
