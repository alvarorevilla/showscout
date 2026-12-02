# Class — effect

One-off actions delivered once through a `Channel`.

```kotlin
// SearchEffect.kt
sealed interface SearchEffect {
    data class NavigateToDetail(val showId: Int) : SearchEffect
}
```
