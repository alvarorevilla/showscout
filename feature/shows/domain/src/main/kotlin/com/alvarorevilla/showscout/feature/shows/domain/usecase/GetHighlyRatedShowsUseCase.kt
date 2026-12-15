package com.alvarorevilla.showscout.feature.shows.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.result.map
import com.alvarorevilla.showscout.core.architecture.domain.usecase.UseCase
import com.alvarorevilla.showscout.feature.shows.domain.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import javax.inject.Inject

/**
 * The start screen's shows: TVMaze has no popularity listing, so the first page of its index is
 * ranked here.
 *
 * Business rule: highest rating first (ties keep the index order), shows without a rating left out,
 * at most [MAX_SHOWS]. Failures from the repository are propagated untouched.
 */
public class GetHighlyRatedShowsUseCase @Inject constructor(
    private val repository: ShowRepository
) : UseCase<Unit, ShowOutcome<List<Show>>> {

    internal companion object {
        /** Enough to browse; an index page has up to 250 shows. */
        internal const val MAX_SHOWS = 50
    }

    override suspend fun invoke(params: Unit): ShowOutcome<List<Show>> =
        repository.getIndex().map { index -> index.highlyRated() }

    // sortedByDescending is stable: equal ratings keep the index order.
    private fun List<Show>.highlyRated(): List<Show> = filter { it.rating != null }
        .sortedByDescending { it.rating }
        .take(MAX_SHOWS)
}
