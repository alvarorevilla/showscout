# Class — event

User events and internal results, both reduced by the reducer.

```kotlin
// SearchEvent.kt
sealed interface SearchEvent {
    // user
    data class QueryChanged(val query: String) : SearchEvent
    data object Retry : SearchEvent
    data class ShowClicked(val showId: Int) : SearchEvent
    // internal results
    data object Cleared : SearchEvent
    data object Loading : SearchEvent
    data class Loaded(val shows: List<Show>) : SearchEvent
    data class Failed(val error: DataError) : SearchEvent
}
```
