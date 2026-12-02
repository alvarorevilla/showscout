# Class — state

`:feature:shows:presentation` · one file per type.

```kotlin
// SearchState.kt
data class SearchState(
    val query: String = "",
    val content: SearchContent = SearchContent.Idle,
)

// SearchContent.kt
sealed interface SearchContent {
    data object Idle : SearchContent
    data object Loading : SearchContent
    data object Empty : SearchContent
    data class Success(val shows: List<ShowUiModel>) : SearchContent
    data class Error(@StringRes val messageRes: Int) : SearchContent
}
```
