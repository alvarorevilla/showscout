# Test — Repository (`ShowRepositoryImpl`)

Location: `:feature:shows:data/src/test` · tools: JUnit4, coroutines-test (`runTest`, `advanceTimeBy`), `TestTimeSource`, `FakeShowRemoteDataSource`

## What it proves
The cache-first policy of [`BaseRepository.cacheFirst`](../archetype/base-repository.md) wired with the real cache data sources ([repository](../classes/repository.md), [cache](../../architecture/cache.md)):
- A **cache hit within the TTL avoids the network**.
- An **expired entry refetches and the new value replaces** the old one.
- **Failures are not cached**: the next call goes to the network again.
- The search key is the received query **lowercased**, so `"FROM"` and `"from"` share one entry, while the remote receives the query exactly as the use case sent it (normalizing is the use case's job).
- **Detail and the start-screen index have their own caches** (keyed by id; the index is a single entry), with the same rules, independent from the search cache.
- A **cancelled request stores nothing** and the `CancellationException` reaches the caller.

## Why it is written this way
- **Fake remote, real caches**: the remote is the only boundary (network), so it is faked with a call counter; `ShowSearchCacheDataSource(timeSource)`, `ShowDetailCacheDataSource(timeSource)` and `ShowIndexCacheDataSource(timeSource)` are the production classes, so the test covers the real wiring of key, read, write and TTL.
- **Assert on the call counter**, not on mocks: "remote called once" is the observable meaning of "served from cache".
- **`TestTimeSource`** moves time past the 5-minute TTL instantly; no real waits.
- **Cancellation with virtual time**: the fake remote delays, the test cancels the job after `advanceTimeBy`, then checks that the next call hits the network again (nothing was cached) and the job ended cancelled, not with a `Failure`.
- **Names** follow `` `GIVEN … WHEN … THEN …` `` with `// Given // When // Then` blocks; results are asserted as `Outcome` values.

## Template
```kotlin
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
    fun `GIVEN cached query within ttl WHEN search THEN remote not called`() = runTest {
        // Given
        remote.defaultSearchResult = Outcome.Success(listOf(aShow()))
        repository.search(QUERY)
        timeSource += 4.minutes
        // When
        val result = repository.search(QUERY)
        // Then
        assertEquals(Outcome.Success(listOf(aShow())), result)
        assertEquals(1, remote.searchedQueries.size)
    }

    @Test
    fun `GIVEN expired cache WHEN search THEN fetches again and stores new value`() = runTest {
        // Given
        remote.defaultSearchResult = Outcome.Success(listOf(aShow(name = OLD_NAME)))
        repository.search(QUERY)
        timeSource += 6.minutes
        remote.defaultSearchResult = Outcome.Success(listOf(aShow(name = NEW_NAME)))
        // When
        val refreshed = repository.search(QUERY)
        val cached = repository.search(QUERY)
        // Then
        assertEquals(Outcome.Success(listOf(aShow(name = NEW_NAME))), refreshed)
        assertEquals(refreshed, cached)
        assertEquals(2, remote.searchedQueries.size)
    }

    @Test
    fun `GIVEN network failure WHEN search THEN failure is not cached`() = runTest {
        // Given
        remote.defaultSearchResult = Outcome.Failure(DataError.Network)
        val first = repository.search(QUERY)
        remote.defaultSearchResult = Outcome.Success(listOf(aShow()))
        // When
        val second = repository.search(QUERY)
        // Then
        assertEquals(Outcome.Failure(DataError.Network), first)
        assertEquals(Outcome.Success(listOf(aShow())), second)
        assertEquals(2, remote.searchedQueries.size)
    }

    @Test
    fun `GIVEN queries differing in case and spaces WHEN search THEN they share one cache entry`() = runTest {
        // Given
        remote.defaultSearchResult = Outcome.Success(listOf(aShow()))
        // When
        repository.search(PADDED_MIXED_CASE_QUERY)
        repository.search(QUERY)
        // Then
        assertEquals(1, remote.searchedQueries.size)
        assertEquals(listOf(TRIMMED_MIXED_CASE_QUERY), remote.searchedQueries)
    }

    @Test
    fun `GIVEN cached detail within ttl WHEN getById THEN remote not called`() = runTest {
        // Given
        remote.detailResult = Outcome.Success(aShow(id = 54723))
        repository.getById(54723)
        // When
        val result = repository.getById(54723)
        // Then
        assertEquals(Outcome.Success(aShow(id = 54723)), result)
        assertEquals(1, remote.requestedIds.size)
    }

    @Test
    fun `GIVEN detail failure WHEN getById again THEN remote is called again`() = runTest {
        // Given
        remote.detailResult = Outcome.Failure(DataError.Server(503))
        repository.getById(54723)
        // When
        repository.getById(54723)
        // Then
        assertEquals(2, remote.requestedIds.size)
    }

    @Test
    fun `GIVEN search ongoing WHEN cancelled THEN nothing is cached and no failure is returned`() = runTest {
        // Given
        remote.defaultSearchResult = Outcome.Success(listOf(aShow()))
        remote.searchDelayMs = 1_000
        val job = launch { repository.search(QUERY) }
        advanceTimeBy(500)
        // When
        job.cancelAndJoin()
        remote.searchDelayMs = 0
        repository.search(QUERY)
        // Then
        assertTrue(job.isCancelled)
        assertEquals(2, remote.searchedQueries.size)
    }

    private companion object {
        const val QUERY = "from"
        const val PADDED_MIXED_CASE_QUERY = "  FROM "
        const val TRIMMED_MIXED_CASE_QUERY = "FROM"
        const val OLD_NAME = "Old"
        const val NEW_NAME = "New"
    }
}
```

## Checklist of cases
- Search hit within TTL → cached value, remote not called.
- Search after TTL → remote called again, new value returned and stored.
- Search failure → returned as is, not cached; next call refetches.
- Normalized key: different case/spaces share one entry; remote gets the normalized query.
- Detail hit within TTL → remote not called.
- Detail failure → not cached.
- Search and detail caches are independent (a search never fills the detail cache).
- Cancelled request → job cancelled (no `Failure`), nothing stored.
