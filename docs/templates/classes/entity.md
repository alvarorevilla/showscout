# Entity (domain model)

- **Module:** `:feature:shows:domain` · pkg `domain.model`
- Immutable `data class`; essential fields non-null (the mapper resolves defaults).

```kotlin
data class Show(
    val id: Int,
    val name: String,
    val genres: List<String>,
    val premiered: String?,
    val rating: Double?,
    val language: String?,
    val status: String?,
    val network: String?,
    val officialSite: String?,
    val imageUrl: String?,
    val summary: String,
)
```
