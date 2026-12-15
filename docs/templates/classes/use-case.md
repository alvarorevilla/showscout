# Class — use case

`:feature:shows:domain` · pkg `domain.usecase` · implements `UseCase<P, R>`

## Purpose
Holds one business operation and its rules. `SearchShowsUseCase` searches a `SearchQuery` (the value type that
decides when a text is worth searching, [entity](entity.md)); `GetHighlyRatedShowsUseCase` ranks the index;
`GetShowUseCase` loads one show by id. ViewModels depend on use cases, never on repositories.

## Why it is designed this way
- **Implements the archetype `UseCase<P, R>`** (`suspend operator fun invoke(params: P): R`,
  [archetype](../archetype/use-case.md)). Every use case has the same shape and is called like a function
  (`searchShows(query)`); `Unit` is used as `P` when there are no parameters.
- **Business rules live in the domain, not in the UI or the repository.** An operation's rule lives in its use case
  (the ranking of `GetHighlyRatedShowsUseCase`, written with `Outcome.map`); a rule on an input lives in the input's
  type: a text shorter than 2 characters cannot become a `SearchQuery`, so the use case cannot send it and the screen
  asks the same type (`SearchQuery.parse`) to show `TooShort`. *Rejected:* a `String` parameter with the rule here and
  a copy in the screen.
- **Does not catch.** Errors are already values (`Outcome<T, DataError>`) produced by `BaseDataSource`; the use case
  propagates them unchanged. A `try/catch` here would duplicate the mapping and risk swallowing
  `CancellationException`, which would break search cancellation ([errors](../../architecture/errors.md)).
  *Rejected:* use cases that throw domain exceptions — control flow by exceptions is invisible in signatures.
- **Depends on the `ShowRepository` interface**, so tests use `FakeShowRepository` and run instantly.
- **Main-safe without its own dispatcher:** thread switching happens once in `BaseDataSource.safeCall`.
- **Constructor-injected with `@Inject`, no Hilt module needed;** the domain stays free of Android dependencies.

## Rules
- One operation per class, named `<Verb><Noun>UseCase`; implement `UseCase<P, R>` with `R` = `ShowOutcome<T>`.
- Take inputs as domain types that carry their rules (`SearchQuery`), apply the operation's rules with the `Outcome`
  combinators (`map`), then return; never re-validate what the type guarantees.
- No `try/catch`, no `runCatching`, no `withContext`, no Android or UI types.
- Thresholds and limits are named constants.

## Template
```kotlin
/**
 * Searches shows by free text. The rules on the text (normalized, 2 to 100 characters) are
 * [SearchQuery]'s: a query too short to search cannot be built, so it never reaches the repository
 * or the network. *Rejected:* taking a `String` and returning an empty success for a short one,
 * which kept the rule here and a copy of it in the screen. Failures from the repository are
 * propagated untouched; this class never catches.
 */
public class SearchShowsUseCase @Inject constructor(private val repository: ShowRepository) :
    UseCase<SearchQuery, ShowOutcome<List<Show>>> {

    override suspend fun invoke(params: SearchQuery): ShowOutcome<List<Show>> =
        repository.search(params)
}
```
`GetShowUseCase` follows the same shape: `UseCase<Int, ShowOutcome<Show>>` delegating to `repository.getById(params)`;
`GetHighlyRatedShowsUseCase` (`UseCase<Unit, …>`) ranks the index page in the domain.

## How to test it
Instantiate with `FakeShowRepository`, call `invoke` inside `runTest` with `aSearchQuery(text)` and assert the
`Outcome`; the text rules are proven by `SearchQueryTest`. See [test-use-case](../tests/test-use-case.md) and [fake](../tests/fake.md).

## Common mistakes it prevents
- Business rules duplicated in composables or ViewModels and untested.
- Swallowed `CancellationException` or double error mapping from defensive `try/catch`.
- ViewModels coupled to the repository and its caching details.
