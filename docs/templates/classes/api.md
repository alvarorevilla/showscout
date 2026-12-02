# Class — API

`:feature:shows:data` · pkg `data.remote`

```kotlin
internal interface TvMazeApi {
    @GET("search/shows")
    suspend fun searchShows(@Query("q") query: String): List<SearchResultDto>

    @GET("shows/{id}")
    suspend fun getShow(@Path("id") id: Int): ShowDto
}
```
