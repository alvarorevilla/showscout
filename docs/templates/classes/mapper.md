# Class — mapper

Top-level `internal` extension functions. DTO → domain in data; domain → UI model in presentation. Invalid items return `null`.

```kotlin
internal fun ShowDto.toDomain(): Show? {
    val id = id ?: return null
    val name = name?.takeIf { it.isNotBlank() } ?: return null
    return Show(
        id = id,
        name = name,
        genres = genres.orEmpty(),
        premiered = premiered,
        ended = ended,
        status = status,
        language = language,
        runtimeMinutes = runtime,
        rating = rating?.average,
        network = network?.name ?: webChannel?.name,
        schedule = schedule?.toDomain(),
        officialSite = officialSite,
        imdbId = externals?.imdb,
        posterSmallUrl = image?.medium,
        posterLargeUrl = image?.original,
        summary = summary.orEmpty().stripHtml(),
    )
}
```
