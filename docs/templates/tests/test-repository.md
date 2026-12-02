# Test — repository

`:feature:shows:data` · fake remote with `callCount`, real cache data sources with `TestTimeSource`.

```kotlin
class ShowRepositoryImplTest {
    private val timeSource = TestTimeSource()
    private val remote = FakeShowRemoteDataSource()
    private val repository = ShowRepositoryImpl(
        remote = remote,
        searchCache = ShowSearchCacheDataSource(timeSource),
        detailCache = ShowDetailCacheDataSource(timeSource),
    )

    @Test
    fun `GIVEN cached query within ttl WHEN search THEN remote not called`() = runTest {
        remote.searchResult = Outcome.Success(listOf(aShow()))
        repository.search("girls")
        timeSource += 4.minutes

        repository.search("girls")

        assertEquals(1, remote.searchCalls)
    }

    @Test
    fun `GIVEN expired cache WHEN search THEN fetches again`() = runTest {
        remote.searchResult = Outcome.Success(listOf(aShow()))
        repository.search("girls")
        timeSource += 6.minutes

        repository.search("girls")

        assertEquals(2, remote.searchCalls)
    }

    @Test
    fun `GIVEN network failure WHEN search THEN failure is not cached`() = runTest {
        remote.searchResult = Outcome.Failure(DataError.Network)
        repository.search("girls")
        remote.searchResult = Outcome.Success(listOf(aShow()))

        repository.search("girls")

        assertEquals(2, remote.searchCalls)
    }
}
```
