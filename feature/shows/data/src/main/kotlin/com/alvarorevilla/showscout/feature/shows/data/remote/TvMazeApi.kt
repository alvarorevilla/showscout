package com.alvarorevilla.showscout.feature.shows.data.remote

import com.alvarorevilla.showscout.feature.shows.data.remote.dto.SearchResultDto
import com.alvarorevilla.showscout.feature.shows.data.remote.dto.ShowDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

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
