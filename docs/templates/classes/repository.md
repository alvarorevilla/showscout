# Class — repository

Interface in domain, implementation in data extending `BaseRepository`.

```kotlin
// :feature:shows:domain · domain.repository
interface ShowRepository {
    suspend fun search(query: String): ShowOutcome<List<Show>>
    suspend fun getById(id: Int): ShowOutcome<Show>
}

// :feature:shows:data · data.repository
internal class ShowRepositoryImpl @Inject constructor(
    private val remote: ShowRemoteDataSource,
    private val searchCache: ShowSearchCacheDataSource,
    private val detailCache: ShowDetailCacheDataSource,
) : BaseRepository(), ShowRepository {

    override suspend fun search(query: String) = cacheFirst(
        key = query.trim().lowercase(),
        read = searchCache::get,
        write = searchCache::save,
        fetch = { remote.search(query.trim()) },
    )

    override suspend fun getById(id: Int) = cacheFirst(
        key = id,
        read = detailCache::get,
        write = detailCache::save,
        fetch = { remote.getById(id) },
    )
}
```
