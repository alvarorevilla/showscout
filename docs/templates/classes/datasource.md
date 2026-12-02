# Data source

- **Module:** `:feature:shows:data` · pkg `data.remote`
- Interface + `internal` impl. Returns domain models in an `Outcome`. Rethrows cancellation.

```kotlin
interface ShowRemoteDataSource {
    suspend fun search(query: String): ShowOutcome<List<Show>>
    suspend fun getById(id: Int): ShowOutcome<Show?>
}

internal class ShowRemoteDataSourceImpl @Inject constructor(
    private val api: TvMazeApi,
    private val dispatchers: AppDispatchers,
) : ShowRemoteDataSource {
    override suspend fun search(query: String): ShowOutcome<List<Show>> =
        withContext(dispatchers.io) {
            try {
                Outcome.Success(api.searchShows(query).mapNotNull { it.show?.toDomain() })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Outcome.Failure(e.toSearchError())
            }
        }
}
```
