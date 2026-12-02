# Test — fake

`:feature:shows:testing` (shared by domain and presentation tests). Configurable result + recorded calls.

```kotlin
class FakeShowRepository : ShowRepository {
    var searchResult: ShowOutcome<List<Show>> = Outcome.Success(emptyList())
    var detailResult: ShowOutcome<Show> = Outcome.Failure(DataError.Unknown)
    val searchedQueries = mutableListOf<String>()
    var searchDelayMs: Map<String, Long> = emptyMap()

    override suspend fun search(query: String): ShowOutcome<List<Show>> {
        searchedQueries += query
        delay(searchDelayMs[query] ?: 0)
        return searchResult
    }

    override suspend fun getById(id: Int) = detailResult
}
```
Fixtures (`aShow(id = 1, name = "Girls")`) live next to it.
