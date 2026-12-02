# Class — use case

`:feature:shows:domain` · pkg `domain.usecase` · implements `UseCase<P, R>`; business rules only; no try/catch.

```kotlin
class SearchShowsUseCase @Inject constructor(
    private val repository: ShowRepository,
) : UseCase<String, ShowOutcome<List<Show>>> {

    override suspend fun invoke(params: String): ShowOutcome<List<Show>> {
        val query = params.trim()
        if (query.length < MIN_QUERY_LENGTH) return Outcome.Success(emptyList())
        return repository.search(query)
    }

    private companion object { const val MIN_QUERY_LENGTH = 2 }
}
```
