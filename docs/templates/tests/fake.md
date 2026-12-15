# Test — Fakes and shared test helpers

Location: `:feature:shows:testing` (`FakeShowRepository`, `Show` fixtures), `:feature:shows:data/src/test` (`FakeShowRemoteDataSource`), `:core:testing` (`MainDispatcherRule`) · tools: JUnit4, coroutines-test

## What it proves
A fake proves nothing by itself; it is the controllable collaborator that lets the other tests prove behavior:
- **Configurable outcome** per call (`Outcome.Success` / `Outcome.Failure`) so every branch of a use case, repository or ViewModel can be reached.
- **Recorded calls** (`searchedQueries`, `requestedIds`, `cancelledQueries`) so a test can assert "the network was not hit" or "the same query ran twice" by observing state, not by mocking.
- **Virtual delays** (`delay` on the test scheduler) so a slow response can be simulated without real waiting, which is what the cancellation tests need.

## Why it is written this way
- **Fakes over mocks** for stateful collaborators ([testing conventions](../../conventions/testing.md)): a fake implements the real interface, so a signature change breaks it at compile time, and tests read as behavior ("the remote was called once") instead of stubbing scripts. MockK is kept for the use-case tests that verify an interaction ([test-use-case](test-use-case.md)).
- **Results keyed by query** (`searchResultsByQuery`) with a default (`defaultSearchResult`): a cancellation test needs the old and the new query to answer differently, otherwise "a stale result overwrote the new one" would be invisible.
- **Cancellations counted in a `finally`** (`recordingCancellation`, `:core:testing`): the fake records a call that ends because its coroutine was cancelled (it did not return and the coroutine is no longer active; another failure is not recorded) and never catches `CancellationException`, so the cancellation always reaches the caller. *Rejected:* catch, record and rethrow (detekt `SuspendFunSwallowedCancellation` wants the rethrow first, and production code must never learn that shape).
- **`delay()` instead of `Thread.sleep`**: under `runTest` the delay is virtual, so a 2-second response costs nothing and is cancellable, exactly like a Retrofit suspend call.
- **Where each fake lives**: `FakeShowRepository` is shared by domain and presentation tests, so it sits in `:feature:shows:testing`; `FakeShowRemoteDataSource` is only used by the repository test, so it stays in the data module `src/test`. The testing modules are consumed only with `testImplementation` / `androidTestImplementation` ([testing module](../modules/testing-module.md)).
- **Fixtures with defaults** (`aShow(id = 1, name = "FROM")`): each test overrides only the field it cares about, which keeps the intent visible.
- **`MainDispatcherRule(StandardTestDispatcher())`**: `viewModelScope` uses `Dispatchers.Main`; replacing it with a standard (non-eager) test dispatcher makes coroutines run only when the test advances time, which is what debounce tests require.

## Template
```kotlin
// :feature:shows:testing · FakeShowRepository.kt
/**
 * [ShowRepository] for domain and presentation tests: records every call and returns configured
 * results. Delays use `delay`, so they run on virtual time and can be cancelled. No business logic.
 */
public class FakeShowRepository : ShowRepository {
    /** Result for any query without an entry in [searchResultsByQuery]. Neutral by default. */
    public var defaultSearchResult: ShowOutcome<List<Show>> = Outcome.Success(emptyList())

    /** Per-query results (keyed by the query's text), for tests with several queries. */
    public var searchResultsByQuery: Map<String, ShowOutcome<List<Show>>> = emptyMap()

    /** A failure by default, so a test that forgets to set it notices. */
    public var detailResult: ShowOutcome<Show> = Outcome.Failure(DataError.Unknown)

    /** Result of [getIndex]. Empty success by default. */
    public var indexResult: ShowOutcome<List<Show>> = Outcome.Success(emptyList())

    /** Virtual delay of every index request, in milliseconds (Loading and cancellation tests). */
    public var indexDelayMs: Long = NO_DELAY

    /** How many times [getIndex] was called. */
    public var indexRequestCount: Int = 0
        private set

    /** How many [getIndex] calls were cancelled before answering (asserted, not inferred). */
    public var cancelledIndexRequestCount: Int = 0
        private set

    /** Virtual delay of every detail request, in milliseconds (Loading and cancellation tests). */
    public var detailDelayMs: Long = NO_DELAY

    /** Virtual delay per query, in milliseconds. */
    public var searchDelayMsByQuery: Map<String, Long> = emptyMap()

    /** Texts of the queries received by [search], in order. */
    public val searchedQueries: List<String>
        get() = recordedSearchedQueries.toList()
    private val recordedSearchedQueries = mutableListOf<String>()

    /** Queries whose [search] was cancelled before answering, in order (asserted, not inferred). */
    public val cancelledQueries: List<String>
        get() = recordedCancelledQueries.toList()
    private val recordedCancelledQueries = mutableListOf<String>()

    /** Ids received by [getById], in order. */
    public val requestedIds: List<Int>
        get() = recordedRequestedIds.toList()
    private val recordedRequestedIds = mutableListOf<Int>()

    /** Ids whose [getById] was cancelled before answering, in order (asserted, not inferred). */
    public val cancelledIds: List<Int>
        get() = recordedCancelledIds.toList()
    private val recordedCancelledIds = mutableListOf<Int>()

    override suspend fun search(query: SearchQuery): ShowOutcome<List<Show>> {
        val text = query.value
        recordedSearchedQueries += text
        recordingCancellation(onCancelled = { recordedCancelledQueries += text }) {
            delay(searchDelayMsByQuery[text] ?: NO_DELAY)
        }
        return searchResultsByQuery[text] ?: defaultSearchResult
    }

    override suspend fun getById(id: Int): ShowOutcome<Show> {
        recordedRequestedIds += id
        recordingCancellation(onCancelled = { recordedCancelledIds += id }) { delay(detailDelayMs) }
        return detailResult
    }

    override suspend fun getIndex(): ShowOutcome<List<Show>> {
        indexRequestCount++
        recordingCancellation(onCancelled = {
            cancelledIndexRequestCount++
        }) { delay(indexDelayMs) }
        return indexResult
    }

    private companion object {
        const val NO_DELAY = 0L
    }
}

// :feature:shows:testing · ShowFixtures.kt
private const val DEFAULT_ID = 1
private const val DEFAULT_NAME = "FROM"
private const val DEFAULT_GENRE = "Drama"
private const val DEFAULT_LANGUAGE = "English"
private const val DEFAULT_RUNTIME_MINUTES = 51
private const val DEFAULT_RATING = 7.8
private const val DEFAULT_NETWORK = "MGM+"
private const val DEFAULT_SUMMARY =
    "FROM unravels the mystery of a nightmarish town that traps all those who enter."
private val defaultPremiered: LocalDate = LocalDate.of(2022, 2, 20)
private const val NOT_A_VALID_QUERY = "Not a valid search query: "
private val defaultSchedule = Schedule(days = listOf(DayOfWeek.SUNDAY), time = null)

/**
 * A valid [Show] based on the real data of FROM (TVMaze 54723); override only what the test is
 * about. Like the real show it is still running (no end date) and TVMaze gives no air time.
 */
public fun aShow(
    id: Int = DEFAULT_ID,
    name: String = DEFAULT_NAME,
    genres: List<String> = listOf(DEFAULT_GENRE),
    premiered: LocalDate? = defaultPremiered,
    ended: LocalDate? = null,
    rating: Double? = DEFAULT_RATING,
    schedule: Schedule? = defaultSchedule,
    posterSmallUrl: String? = null,
    posterLargeUrl: String? = null,
    status: ShowStatus? = ShowStatus.Running,
    language: String? = DEFAULT_LANGUAGE,
    runtimeMinutes: Int? = DEFAULT_RUNTIME_MINUTES,
    network: String? = DEFAULT_NETWORK,
    officialSite: String? = null,
    imdbUrl: String? = null,
    summary: String = DEFAULT_SUMMARY
): Show = Show(
    id = id,
    name = name,
    genres = genres,
    premiered = premiered,
    ended = ended,
    status = status,
    language = language,
    runtimeMinutes = runtimeMinutes,
    rating = rating,
    network = network,
    schedule = schedule,
    officialSite = officialSite,
    imdbUrl = imdbUrl,
    posterSmallUrl = posterSmallUrl,
    posterLargeUrl = posterLargeUrl,
    summary = summary
)

/**
 * [text] parsed as the app parses the search field; fails the test at once if it is not a query
 * worth a request, since the constructor is private on purpose.
 */
public fun aSearchQuery(text: String): SearchQuery {
    val parsed = SearchQuery.parse(text)
    return checkNotNull((parsed as? SearchQuery.Parsed.Valid)?.query) { NOT_A_VALID_QUERY + text }
}

// :feature:shows:data · FakeShowRemoteDataSource.kt
/**
 * Controllable remote for repository tests: configurable results, recorded calls, virtual delay.
 * Lives in this module's tests because only the repository test uses it.
 */
internal class FakeShowRemoteDataSource : ShowRemoteDataSource {
    var searchResultsByQuery: Map<String, ShowOutcome<List<Show>>> = emptyMap()
    var defaultSearchResult: ShowOutcome<List<Show>> = Outcome.Success(emptyList())
    var detailResult: ShowOutcome<Show> = Outcome.Failure(DataError.Unknown)
    var indexResult: ShowOutcome<List<Show>> = Outcome.Success(emptyList())

    /** Virtual delay of every search; lets a test cancel a request in flight. */
    var searchDelayMs: Long = NO_DELAY

    val searchedQueries: List<String>
        get() = recordedSearchedQueries.toList()
    private val recordedSearchedQueries = mutableListOf<String>()
    val requestedIds: List<Int>
        get() = recordedRequestedIds.toList()
    private val recordedRequestedIds = mutableListOf<Int>()

    /** How many times [getShowIndex] was called. */
    var indexRequestCount = 0
        private set

    override suspend fun searchShows(query: String): ShowOutcome<List<Show>> {
        recordedSearchedQueries += query
        delay(searchDelayMs)
        return searchResultsByQuery[query] ?: defaultSearchResult
    }

    override suspend fun getShowById(id: Int): ShowOutcome<Show> {
        recordedRequestedIds += id
        return detailResult
    }

    override suspend fun getShowIndex(): ShowOutcome<List<Show>> {
        indexRequestCount++
        return indexResult
    }

    private companion object {
        const val NO_DELAY = 0L
    }
}

// :core:testing · MainDispatcherRule.kt
/**
 * Replaces `Dispatchers.Main` (used by `viewModelScope`) with [testDispatcher] for each test.
 *
 * A `StandardTestDispatcher` runs nothing until the test advances virtual time, so debounce,
 * delays and cancellation are deterministic. Pass the same dispatcher to `runTest` to share its
 * scheduler.
 *
 * `setMain`/`resetMain` are still marked experimental in kotlinx-coroutines-test, but they are the
 * official way to replace `Dispatchers.Main` in tests (the Android testing guide uses them).
 */
@OptIn(ExperimentalCoroutinesApi::class)
public class MainDispatcherRule(
    public val testDispatcher: TestDispatcher = StandardTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description): Unit = Dispatchers.setMain(testDispatcher)

    override fun finished(description: Description): Unit = Dispatchers.resetMain()
}
```

## Checklist of cases
- Every interface method is implemented; no method throws `NotImplementedError`.
- Default results are neutral (empty success for lists, a failure for detail so a forgotten setup is visible).
- Results can be set globally and per key (query).
- Every call is recorded (arguments and count) so "not called" and "called again" are assertable.
- Delays use `delay()` (virtual, cancellable), never real sleeps.
- No logic beyond recording and returning: a fake must not re-implement business rules (trim, min length, caching).
- Fixtures expose defaults for every field and live next to the fake.
