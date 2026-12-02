# Use case

- **Module:** `:feature:shows:domain` · pkg `domain.usecase`
- `suspend operator fun invoke`; one responsibility; no state; no try/catch (propagates the Outcome).

```kotlin
class SearchShowsUseCase @Inject constructor(private val repository: ShowRepository) {
    suspend operator fun invoke(query: String): ShowOutcome<List<Show>> {
        val q = query.trim()
        if (q.length < MIN_QUERY_LENGTH) return Outcome.Success(emptyList())
        return repository.search(q)
    }
    private companion object { const val MIN_QUERY_LENGTH = 2 }
}
```
