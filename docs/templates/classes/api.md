# API (Retrofit interface)

- **Module:** `:feature:shows:data` · pkg `data.remote`
- One HTTP verb per function; `suspend`.

```kotlin
internal interface TvMazeApi {
    @GET("search/shows") suspend fun searchShows(@Query("q") query: String): List<SearchResultDto>
    @GET("shows/{id}")   suspend fun getShow(@Path("id") id: Int): ShowDto
}
```
