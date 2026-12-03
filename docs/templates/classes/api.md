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
- **Only the endpoints the app uses:** `search/shows` (up to 10 results, no paging) and `shows/{id}`.
- **Created by Hilt from the shared `Retrofit`** in `ShowDataModule`, reusing the single OkHttp client and `Json`.

## Rules
- One interface per remote API, named `<Api>Api`, declared `internal`.
- Every function is `suspend` and returns a DTO or a list of DTOs, never a domain type.
- Paths are relative (no leading `/`), parameters use `@Query` / `@Path`.
- No headers, base URLs or error handling here; those belong to `:core:network` and `BaseDataSource`.
- No string literals: named constants (user text in `strings.xml`).

## Template
```kotlin
/**
 * TVMaze endpoints used by the shows feature.
 *
 * Functions throw on failure (Retrofit semantics); callers must go through
 * `BaseDataSource.safeCall`, which turns exceptions into `DataError` and rethrows cancellation.
 */
internal interface TvMazeApi {

    /** Full-text search. Returns at most 10 results and has no paging. */
    @GET(SEARCH_SHOWS_PATH)
    suspend fun searchShows(@Query(QUERY_PARAM) query: String): List<SearchResultDto>

    /** Single show by TVMaze id; HTTP 404 surfaces as `DataError.NotFound`. */
    @GET(SHOW_PATH)
    suspend fun getShow(@Path(ID_PARAM) id: Int): ShowDto
}

/** Relative paths and parameter names; annotation arguments accept compile-time constants. */
private const val SEARCH_SHOWS_PATH = "search/shows"
private const val QUERY_PARAM = "q"
private const val ID_PARAM = "id"
private const val SHOW_PATH = "shows/{$ID_PARAM}"
```

## How to test it
The interface has no logic of its own. It is exercised end to end against MockWebServer
([test-e2e](../tests/test-e2e.md)); unit tests replace the remote data source with a fake ([fake](../tests/fake.md)).

## Common mistakes it prevents
- Status-code checks scattered across callers because the API returned `Response<T>`.
- Hardcoded hosts that make E2E tests hit the real network.
- Code outside the data layer calling the network directly and skipping cache and error mapping.
