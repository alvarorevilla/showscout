# UI state

- **Module:** `:feature:shows:presentation` · pkg `presentation.search`
- Immutable sealed interface; one state per screen situation.

```kotlin
sealed interface SearchUiState {
    data object Idle : SearchUiState
    data object Loading : SearchUiState
    data object Empty : SearchUiState
    data class Success(val shows: List<ShowUiModel>) : SearchUiState
    data class Error(@StringRes val messageRes: Int) : SearchUiState
}
```
