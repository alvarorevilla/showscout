package com.alvarorevilla.showscout.feature.shows.data.remote

import com.alvarorevilla.showscout.feature.shows.domain.error.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.Show

/**
 * Remote source of shows. An interface so the repository is tested with a fake, without HTTP.
 * Returns domain models: DTOs never leave this source.
 */
internal interface ShowRemoteDataSource {
    suspend fun search(query: String): ShowOutcome<List<Show>>

    suspend fun getById(id: Int): ShowOutcome<Show>

    suspend fun getIndex(page: Int): ShowOutcome<List<Show>>
}
