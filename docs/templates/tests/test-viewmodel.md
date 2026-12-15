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
Excerpt: `SearchViewModelTestBase` in full, then three tests of `SearchViewModelTest` copied from the code
(`// …` marks the tests left out). Other topics (`SearchCancellationTest`, `SearchReconnectionTest`, …) extend the
same base.
```kotlin
// :feature:shows:presentation · SearchViewModelTestBase.kt
/**
 * Shared by the search ViewModel tests: the fakes, the ViewModel built after `MainDispatcherRule`,
 * helpers to observe it, and the test values. One class per topic extends it.
 */
abstract class SearchViewModelTestBase {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    protected val repository = FakeShowRepository()
    protected val networkMonitor = TestNetworkMonitor(online = true)
    protected val imagePreloader = FakeImagePreloader()
    internal lateinit var viewModel: SearchViewModel

    /**
     * After MainDispatcherRule has replaced Dispatchers.Main, so viewModelScope uses the test one.
     */
    @Before
    fun setUp() {
        viewModel = createViewModel(SavedStateHandle())
    }

    internal fun createViewModel(handle: SavedStateHandle) = SearchViewModel(
        handle,
        SearchShowsUseCase(repository),
        GetHighlyRatedShowsUseCase(repository),
        networkMonitor,
        imagePreloader
    )

    internal val state get() = viewModel.state.value
    internal val content get() = state.content

    /** Starts the pipeline (it begins on first observation) and records every content. */
    internal fun TestScope.subscribe(): List<SearchContent> =
        collectStates(viewModel.state) { it.content }

    /**
     * Types into the field as the user does: the field edits the ViewModel's `TextFieldState`, and
     * the snapshot change is announced, as Compose does on screen, so `snapshotFlow` sees it.
     */
    protected fun type(query: String) {
        viewModel.query.setTextAndPlaceCursorAtEnd(query)
        Snapshot.sendApplyNotifications()
    }

    /** Like [subscribe], recording whole states (query and content together). */
    internal fun TestScope.subscribeStates(): List<SearchState> = collectStates(viewModel.state)

    internal fun SearchState.shows(): List<String> = when (val body = content) {
        is SearchContent.Success -> body.shows.map(ShowUiModel::name)
        is SearchContent.HighlyRated -> body.shows.map(ShowUiModel::name)
        else -> emptyList()
    }

    protected companion object {
        const val TWO_WORDS = "the office"
        const val TWO_WORDS_SPACED = "the  office"
        const val QUERY = "from"
        const val PARTIAL_QUERY = "fr"
        const val NEWER_QUERY = "lost"
        const val BLANK_QUERY = "  "
        const val ONE_CHARACTER = "f"
        const val NO_RESULTS_QUERY = "zzzz"
        const val SHOW_NAME = "FROM"
        const val NEWER_SHOW_NAME = "Lost"
        const val POSTER = "https://static.tvmaze.com/poster"
        const val FIRST_ID = 54723
        const val SECOND_ID = 4771
        const val SERVER_ERROR = 503

        /** The most a search returns: TVMaze answers at most 10 shows. */
        const val MAX_RESULTS = 10

        /** The 8 rows on the first screen, pinned: changing `VISIBLE_ROWS` must fail the test. */
        const val FIRST_SCREEN_ROWS = 8

        /** The row without a poster in the preload tests. */
        const val NO_POSTER_ID = 2

        /** From 1 ms before the loading delay to 1 ms after it. */
        const val ACROSS_LOADING_DELAY_MS = 2L
        const val NO_DELAY = 0L

        /** The 350 ms debounce, pinned here: changing it must fail these tests. */
        const val DEBOUNCE_MS = 350L
        const val TYPING_GAP_MS = 100L
        const val FAST_MS = 100L
        const val SLOW_MS = 2_000L

        /**
         * An answer that takes longer than a typing pause: still running when the user types again.
         */
        const val RUNNING_MS = 200L

        /**
         * A request still running when the connection drops (at 100 ms) and returns (at 200 ms).
         */
        const val IN_FLIGHT_MS = 500L
        const val SPACE = " "

        /** Past the 5 s `WhileSubscribed` timeout: the state is no longer shared. */
        const val UPSTREAM_STOPPED_MS = 6_000L
    }
}

// :feature:shows:presentation · SearchViewModelTest.kt
/**
 * The search pipeline with virtual time. The repository is a fake with per-query results and
 * delays, so cancellation and timing are observable without real waits.
 */
class SearchViewModelTest : SearchViewModelTestBase() {
    @Test
    fun `GIVEN fast typing WHEN the debounce elapses THEN only the last query runs`() = runTest {
        // Given
        subscribe()
        type(PARTIAL_QUERY)
        advanceTimeBy(TYPING_GAP_MS)

        // When
        type(QUERY)
        advanceTimeBy(DEBOUNCE_MS - 1)
        runCurrent()
        val beforeDebounce = repository.searchedQueries.toList()
        advanceUntilIdle()

        // Then
        assertEquals(emptyList(), beforeDebounce)
        assertEquals(listOf(QUERY), repository.searchedQueries)
    }
    // …
    @Test
    fun `GIVEN a failure WHEN Retry THEN the same query is searched again`() = runTest {
        // Given
        repository.defaultSearchResult = Outcome.Failure(DataError.Network)
        subscribe()
        type(QUERY)
        advanceUntilIdle()
        repository.defaultSearchResult = Outcome.Success(listOf(aShow()))

        // When
        viewModel.onEvent(SearchEvent.RetryClicked)
        advanceUntilIdle()

        // Then
        assertEquals(listOf(QUERY, QUERY), repository.searchedQueries)
        assertIs<SearchContent.Success>(content)
    }

    @Test
    fun `GIVEN a network error WHEN back online THEN it retries by itself`() = runTest {
        // Given
        repository.defaultSearchResult = Outcome.Failure(DataError.Network)
        subscribe()
        type(QUERY)
        advanceUntilIdle()
        repository.defaultSearchResult = Outcome.Success(listOf(aShow()))

        // When
        networkMonitor.reconnect(this)
        advanceUntilIdle()

        // Then
        assertEquals(listOf(QUERY, QUERY), repository.searchedQueries)
        assertIs<SearchContent.Success>(content)
    }
    // …
    @Test
    fun `GIVEN a row WHEN it is clicked THEN one NavigateToDetail effect`() = runTest {
        viewModel.effect.test {
            // When
            viewModel.onEvent(SearchEvent.ShowClicked(FIRST_ID, SHOW_NAME))

            // Then
            assertEquals(SearchEffect.NavigateToDetail(FIRST_ID, SHOW_NAME), awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `GIVEN a link no app can open WHEN reported THEN a message effect`() = runTest {
        viewModel.effect.test {
            // When
            viewModel.onEvent(SearchEvent.LinkFailed)

            // Then
            assertEquals(SearchEffect.DisplayMessage(R.string.error_no_app_for_link), awaitItem())
            expectNoEvents()
        }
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
