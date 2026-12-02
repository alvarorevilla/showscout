# Domain layer (`:feature:shows:domain`)

Pure business layer. No Android UI, no Retrofit, no Compose — only models, contracts and use cases (DI annotations allowed).

## Contents
- `model/Show` — domain entity.
- `repository/ShowRepository` — repository **interface** (implemented in `data`).
- `usecase/SearchShowsUseCase`, `usecase/GetShowUseCase`.
- `error/SearchError` — sealed error type, and the `ShowOutcome` typealias.

## Entity
```kotlin
data class Show(
    val id: Int,
    val name: String,
    val genres: List<String>,
    val premiered: String?,   // e.g. "2012-04-15"
    val rating: Double?,      // 0..10
    val language: String?,
    val status: String?,      // Running / Ended
    val network: String?,
    val officialSite: String?,
    val imageUrl: String?,    // poster
    val summary: String,      // plain text (HTML stripped in the mapper)
)
```

## Repository contract
```kotlin
interface ShowRepository {
    suspend fun search(query: String): ShowOutcome<List<Show>>
    suspend fun getById(id: Int): ShowOutcome<Show?>
}
```

## Use cases
```kotlin
class SearchShowsUseCase @Inject constructor(private val repository: ShowRepository) {
    suspend operator fun invoke(query: String): ShowOutcome<List<Show>> {
        val q = query.trim()
        if (q.length < MIN_QUERY_LENGTH) return Outcome.Success(emptyList())
        return repository.search(q)
    }
    private companion object { const val MIN_QUERY_LENGTH = 2 }
}

class GetShowUseCase @Inject constructor(private val repository: ShowRepository) {
    suspend operator fun invoke(id: Int): ShowOutcome<Show?> = repository.getById(id)
}
```

## Errors
```kotlin
sealed interface SearchError { data object Network; data object RateLimited; data object Unknown }
typealias ShowOutcome<T> = Outcome<T, SearchError>  // Outcome lives in :core:common
```
Use cases never catch exceptions; they apply business rules and propagate the repository's `Outcome`.

## Tests (write first)
- `GIVEN repository returns shows WHEN invoke THEN returns them`
- `GIVEN blank/short query WHEN invoke THEN returns empty without calling repository`
- `GIVEN repository failure WHEN invoke THEN propagates the Failure`
