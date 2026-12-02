# Repository (interface in domain, impl in data)

- Interface: `:feature:shows:domain` · pkg `domain.repository`
- Impl: `:feature:shows:data` · pkg `data.repository` — cache-first, `@Singleton`, only Success cached.

```kotlin
// domain
interface ShowRepository {
    suspend fun search(query: String): ShowOutcome<List<Show>>
    suspend fun getById(id: Int): ShowOutcome<Show?>
}

// data
@Singleton
internal class ShowRepositoryImpl @Inject constructor(
    private val remote: ShowRemoteDataSource,
    private val cache: InMemoryShowCache,
) : ShowRepository {
    override suspend fun search(query: String): ShowOutcome<List<Show>> {
        val key = query.trim().lowercase()
        cache.get(key)?.let { return Outcome.Success(it) }
        return when (val result = remote.search(key)) {
            is Outcome.Success -> result.also { cache.put(key, it.value) }
            is Outcome.Failure -> result
        }
    }
    override suspend fun getById(id: Int): ShowOutcome<Show?> = remote.getById(id)
}
```
