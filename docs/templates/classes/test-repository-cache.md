# Test — repository / cache

- **Location:** `:feature:shows:data` `src/test`
- Fake remote with `callCount` + `TestTimeSource`.

```kotlin
private val timeSource = TestTimeSource()
private val remote = FakeShowRemoteDataSource()
private val repository = ShowRepositoryImpl(remote, InMemoryShowCache(timeSource = timeSource))

@Test
fun `GIVEN cached query within TTL WHEN search THEN remote not called`() = runTest {
    remote.result = Outcome.Success(listOf(aShow))
    repository.search("girls")
    timeSource += 2.minutes
    repository.search("girls")
    assertEquals(1, remote.callCount)
}

@Test
fun `GIVEN cache expired WHEN search THEN refetches and updates`() = runTest {
    remote.result = Outcome.Success(listOf(aShow))
    repository.search("girls")
    timeSource += 4.minutes
    repository.search("girls")
    assertEquals(2, remote.callCount)
}

@Test
fun `GIVEN network failure WHEN search THEN not cached`() = runTest {
    remote.result = Outcome.Failure(SearchError.Network)
    repository.search("girls")
    remote.result = Outcome.Success(listOf(aShow))
    repository.search("girls")
    assertEquals(2, remote.callCount)
}
```
