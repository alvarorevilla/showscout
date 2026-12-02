# Class — UI model

`:feature:shows:presentation` · pkg `presentation.model` · pre-formatted for display.

```kotlin
data class ShowUiModel(
    val id: Int,
    val name: String,
    val subtitle: String,      // "2012 · Drama, Comedy"
    val rating: String?,       // "6.6"
    val posterUrl: String?,
)

internal fun Show.toUiModel() = ShowUiModel(
    id = id,
    name = name,
    subtitle = listOfNotNull(premiered?.take(4), genres.takeIf { it.isNotEmpty() }?.joinToString()).joinToString(" · "),
    rating = rating?.toString(),
    posterUrl = posterSmallUrl,
)
```
