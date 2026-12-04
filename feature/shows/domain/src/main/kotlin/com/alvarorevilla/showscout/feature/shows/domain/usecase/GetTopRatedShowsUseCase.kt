package com.alvarorevilla.showscout.feature.shows.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.architecture.domain.usecase.UseCase
import com.alvarorevilla.showscout.feature.shows.domain.error.ShowOutcome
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
class GetTopRatedShowsUseCase @Inject constructor(private val repository: ShowRepository) :
    UseCase<Unit, ShowOutcome<List<Show>>> {

    companion object {
        /** Enough to browse; the index page has about 240 shows. */
        const val MAX_SHOWS = 50
    }

    override suspend fun invoke(params: Unit): ShowOutcome<List<Show>> =
        when (val index = repository.getIndex()) {
            is Outcome.Success -> Outcome.Success(index.value.topRated())
            is Outcome.Failure -> index
        }

    // sortedByDescending is stable: equal ratings keep the index order.
    private fun List<Show>.topRated(): List<Show> = mapNotNull { show ->
        show.rating?.let {
            show to
                it
        }
    }
        .sortedByDescending { (_, rating) -> rating }
        .take(MAX_SHOWS)
        .map { (show, _) -> show }
}
