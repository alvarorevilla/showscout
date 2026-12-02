# Class — remote data source

`:feature:shows:data` · pkg `data.remote` · interface + `internal` impl extending `BaseDataSource`.

```kotlin
interface ShowRemoteDataSource {
    suspend fun search(query: String): ShowOutcome<List<Show>>
    suspend fun getById(id: Int): ShowOutcome<Show>
}

internal class ShowRemoteDataSourceImpl @Inject constructor(
    private val api: TvMazeApi,
    dispatchers: AppDispatchers,
) : BaseDataSource(dispatchers), ShowRemoteDataSource {

    override suspend fun search(query: String) = safeCall {
        api.searchShows(query).mapNotNull { it.show?.toDomain() }
    }

    override suspend fun getById(id: Int) = safeCall {
        requireNotNull(api.getShow(id).toDomain())
    }
}
```
