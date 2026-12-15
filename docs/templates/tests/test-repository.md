# Test — Repository (`ShowRepositoryImpl`)

Location: `:feature:shows:data/src/test` · tools: JUnit4, coroutines-test (`runTest`, `advanceTimeBy`), `TestTimeSource`, `FakeShowRemoteDataSource`

## What it proves
The cache-first policy of [`BaseRepository.cacheFirst`](../archetype/base-repository.md) wired with the real cache data sources ([repository](../classes/repository.md), [cache](../../architecture/cache.md)):
- A **cache hit within the TTL avoids the network**.
- An **expired entry refetches and the new value replaces** the old one.
- **Failures are not cached**: the next call goes to the network again.
- The search key is the received `SearchQuery` **lowercased**, so `"FROM"` and `"from"` share one entry, while the remote receives the query as `SearchQuery` normalized it, casing kept.
- **Detail and the start-screen index have their own caches** (keyed by id; the index is a single entry), with the same rules, independent from the search cache; an empty index page is not stored.
- A **cancelled request stores nothing** and the `CancellationException` reaches the caller.
- **Two equal searches at once** both reach the network (no request sharing) and leave one entry.

## Why it is written this way
- **Fake remote, real caches**: the remote is the only boundary (network), so it is faked with a call counter; `ShowSearchCacheDataSource(timeSource)`, `ShowDetailCacheDataSource(timeSource)` and `ShowIndexCacheDataSource(timeSource)` are the production classes, so the test covers the real wiring of key, read, write and TTL.
- **Assert on the call counter**, not on mocks: "remote called once" is the observable meaning of "served from cache".
- **`TestTimeSource`** moves time past the 5-minute TTL instantly; no real waits.
- **Cancellation with virtual time**: the fake remote delays, the test cancels the job after `advanceTimeBy`, then checks that the next call hits the network again (nothing was cached) and the job ended cancelled, not with a `Failure`.
- **Names** follow `` `GIVEN … WHEN … THEN …` `` with `// Given // When // Then` blocks; results are asserted as `Outcome` values.

## Template
```kotlin
/**
 * The cache-first policy wired with the real cache data sources. Only the remote is faked (it is
 * the network boundary); time is a [TestTimeSource], so the TTL costs no real wait.
 */
class ShowRepositoryImplTest {

    private val timeSource = TestTimeSource()
    private val remote = FakeShowRemoteDataSource()
    private val repository = ShowRepositoryImpl(
        remote = remote,
        searchCache = ShowSearchCacheDataSource(timeSource),
        detailCache = ShowDetailCacheDataSource(timeSource),
        indexCache = ShowIndexCacheDataSource(timeSource)
    )

    @Test
    fun `GIVEN a cached query just before the TTL WHEN searching THEN cached value, no network`() =
        runTest {
            // Given
            remote.defaultSearchResult = Outcome.Success(listOf(aShow(name = OLD_NAME)))
            repository.search(aSearchQuery(QUERY))
            remote.defaultSearchResult = Outcome.Success(listOf(aShow(name = NEW_NAME)))
            timeSource += TTL - MARGIN

            // When
            val result = repository.search(aSearchQuery(QUERY))

            // Then
            assertEquals(Outcome.Success(listOf(aShow(name = OLD_NAME))), result)
            assertEquals(listOf(QUERY), remote.searchedQueries)
        }

    @Test
    fun `GIVEN a cached query exactly at the TTL WHEN searching THEN fetched again and replaced`() =
        runTest {
            // Given
            remote.defaultSearchResult = Outcome.Success(listOf(aShow(name = OLD_NAME)))
            repository.search(aSearchQuery(QUERY))
            timeSource += TTL
            remote.defaultSearchResult = Outcome.Success(listOf(aShow(name = NEW_NAME)))

            // When
            val refreshed = repository.search(aSearchQuery(QUERY))
            val cached = repository.search(aSearchQuery(QUERY))

            // Then
            assertEquals(Outcome.Success(listOf(aShow(name = NEW_NAME))), refreshed)
            assertEquals(refreshed, cached)
            assertEquals(listOf(QUERY, QUERY), remote.searchedQueries)
        }

    @Test
    fun `GIVEN a failed search WHEN searching again THEN the remote is called again`() = runTest {
        // Given
        remote.defaultSearchResult = Outcome.Failure(DataError.Network)
        repository.search(aSearchQuery(QUERY))
        remote.defaultSearchResult = Outcome.Success(listOf(aShow()))

        // When
        val result = repository.search(aSearchQuery(QUERY))

        // Then
        assertEquals(Outcome.Success(listOf(aShow())), result)
        assertEquals(listOf(QUERY, QUERY), remote.searchedQueries)
    }

    @Test
    fun `GIVEN FROM cached WHEN searching from THEN cache hit, the request kept as received`() =
        runTest {
            // Given: the query arrives normalized by `SearchQuery`; only the casing differs
            remote.defaultSearchResult = Outcome.Success(listOf(aShow()))
            repository.search(aSearchQuery(QUERY))

            // When
            val result = repository.search(aSearchQuery(OTHER_CASING_QUERY))

            // Then
            assertEquals(Outcome.Success(listOf(aShow())), result)
            assertEquals(listOf(QUERY), remote.searchedQueries)
        }

    @Test
    fun `GIVEN a padded text WHEN searched THEN the remote gets it normalized, cased`() = runTest {
        // When: the query type normalized it; the repository only lowercases the cache key
        repository.search(aSearchQuery(UNTRIMMED_QUERY))

        // Then
        assertEquals(listOf(QUERY), remote.searchedQueries)
    }

    @Test
    fun `GIVEN two different queries WHEN searching both twice THEN each keeps its own result`() =
        runTest {
            // Given
            remote.searchResultsByQuery = mapOf(
                QUERY to Outcome.Success(listOf(aShow(id = FIRST_ID))),
                OTHER_QUERY to Outcome.Success(listOf(aShow(id = SECOND_ID)))
            )

            // When
            repository.search(aSearchQuery(QUERY))
            repository.search(aSearchQuery(OTHER_QUERY))
            val first = repository.search(aSearchQuery(QUERY))
            val second = repository.search(aSearchQuery(OTHER_QUERY))

            // Then
            assertEquals(Outcome.Success(listOf(aShow(id = FIRST_ID))), first)
            assertEquals(Outcome.Success(listOf(aShow(id = SECOND_ID))), second)
            assertEquals(listOf(QUERY, OTHER_QUERY), remote.searchedQueries)
        }

    @Test
    fun `GIVEN a cached detail WHEN getting it again THEN no network`() = runTest {
        // Given
        remote.detailResult = Outcome.Success(aShow(id = FIRST_ID))
        repository.getById(FIRST_ID)
        timeSource += TTL - MARGIN

        // When
        val result = repository.getById(FIRST_ID)

        // Then
        assertEquals(Outcome.Success(aShow(id = FIRST_ID)), result)
        assertEquals(listOf(FIRST_ID), remote.requestedIds)
    }

    @Test
    fun `GIVEN an expired detail WHEN getting it THEN fetched again`() = runTest {
        // Given
        remote.detailResult = Outcome.Success(aShow(id = FIRST_ID))
        repository.getById(FIRST_ID)
        timeSource += TTL

        // When
        repository.getById(FIRST_ID)

        // Then
        assertEquals(listOf(FIRST_ID, FIRST_ID), remote.requestedIds)
    }

    @Test
    fun `GIVEN a failed detail WHEN getting it again THEN the remote is called again`() = runTest {
        // Given
        remote.detailResult = Outcome.Failure(DataError.NotFound)
        repository.getById(FIRST_ID)

        // When
        repository.getById(FIRST_ID)

        // Then
        assertEquals(listOf(FIRST_ID, FIRST_ID), remote.requestedIds)
    }

    @Test
    fun `GIVEN a search with a show WHEN getting that show THEN the detail cache is separate`() =
        runTest {
            // Given
            remote.defaultSearchResult = Outcome.Success(listOf(aShow(id = FIRST_ID)))
            remote.detailResult = Outcome.Success(aShow(id = FIRST_ID))
            repository.search(aSearchQuery(QUERY))

            // When
            repository.getById(FIRST_ID)

            // Then
            assertEquals(listOf(FIRST_ID), remote.requestedIds)
        }

    @Test
    fun `GIVEN a cached index just before the TTL WHEN loading it THEN cached value, no network`() =
        runTest {
            // Given
            remote.indexResult = Outcome.Success(listOf(aShow(name = OLD_NAME)))
            repository.getIndex()
            remote.indexResult = Outcome.Success(listOf(aShow(name = NEW_NAME)))
            timeSource += TTL - MARGIN

            // When
            val result = repository.getIndex()

            // Then
            assertEquals(Outcome.Success(listOf(aShow(name = OLD_NAME))), result)
            assertEquals(1, remote.indexRequestCount)
        }

    @Test
    fun `GIVEN a cached index at the TTL WHEN loading it THEN fetched again`() = runTest {
        // Given
        remote.indexResult = Outcome.Success(listOf(aShow(name = OLD_NAME)))
        repository.getIndex()
        remote.indexResult = Outcome.Success(listOf(aShow(name = NEW_NAME)))
        timeSource += TTL

        // When
        val result = repository.getIndex()

        // Then
        assertEquals(Outcome.Success(listOf(aShow(name = NEW_NAME))), result)
        assertEquals(2, remote.indexRequestCount)
    }

    @Test
    fun `GIVEN an empty index page WHEN loading it again THEN the remote is called again`() =
        runTest {
            // Given
            remote.indexResult = Outcome.Success(emptyList())
            repository.getIndex()

            // When
            repository.getIndex()

            // Then
            assertEquals(2, remote.indexRequestCount)
        }

    @Test
    fun `GIVEN a failed index WHEN loading it again THEN the remote is called again`() = runTest {
        // Given
        remote.indexResult = Outcome.Failure(DataError.Network)
        repository.getIndex()

        // When
        repository.getIndex()

        // Then
        assertEquals(2, remote.indexRequestCount)
    }

    @Test
    fun `GIVEN a slow search WHEN it is cancelled THEN the cancellation reaches the caller`() =
        runTest {
            // Given
            remote.defaultSearchResult = Outcome.Success(listOf(aShow()))
            remote.searchDelayMs = SLOW_MS
            var cancellationReachedCaller = false
            val job = launch {
                recordingCancellation(onCancelled = { cancellationReachedCaller = true }) {
                    repository.search(aSearchQuery(QUERY))
                }
            }
            advanceTimeBy(HALF_WAY_MS)

            // When
            job.cancel()
            runCurrent()

            // Then: not swallowed into a Failure. Guards the repository: wrapping the fetch in a
            // try/catch (or runCatching) that turns exceptions into a Failure makes this fail.
            assertTrue(cancellationReachedCaller)
        }

    @Test
    fun `GIVEN a cancelled search WHEN searching again THEN the remote is called again`() =
        runTest {
            // Given
            remote.defaultSearchResult = Outcome.Success(listOf(aShow()))
            remote.searchDelayMs = SLOW_MS
            val job = launch { repository.search(aSearchQuery(QUERY)) }
            advanceTimeBy(HALF_WAY_MS)
            job.cancel()
            runCurrent()
            remote.searchDelayMs = 0

            // When
            repository.search(aSearchQuery(QUERY))

            // Then: nothing was cached by the cancelled request
            assertEquals(listOf(QUERY, QUERY), remote.searchedQueries)
        }

    @Test
    fun `GIVEN two equal searches at once WHEN run THEN two requests, two successes, one entry`() =
        runTest {
            // Given: no request sharing; the cache Mutex guards the map, not the fetch, so two
            // misses at the same moment both go to the network (TVMaze answers both the same)
            remote.defaultSearchResult = Outcome.Success(listOf(aShow()))
            remote.searchDelayMs = SLOW_MS

            // When
            val first = async { repository.search(aSearchQuery(QUERY)) }
            val second = async { repository.search(aSearchQuery(QUERY)) }
            val results = listOf(first.await(), second.await())

            // Then: a third search is served by the one entry both stored
            assertEquals(listOf(Outcome.Success(listOf(aShow()))), results.distinct())
            assertEquals(listOf(QUERY, QUERY), remote.searchedQueries)
            assertEquals(Outcome.Success(listOf(aShow())), repository.search(aSearchQuery(QUERY)))
            assertEquals(listOf(QUERY, QUERY), remote.searchedQueries)
        }

    private companion object {
        /**
         * The 5 minutes, pinned here rather than read from `cacheTtl`: changing the cache's
         * lifetime must fail these tests.
         */
        val TTL = 5.minutes

        /** How far before the TTL a read still hits the cache. */
        val MARGIN = 1.seconds
        const val QUERY = "FROM"
        const val OTHER_CASING_QUERY = "from"
        const val UNTRIMMED_QUERY = " FROM"
        const val OTHER_QUERY = "Lost"
        const val OLD_NAME = "Old"
        const val NEW_NAME = "New"
        const val FIRST_ID = 1
        const val SECOND_ID = 2
        const val SLOW_MS = 2_000L
        const val HALF_WAY_MS = SLOW_MS / 2
    }
}
```

## Checklist of cases
- Search hit within TTL → cached value, remote not called.
- Search after TTL → remote called again, new value returned and stored.
- Search failure → returned as is, not cached; next call refetches.
- Cache key: a different casing shares one entry; the remote gets the query as `SearchQuery` normalized it.
- Detail hit within TTL → remote not called; detail after TTL → fetched again.
- Detail failure → not cached.
- Index hit within TTL → remote not called; at the TTL → fetched again; an empty page or a failure → not cached.
- Search and detail caches are independent (a search never fills the detail cache).
- Cancelled request → job cancelled (no `Failure`), nothing stored.
- Two equal searches at once → two requests, two successes, one entry.
