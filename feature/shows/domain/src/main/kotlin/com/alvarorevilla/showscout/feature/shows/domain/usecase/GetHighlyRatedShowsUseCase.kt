package com.alvarorevilla.showscout.feature.shows.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.result.map
import com.alvarorevilla.showscout.core.architecture.domain.usecase.UseCase
import com.alvarorevilla.showscout.feature.shows.domain.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import javax.inject.Inject

/**
 * The start screen's shows: the first index page by rating, unrated ones out. See decision
 * "Highly rated ranking".
 */
class GetHighlyRatedShowsUseCase @Inject constructor(private val repository: ShowRepository) :
    UseCase<Unit, ShowOutcome<List<Show>>> {

    private companion object {
        const val MAX_SHOWS = 50
    }

    override suspend fun invoke(params: Unit): ShowOutcome<List<Show>> =
        repository.getIndex().map { index -> index.highlyRated() }

    // sortedByDescending is stable: equal ratings keep the index order.
    private fun List<Show>.highlyRated(): List<Show> = filter { it.rating != null }
        .sortedByDescending { it.rating }
        .take(MAX_SHOWS)
}
