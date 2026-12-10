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
private const val PAGE_PARAM = "page"
private const val INDEX_PATH = "shows"

/**
 * TVMaze endpoints used by the app. Suspend functions: a cancelled search drops its HTTP request.
 * Non-2xx responses throw `HttpException`, mapped once by `BaseDataSource.safeCall`. Relative paths:
 * the base URL is `@BaseUrl` in `:core:network`.
 */
internal interface TvMazeApi {
    /** Up to 10 results, no paging. */
    @GET(SEARCH_PATH)
    suspend fun searchShows(@Query(QUERY_PARAM) query: String): List<SearchResultDto>

    /**
     * One page of the index: up to 250 shows ordered by id (page 0 has 240 today), the same shape
     * as the detail.
     */
    @GET(INDEX_PATH)
    suspend fun getShowIndex(@Query(PAGE_PARAM) page: Int): List<ShowDto>

    @GET(SHOW_PATH)
    suspend fun getShow(@Path(ID_PARAM) id: Int): ShowDto
}
