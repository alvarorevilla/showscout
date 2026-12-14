package com.alvarorevilla.showscout.feature.shows.domain.repository

import com.alvarorevilla.showscout.feature.shows.domain.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.Show

/**
 * Port of the shows feature: what the domain needs, defined here and implemented by the data layer
 * (`ShowRepositoryImpl`). Callers never know whether the cache or the network answered.
 * Functions are main-safe and never throw for expected failures: they return a [ShowOutcome].
 */
interface ShowRepository {
    /**
     * Shows matching [query] (already normalized by the use case: trimmed, single spaces, long
     * enough).
     */
    suspend fun search(query: String): ShowOutcome<List<Show>>

    /** The first page of the TVMaze index (shows ordered by id), for the start screen. */
    suspend fun getIndex(): ShowOutcome<List<Show>>

    /** The show with [id], or `DataError.NotFound` when it no longer exists. */
    suspend fun getById(id: Int): ShowOutcome<Show>
}
