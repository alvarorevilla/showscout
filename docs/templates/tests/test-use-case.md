# Test — Use case

Location: `:feature:shows:domain/src/test` · tools: JUnit4, coroutines-test (`runTest`), MockK (interaction tests), `FakeShowRepository`

## What it proves
`SearchShowsUseCase` searches a `SearchQuery` and nothing else ([use case](../classes/use-case.md)):
- A query returns exactly what the repository returns, **success and failure alike** (use cases do not catch or rewrite errors, see [errors](../../architecture/errors.md)).
- The repository receives the query unchanged (normalized by its type).
- A `CancellationException` coming from below is propagated, never turned into an `Outcome.Failure`.

`SearchQueryTest` proves the text rules: a blank text is `Blank`, one character is `TooShort` (so "f" never becomes a
request), and a valid text is **trimmed**, single-spaced and **capped** at 100 characters (a 101-character text keeps
its first 100), never ending in a space after the cut and never splitting an emoji.

## Why it is written this way
- **Fake first**: `FakeShowRepository` gives a configurable `Outcome` and records `searchedQueries`, so most cases assert on returned values and recorded state, not on interactions. These tests survive refactors that do not change behavior.
- **MockK tests** verify the interaction itself (`coVerify` that `search(aSearchQuery("from"))` is called exactly once with that query). Every use-case test has them (`GetShowUseCaseTest`, `GetHighlyRatedShowsUseCaseTest` too: delegation once with the right argument, the repository's failure returned unchanged), so the domain is proven against a mocked repository, not only a fake. This is the convention: MockK only where the interaction *is* the requirement ([testing conventions](../../conventions/testing.md)).
- **`runTest`** because `invoke` is `suspend`; no dispatcher rule is needed, the use case does not launch coroutines.
- **Failures are asserted by equality** on `Outcome.Failure(DataError.X)`, so a use case that swallowed or re-mapped an error would fail the test.
- **Cancellation**: the repository mock throws `CancellationException`; `assertFailsWith` proves the use case contains no `try/catch` or `runCatching` that would convert it.
- **Names** follow `` `GIVEN … WHEN … THEN …` `` and bodies are split with `// Given // When // Then`.

## Template
```kotlin
/**
 * The search operation, with a fake and with a MockK mock of the repository. The rules on the text
 * (normalization, limits) are `SearchQuery`'s and tested there: a query reaching the use case is
 * already one worth a request.
 */
class SearchShowsUseCaseTest {

    private val repository = FakeShowRepository()
    private val searchShows = SearchShowsUseCase(repository)

    @Test
    fun `GIVEN the repository returns shows WHEN searching THEN they are returned`() = runTest {
        // Given
        val shows = listOf(aShow())
        repository.defaultSearchResult = Outcome.Success(shows)

        // When
        val result = searchShows(aSearchQuery(QUERY))

        // Then
        assertEquals(Outcome.Success(shows), result)
    }

    @Test
    fun `GIVEN a parsed padded query WHEN searching THEN the repository receives it normalized`() =
        runTest {
            // When
            searchShows(aSearchQuery(SPACED_QUERY))

            // Then
            assertEquals(listOf(NORMALIZED_QUERY), repository.searchedQueries)
        }

    @Test
    fun `GIVEN a repository failure WHEN searching THEN the same failure is returned`() = runTest {
        // Given
        repository.defaultSearchResult = Outcome.Failure(DataError.Network)

        // When
        val result = searchShows(aSearchQuery(QUERY))

        // Then
        assertEquals(Outcome.Failure(DataError.Network), result)
    }

    @Test
    fun `GIVEN a valid query WHEN invoked THEN the mock is called once with that query`() =
        runTest {
            // Given
            val query = aSearchQuery(PADDED_QUERY)
            val mockedRepository = mockk<ShowRepository>()
            coEvery { mockedRepository.search(query) } returns Outcome.Success(emptyList())

            // When
            SearchShowsUseCase(mockedRepository)(query)

            // Then
            coVerify(exactly = 1) { mockedRepository.search(aSearchQuery(QUERY)) }
            confirmVerified(mockedRepository)
        }

    @Test
    fun `GIVEN the search is cancelled WHEN invoked THEN the cancellation propagates`() = runTest {
        // Given: cancellation (a newer query) reaches the use case from the repository
        val query = aSearchQuery(QUERY)
        val mockedRepository = mockk<ShowRepository>()
        coEvery { mockedRepository.search(query) } throws CancellationException(CANCELLED)

        // When
        val thrown = assertFailsWith<CancellationException> {
            SearchShowsUseCase(mockedRepository)(query)
        }

        // Then: never swallowed into a Failure (use cases do not catch), and not retried
        assertEquals(CANCELLED, thrown.message)
        coVerify(exactly = 1) { mockedRepository.search(query) }
        confirmVerified(mockedRepository)
    }

    private companion object {
        const val SPACED_QUERY = "  the   office "
        const val NORMALIZED_QUERY = "the office"
        const val QUERY = "from"
        const val PADDED_QUERY = "  from  "
        const val CANCELLED = "superseded by a newer query"
    }
}
```

## Checklist of cases
- Query → repository success is returned unchanged; a padded query reaches the repository normalized.
- Query → repository failure is returned unchanged (the same `Outcome.Failure`).
- `SearchQueryTest`: blank → `Blank`; one character (after trim) → `TooShort`; exactly two → `Valid` (boundary of
  `SearchQuery.MIN_LENGTH`); padded, Unicode-spaced and over-long texts → normalized and capped.
- MockK tests: `coVerify(exactly = 1)` on the interaction, `confirmVerified` for no extra calls.
- `CancellationException` is propagated, never wrapped in `Outcome.Failure`.
