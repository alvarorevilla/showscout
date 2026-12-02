# Mapper (DTO → domain)

- **Module:** `:feature:shows:data` · pkg `data.remote.mapper`
- Top-level `internal` extension function; drops invalid items by returning null.

```kotlin
internal fun ShowDto.toDomain(): Show? {
    val id = id ?: return null
    val name = name?.takeIf { it.isNotBlank() } ?: return null
    return Show(
        id = id,
        name = name,
        genres = genres.orEmpty(),
        premiered = premiered,
        rating = rating?.average,
        language = language,
        status = status,
        network = network?.name,
        officialSite = officialSite,
        imageUrl = image?.medium,
        summary = summary.orEmpty().stripHtml(),
    )
}
```
