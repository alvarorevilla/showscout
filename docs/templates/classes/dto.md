# DTO

- **Module:** `:feature:shows:data` · pkg `data.remote.dto`
- All fields nullable; no business logic; `@Serializable`.

```kotlin
@Serializable
data class ShowDto(
    val id: Int? = null,
    val name: String? = null,
    val genres: List<String>? = null,
    val premiered: String? = null,
    val rating: RatingDto? = null,
    val language: String? = null,
    val status: String? = null,
    val network: NetworkDto? = null,
    val officialSite: String? = null,
    val image: ImageDto? = null,
    val summary: String? = null,
)
```
