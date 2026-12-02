# Data layer (`:feature:shows:data`)

Implements the domain contracts and isolates all infrastructure (HTTP, serialization, cache). DTOs never leave this module.

## Contents
- `remote/TvMazeApi` — Retrofit interface.
- `remote/dto/*` — `@Serializable` DTOs (`SearchResultDto`, `ShowDto`, `ImageDto`, `RatingDto`, `NetworkDto`).
- `remote/mapper/ShowMapper` — `ShowDto.toDomain()` (and `Throwable.toSearchError()`).
- `remote/ShowRemoteDataSource` (+ impl).
- `cache/InMemoryShowCache`.
- `repository/ShowRepositoryImpl`.
- `di/ShowDataModule` — Hilt bindings for this feature.

## API
```kotlin
interface TvMazeApi {
    @GET("search/shows") suspend fun searchShows(@Query("q") query: String): List<SearchResultDto>
    @GET("shows/{id}")   suspend fun getShow(@Path("id") id: Int): ShowDto
}
```

## DTO → domain
DTOs have all fields nullable. The mapper resolves defaults and drops invalid items (no id/name → null):
```kotlin
internal fun ShowDto.toDomain(): Show? {
    val id = id ?: return null
    val name = name?.takeIf { it.isNotBlank() } ?: return null
    return Show(
        id = id,
        name = name,
        genres = genres.orEmpty(),
        premiered = premiered,
        rating = rating?.average,
        language = language,
        status = status,
        network = network?.name,
        officialSite = officialSite,
        imageUrl = image?.medium,
        summary = summary.orEmpty().stripHtml(),
    )
}
```

## Cache (TTL, Mutex, injected clock)
```kotlin
class InMemoryShowCache(
    private val ttl: Duration = 3.minutes,
    private val timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
) {
    private data class Entry(val shows: List<Show>, val at: ComparableTimeMark)
    private val mutex = Mutex()
    private val entries = mutableMapOf<String, Entry>()

    suspend fun get(key: String): List<Show>? = mutex.withLock {
        val e = entries[key] ?: return null
        if (e.at.elapsedNow() < ttl) e.shows else { entries.remove(key); null }
    }
    suspend fun put(key: String, shows: List<Show>) = mutex.withLock {
        entries[key] = Entry(shows, timeSource.markNow())
    }
}
```

## Repository (cache-first)
```kotlin
class ShowRepositoryImpl @Inject constructor(
    private val remote: ShowRemoteDataSource,
    private val cache: InMemoryShowCache,
) : ShowRepository {
    override suspend fun search(query: String): ShowOutcome<List<Show>> {
        val key = query.trim().lowercase()
        cache.get(key)?.let { return Outcome.Success(it) }
        return when (val result = remote.search(key)) {
            is Outcome.Success -> result.also { cache.put(key, it.value) }
            is Outcome.Failure -> result   // failures are not cached
        }
    }
}
```

## Cancellation idiom (data source)
```kotlin
try {
    Outcome.Success(api.searchShows(query).mapNotNull { it.show?.toDomain() })
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Outcome.Failure(e.toSearchError())
}
```

## Tests (write first)
- Cache hit within TTL → remote not called (`callCount == 1`).
- Cache expired → refetch and update (`TestTimeSource += ttl + 1s`, `callCount == 2`).
- Different queries cached independently; same query differing in case/space shares the entry.
- Network failure is not cached.
- Mapper: item without id/name is dropped; HTML summary is stripped.
