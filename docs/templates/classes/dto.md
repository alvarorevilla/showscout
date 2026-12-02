# Class — DTO

`:feature:shows:data` · pkg `data.remote.dto` · all fields nullable, no logic.

```kotlin
@Serializable
data class ShowDto(
    val id: Int? = null,
    val name: String? = null,
    val genres: List<String>? = null,
    val premiered: String? = null,
    val ended: String? = null,
    val status: String? = null,
    val language: String? = null,
    val runtime: Int? = null,
    val rating: RatingDto? = null,
    val network: NetworkDto? = null,
    val webChannel: NetworkDto? = null,
    val schedule: ScheduleDto? = null,
    val officialSite: String? = null,
    val externals: ExternalsDto? = null,
    val image: ImageDto? = null,
    val summary: String? = null,
)

@Serializable
data class SearchResultDto(val score: Double? = null, val show: ShowDto? = null)
```
