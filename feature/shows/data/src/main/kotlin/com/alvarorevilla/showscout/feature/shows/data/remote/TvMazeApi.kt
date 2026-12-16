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

private const val INDEX_PATH = "shows?page=0"

/** TVMaze endpoints; suspend, so a canceled search drops its HTTP request. */
internal interface TvMazeApi {
    @GET(SEARCH_PATH)
    suspend fun searchShows(@Query(QUERY_PARAM) query: String): List<SearchResultDto>

    @GET(INDEX_PATH)
    suspend fun getShowIndex(): List<ShowDto>

    @GET(SHOW_PATH)
    suspend fun getShowById(@Path(ID_PARAM) id: Int): ShowDto
}
