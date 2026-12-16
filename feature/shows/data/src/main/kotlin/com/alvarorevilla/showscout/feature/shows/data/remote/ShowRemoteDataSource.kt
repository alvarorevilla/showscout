package com.alvarorevilla.showscout.feature.shows.data.remote

import com.alvarorevilla.showscout.feature.shows.domain.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.Show

/** An interface so the repository is tested with a fake; DTOs never leave this source. */
internal interface ShowRemoteDataSource {
    suspend fun searchShows(query: String): ShowOutcome<List<Show>>

    suspend fun getShowById(id: Int): ShowOutcome<Show>

    suspend fun getShowIndex(): ShowOutcome<List<Show>>
}
