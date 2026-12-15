# Class — API

`:feature:shows:data` · pkg `data.remote` · Retrofit service interface (no base type)

## Purpose
Declares the TVMaze HTTP endpoints the feature uses as suspend functions. Retrofit generates the implementation;
the interface is the only description of the remote contract.

## Why it is designed this way
- **`suspend` functions returning DTOs directly.** Retrofit throws `HttpException` for non-2xx responses and
  `IOException` for transport failures; both are mapped once by `BaseDataSource.safeCall`
  ([remote data source](remote-data-source.md)). Suspend calls are also cancelled cooperatively: when
  `flatMapLatest` cancels a stale search, the HTTP request is dropped
  ([cancellation](../../architecture/cancellation.md)).
  *Rejected:* `Response<T>` or `Call<T>` return types — they force every caller to inspect status codes and
  duplicate the error mapping.
- **`internal`.** Only the remote data source talks to the API; nothing outside the data module can bypass the
  error mapping or the cache.
- **Relative paths, no base URL here.** The base URL is a separate `@BaseUrl` binding in `:core:network`
  ([di-module](di-module.md)), so E2E tests point the same interface at a MockWebServer.
- **Only the endpoints the app uses:** `search/shows` (up to 10 results, no paging), `shows?page=0` (the first page of
  the index, for the start screen; the page is a `@Query("page")` with `0` as its default, so Retrofit encodes it like
  any other parameter) and `shows/{id}`.
- **Created by Hilt from the shared `Retrofit`** in `ShowDataModule`, reusing the single OkHttp client and `Json`.

## Rules
- One interface per remote API, named `<Api>Api`, declared `internal`.
- Every function is `suspend` and returns a DTO or a list of DTOs, never a domain type.
- Paths are relative (no leading `/`), parameters use `@Query` / `@Path`.
- No headers, base URLs or error handling here; those belong to `:core:network` and `BaseDataSource`.
- No string literals: named constants (user text in `strings.xml`).

## Template
```kotlin
private const val QUERY_PARAM = "q"
private const val ID_PARAM = "id"
private const val SEARCH_PATH = "search/shows"
private const val SHOW_PATH = "shows/{$ID_PARAM}"

private const val INDEX_PATH = "shows"
private const val PAGE_PARAM = "page"

/** The start screen reads only the first page of the index. */
private const val FIRST_PAGE = 0

/**
 * TVMaze endpoints used by the app. Suspend functions: a cancelled search drops its HTTP request.
 * Non-2xx responses throw `HttpException`, mapped once by `BaseDataSource.safeCall`. Relative
 * paths: the base URL is `@BaseUrl` in `:core:network`.
 */
internal interface TvMazeApi {
    /** Up to 10 results, no paging. */
    @GET(SEARCH_PATH)
    suspend fun searchShows(@Query(QUERY_PARAM) query: String): List<SearchResultDto>

    /**
     * One [page] of the index: up to 250 shows ordered by id, the same shape as the detail. A
     * query parameter, not part of the path, so Retrofit encodes it like any other.
     */
    @GET(INDEX_PATH)
    suspend fun getShowIndex(@Query(PAGE_PARAM) page: Int = FIRST_PAGE): List<ShowDto>

    @GET(SHOW_PATH)
    suspend fun getShowById(@Path(ID_PARAM) id: Int): ShowDto
}
```

## How to test it
The interface has no logic of its own. It is exercised end to end against MockWebServer
([test-e2e](../tests/test-e2e.md)); unit tests replace the remote data source with a fake ([fake](../tests/fake.md)).

## Common mistakes it prevents
- Status-code checks scattered across callers because the API returned `Response<T>`.
- Hardcoded hosts that make E2E tests hit the real network.
- Code outside the data layer calling the network directly and skipping cache and error mapping.
