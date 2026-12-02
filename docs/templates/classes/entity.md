# Class — entity

`:feature:shows:domain` · pkg `domain.model` · immutable; essential fields non-null.

```kotlin
data class Show(
    val id: Int,
    val name: String,
    val genres: List<String>,
    val premiered: String?,
    val ended: String?,
    val status: String?,
    val language: String?,
    val runtimeMinutes: Int?,
    val rating: Double?,
    val network: String?,
    val schedule: Schedule?,
    val officialSite: String?,
    val imdbId: String?,
    val posterSmallUrl: String?,
    val posterLargeUrl: String?,
    val summary: String,
)
```
