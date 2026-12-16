package com.alvarorevilla.showscout.feature.shows.domain.repository

import com.alvarorevilla.showscout.feature.shows.domain.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.SearchQuery
import com.alvarorevilla.showscout.feature.shows.domain.model.Show

/** The shows port; callers never know whether the cache or the network answered. */
interface ShowRepository {
    suspend fun search(query: SearchQuery): ShowOutcome<List<Show>>

    /** The first page of the TVMaze index, ordered by id. */
    suspend fun getIndex(): ShowOutcome<List<Show>>

    suspend fun getById(id: Int): ShowOutcome<Show>
}
