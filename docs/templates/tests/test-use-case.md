# Test — use case

```kotlin
class SearchShowsUseCaseTest {
    private val repository = FakeShowRepository()
    private val useCase = SearchShowsUseCase(repository)

    @Test
    fun `GIVEN repository returns shows WHEN invoke THEN returns them`() = runTest {
        repository.searchResult = Outcome.Success(listOf(aShow()))

        val result = useCase("girls")

        assertEquals(Outcome.Success(listOf(aShow())), result)
    }

    @Test
    fun `GIVEN query shorter than two chars WHEN invoke THEN empty without calling repository`() = runTest {
        val result = useCase(" g ")

        assertEquals(Outcome.Success(emptyList<Show>()), result)
        assertTrue(repository.searchedQueries.isEmpty())
    }
}
```
