# Test — ViewModel (`SearchViewModel`)

Location: `:feature:shows:presentation/src/test` · tools: JUnit4, coroutines-test (`StandardTestDispatcher`, `advanceTimeBy`, `backgroundScope`), Turbine, `MainDispatcherRule`, `FakeShowRepository`

## What it proves
The search pipeline (a `StateFlow` of loads → `flatMapLatest`, debounce inside a typed load) and the reducer ([viewmodel](../classes/viewmodel.md), [cancellation](../../architecture/cancellation.md)):
- **Debounce**: fast typing triggers one search, for the last query only, and not before 350 ms.
- **Strict while typing**: a new text replaces the content at once (`Loading` or `TooShort`); a Retry shows `Loading` only after 150 ms.
- **Blank → the highly rated list, too short → TooShort**, **empty result → Empty**, **failure → Error** with the message of the `DataError`.
- **Cancellation** (`SearchCancellationTest`): a keystroke or a Retry cancels the request in flight (asserted on `FakeShowRepository.cancelledQueries`); keyboard Search and a reconnection run the field's text; the reducer drops a result that is not the field's.
- **Retry re-runs the field's text**, now.
- **Click → `SearchEffect.NavigateToDetail`**, delivered once as an effect, not as state.

## Why it is written this way
- **Real use case over `FakeShowRepository`**: the ViewModel is tested with its real `SearchShowsUseCase`; only the repository boundary is faked, so the test does not depend on internal calls.
- **`MainDispatcherRule(StandardTestDispatcher())`**: nothing runs until the test advances virtual time, so `advanceTimeBy(100)` proves that the debounce has not fired yet. An eager dispatcher would hide timing bugs.
- **`advanceTimeBy` + `runCurrent` / `advanceUntilIdle`** instead of real waits: debounce and slow responses are simulated in virtual time.
- **`backgroundScope` collector**: `state` uses `SharingStarted.WhileSubscribed` and the pipeline starts in `onInitialize()` on first subscription ([base ViewModel](../archetype/base-mvi-viewmodel.md)). Without a subscriber nothing runs; `backgroundScope` is cancelled automatically at the end of the test.
- **Turbine on `effect`**: effects come from a `Channel`; `effect.test { awaitItem() }` asserts the exact one-off event and fails on unexpected extra ones.
- **Per-query results** in the fake give the old and new query different answers, so an overwrite would be visible.
- **Names** follow `` `GIVEN … WHEN … THEN …` `` with `// Given // When // Then` blocks.

## Template
```kotlin
class SearchViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())
    private val repository = FakeShowRepository()
    private val networkMonitor = TestNetworkMonitor(online = true)
    private lateinit var viewModel: SearchViewModel

    /** After MainDispatcherRule has replaced Dispatchers.Main, so viewModelScope uses the test one. */
    @Before
    fun setUp() {
        viewModel = SearchViewModel(
            SavedStateHandle(), SearchShowsUseCase(repository), GetHighlyRatedShowsUseCase(repository),
            networkMonitor, FakeImagePreloader()
        )
    }
    private val content get() = viewModel.state.value.content

    /**
     * Starts the pipeline (it begins on first observation) and runs the collector at once, so it is
     * listening before the test sends events: a keyboard Search sent with nobody listening is dropped.
     */
    private fun TestScope.subscribe() {
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
    }

    /**
     * Types as the user does: the field edits the ViewModel's `TextFieldState`; Compose announces the
     * change on screen, a test does it by hand so `snapshotFlow` sees it.
     */
    private fun type(text: String) {
        viewModel.query.setTextAndPlaceCursorAtEnd(text)
        Snapshot.sendApplyNotifications()
    }

    @Test
    fun `GIVEN fast typing WHEN debounce elapses THEN searches only the last query`() = runTest {
        // Given
        subscribe()
        type(PARTIAL_QUERY); advanceTimeBy(100)
        // When
        type(QUERY); advanceTimeBy(349); runCurrent()
        val beforeDebounce = repository.searchedQueries.toList()
        advanceUntilIdle()
        // Then
        assertTrue(beforeDebounce.isEmpty())
        assertEquals(listOf(QUERY), repository.searchedQueries)
    }

    @Test
    fun `GIVEN slow response WHEN query typed THEN Loading then Success`() = runTest {
        // Given
        repository.searchDelayMsByQuery = mapOf(QUERY to 1_000L)
        repository.defaultSearchResult = Outcome.Success(listOf(aShow(name = SHOW_NAME)))
        subscribe()
        // When
        type(QUERY); advanceTimeBy(351); runCurrent()
        // Then
        assertEquals(SearchContent.Loading, content)
        advanceUntilIdle()
        assertEquals(SHOW_NAME, (content as SearchContent.Success).shows.single().name)
    }

    @Test
    fun `GIVEN results shown WHEN query becomes blank THEN the highly rated list`() = runTest {
        // Given
        repository.defaultSearchResult = Outcome.Success(listOf(aShow()))
        repository.indexResult = Outcome.Success(listOf(aShow(id = SECOND_ID)))
        subscribe()
        type(QUERY); advanceUntilIdle()
        // When
        type(BLANK_QUERY); advanceUntilIdle()
        // Then
        assertEquals(listOf(SECOND_ID), assertIs<SearchContent.HighlyRated>(content).shows.map { it.id })
    }

    @Test
    fun `GIVEN no results WHEN search THEN Empty`() = runTest {
        // Given
        repository.defaultSearchResult = Outcome.Success(emptyList())
        subscribe()
        // When
        type(NO_RESULTS_QUERY); advanceUntilIdle()
        // Then
        assertEquals(SearchContent.Empty(NO_RESULTS_QUERY), content)
    }

    @Test
    fun `GIVEN network failure WHEN search THEN Error with its message`() = runTest {
        // Given
        repository.defaultSearchResult = Outcome.Failure(DataError.Network)
        subscribe()
        // When
        type(QUERY); advanceUntilIdle()
        // Then
        assertEquals(SearchContent.Error(DataError.Network), content)
    }

    @Test
    fun `GIVEN slow previous search WHEN new query THEN only latest results shown`() = runTest {
        // Given
        repository.searchDelayMsByQuery = mapOf(QUERY to 2_000L)
        repository.searchResultsByQuery = mapOf(
            QUERY to Outcome.Success(listOf(aShow(name = SHOW_NAME))),
            NEWER_QUERY to Outcome.Success(listOf(aShow(name = NEWER_SHOW_NAME))),
        )
        subscribe()
        type(QUERY); advanceTimeBy(500)
        // When
        type(NEWER_QUERY); advanceUntilIdle()
        // Then
        assertEquals(listOf(QUERY, NEWER_QUERY), repository.searchedQueries)
        assertEquals(NEWER_SHOW_NAME, (content as SearchContent.Success).shows.single().name)
    }

    @Test
    fun `GIVEN failure WHEN retry THEN searches the same query again`() = runTest {
        // Given
        repository.defaultSearchResult = Outcome.Failure(DataError.Network)
        subscribe()
        type(QUERY); advanceUntilIdle()
        repository.defaultSearchResult = Outcome.Success(listOf(aShow()))
        // When
        viewModel.onEvent(SearchEvent.RetryClicked); advanceUntilIdle()
        // Then
        assertEquals(listOf(QUERY, QUERY), repository.searchedQueries)
        assertTrue(content is SearchContent.Success)
    }

    @Test
    fun `GIVEN network error WHEN device is back online THEN retries automatically`() = runTest {
        // Given
        repository.defaultSearchResult = Outcome.Failure(DataError.Network)
        subscribe()
        type(QUERY); advanceUntilIdle()
        repository.defaultSearchResult = Outcome.Success(listOf(aShow()))
        // When
        networkMonitor.reconnect(this); advanceUntilIdle() // offline then online, seen as two values
        // Then
        assertEquals(listOf(QUERY, QUERY), repository.searchedQueries)
        assertTrue(content is SearchContent.Success)
    }

    @Test
    fun `GIVEN a result WHEN show clicked THEN NavigateToDetail effect`() = runTest {
        viewModel.effect.test {
            // When
            viewModel.onEvent(SearchEvent.ShowClicked(showId = 54723, name = SHOW_NAME))
            // Then
            assertEquals(SearchEffect.NavigateToDetail(54723, SHOW_NAME), awaitItem())
            expectNoEvents()
        }
    }

    private companion object {
        const val QUERY = "from"
        const val PARTIAL_QUERY = "fr"
        const val BLANK_QUERY = "  "
        const val NO_RESULTS_QUERY = "zzzz"
        const val NEWER_QUERY = "lost"
        const val SHOW_NAME = "FROM"
        const val NEWER_SHOW_NAME = "Lost"
    }
}
```

## Checklist of cases
- Debounce: nothing searched before 350 ms; only the last query is searched.
- Same query after trim (`"from"` → `"from "`) does not search again.
- Loading is shown while the request is ongoing, then Success with mapped UI models.
- Blank query → the highly rated list, at once on first launch; one character → TooShort, no request.
- Empty result → Empty.
- Failure → `Error` holding the `DataError` (its `errorUi` gives message + recovery); back online, only an error
  whose `isConnectivity` is true is retried.
- Network error + device back online → retried automatically; a non-network error is NOT retried on reconnection.
- Keyboard Search (`Submitted`) → searched before 350 ms; the later debounce does not search it again.
- Fast result (< 150 ms) → no Loading state emitted; slow result → Loading, then the result.
- Query longer than 100 characters → capped while typing by the field (`SearchQueryCap`, tested in `SearchScreenTest`).
- Query restored from `SavedStateHandle` → searched again on initialization.
- Retry tapped several times quickly → only the last attempt produces a state.
- Slow previous search is cancelled and never overwrites the newer result.
- Retry re-runs the same query and can recover to Success.
- `ShowClicked` → exactly one `NavigateToDetail(id, name)` effect; state unchanged.
