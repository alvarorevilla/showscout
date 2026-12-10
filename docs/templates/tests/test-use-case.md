# Test — Use case

Location: `:feature:shows:domain/src/test` · tools: JUnit4, coroutines-test (`runTest`), MockK (interaction tests), `FakeShowRepository`

## What it proves
`SearchShowsUseCase` holds the business rules of a search and nothing else ([use case](../classes/use-case.md)):
- A valid query returns exactly what the repository returns, **success and failure alike** (use cases do not catch or rewrite errors, see [errors](../../architecture/errors.md)).
- A query shorter than two characters after trimming returns an empty success **without calling the repository** (no network for "f").
- The query handed to the repository is **trimmed** and **capped** at 100 characters (a 101-character query reaches it as its first 100), and never ends in a space after the cut.
- A `CancellationException` coming from below is propagated, never turned into an `Outcome.Failure`.

## Why it is written this way
- **Fake first**: `FakeShowRepository` gives a configurable `Outcome` and records `searchedQueries`, so most cases assert on returned values and recorded state, not on interactions. These tests survive refactors that do not change behaviour.
- **MockK tests** verify the interaction itself (`coVerify` that `search("from")` is called exactly once with the trimmed value). Every use-case test has them (`GetShowUseCaseTest`, `GetTopRatedShowsUseCaseTest` too: delegation once with the right argument, the repository's failure returned unchanged), so the domain is proven against a mocked repository, not only a fake. This is the convention: MockK only where the interaction *is* the requirement ([testing conventions](../../conventions/testing.md)).
- **`runTest`** because `invoke` is `suspend`; no dispatcher rule is needed, the use case does not launch coroutines.
- **Failures are asserted by equality** on `Outcome.Failure(DataError.X)`, so a use case that swallowed or re-mapped an error would fail the test.
- **Cancellation**: the repository mock throws `CancellationException`; `assertFailsWith` proves the use case contains no `try/catch` or `runCatching` that would convert it.
- **Names** follow `` `GIVEN … WHEN … THEN …` `` and bodies are split with `// Given // When // Then`.

## Template
```kotlin
class SearchShowsUseCaseTest {
    private val repository = FakeShowRepository()
    private val useCase = SearchShowsUseCase(repository)

    @Test
    fun `GIVEN repository returns shows WHEN invoke THEN returns them`() = runTest {
        // Given
        repository.searchResult = Outcome.Success(listOf(aShow()))
        // When
        val result = useCase(QUERY)
        // Then
        assertEquals(Outcome.Success(listOf(aShow())), result)
    }

    @Test
    fun `GIVEN repository fails WHEN invoke THEN propagates the same failure`() = runTest {
        // Given
        repository.searchResult = Outcome.Failure(DataError.RateLimited)
        // When
        val result = useCase(QUERY)
        // Then
        assertEquals(Outcome.Failure(DataError.RateLimited), result)
    }

    @Test
    fun `GIVEN query shorter than two chars WHEN invoke THEN empty without calling repository`() = runTest {
        // When
        val result = useCase(ONE_CHAR_QUERY)
        // Then
        assertEquals(Outcome.Success(emptyList<Show>()), result)
        assertTrue(repository.searchedQueries.isEmpty())
    }

    @Test
    fun `GIVEN padded query WHEN invoke THEN repository receives it trimmed`() = runTest {
        // When
        useCase(PADDED_QUERY)
        // Then
        assertEquals(listOf(QUERY), repository.searchedQueries)
    }

    @Test
    fun `GIVEN valid query WHEN invoke THEN repository search is called once with trimmed query`() = runTest {
        // Given
        val repository = mockk<ShowRepository>()
        coEvery { repository.search(any()) } returns Outcome.Success(emptyList())
        // When
        SearchShowsUseCase(repository)(PADDED_QUERY)
        // Then
        coVerify(exactly = 1) { repository.search(QUERY) }
        confirmVerified(repository)
    }

    @Test
    fun `GIVEN repository is cancelled WHEN invoke THEN CancellationException propagates`() = runTest {
        // Given
        val repository = mockk<ShowRepository>()
        coEvery { repository.search(any()) } throws CancellationException(CANCELLED_MESSAGE)
        // When / Then
        assertFailsWith<CancellationException> { SearchShowsUseCase(repository)(QUERY) }
    }

    private companion object {
        const val QUERY = "from"
        const val PADDED_QUERY = "  $QUERY  "
        const val ONE_CHAR_QUERY = " f "
        const val CANCELLED_MESSAGE = "cancelled"
    }
}
```

## Checklist of cases
- Valid query → repository success is returned unchanged.
- Valid query → repository failure (`Network`, `RateLimited`, `Server`, `Unknown`) is returned unchanged.
- Blank or one-character query (after trim) → `Outcome.Success(emptyList())`, repository not called.
- Exactly two characters → repository is called (boundary of `MIN_QUERY_LENGTH`).
- Padded query → repository receives the trimmed value.
- One MockK test: `coVerify(exactly = 1)` on the interaction, `confirmVerified` for no extra calls.
- `CancellationException` is propagated, never wrapped in `Outcome.Failure`.
