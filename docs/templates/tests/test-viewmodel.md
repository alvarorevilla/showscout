# Test — ViewModel

`:feature:shows:presentation` · `MainDispatcherRule(StandardTestDispatcher())` from `:core:testing`.

```kotlin
class SearchViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())
    private val repository = FakeShowRepository()
    private val viewModel = SearchViewModel(SearchShowsUseCase(repository))

    @Test
    fun `GIVEN fast typing WHEN debounce elapses THEN searches only the last query`() = runTest {
        backgroundScope.launch { viewModel.state.collect {} }
        viewModel.onEvent(QueryChanged("gi")); advanceTimeBy(100)
        viewModel.onEvent(QueryChanged("girls")); advanceUntilIdle()

        assertEquals(listOf("girls"), repository.searchedQueries)
    }

    @Test
    fun `GIVEN slow previous search WHEN new query THEN only latest results shown`() = runTest {
        repository.searchDelayMs = mapOf("girls" to 2_000L)
        backgroundScope.launch { viewModel.state.collect {} }
        viewModel.onEvent(QueryChanged("girls")); advanceTimeBy(500)
        repository.searchResult = Outcome.Success(listOf(aShow(name = "Gossip Girl")))
        viewModel.onEvent(QueryChanged("gossip")); advanceUntilIdle()

        val content = viewModel.state.value.content as SearchContent.Success
        assertEquals("Gossip Girl", content.shows.single().name)
    }

    @Test
    fun `GIVEN failure WHEN retry THEN searches the same query again`() = runTest {
        repository.searchResult = Outcome.Failure(DataError.Network)
        backgroundScope.launch { viewModel.state.collect {} }
        viewModel.onEvent(QueryChanged("girls")); advanceUntilIdle()

        viewModel.onEvent(SearchEvent.Retry); advanceUntilIdle()

        assertEquals(listOf("girls", "girls"), repository.searchedQueries)
    }
}
```
