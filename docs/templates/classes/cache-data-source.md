# Class — cache data source

`:feature:shows:data` · pkg `data.cache` · one per responsibility, `@Singleton`, delegates to `InMemoryCache`.

```kotlin
@Singleton
class ShowSearchCacheDataSource @Inject constructor(timeSource: TimeSource.WithComparableMarks) {
    private val cache = InMemoryCache<String, List<Show>>(ttl = TTL, timeSource = timeSource)

    suspend fun get(query: String): List<Show>? = cache.get(query)
    suspend fun save(query: String, shows: List<Show>) = cache.put(query, shows)

    private companion object { val TTL = 5.minutes }
}
```
`ShowDetailCacheDataSource` is identical with `InMemoryCache<Int, Show>`.
