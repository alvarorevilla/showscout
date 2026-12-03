package com.alvarorevilla.showscout.feature.shows.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.architecture.domain.usecase.UseCase
import com.alvarorevilla.showscout.feature.shows.domain.error.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import javax.inject.Inject

/** Shortest query worth a request; shorter ones match almost everything. */
private const val MIN_QUERY_LENGTH = 2

/**
 * Searches shows by free text.
 *
 * Business rule: queries shorter than [MIN_QUERY_LENGTH] after trimming are not searched and yield
 * an empty success, so the repository and the network are never called for them. Failures from the
 * repository are propagated untouched; this class never catches.
 */
class SearchShowsUseCase @Inject constructor(private val repository: ShowRepository) :
    UseCase<String, ShowOutcome<List<Show>>> {

    override suspend fun invoke(params: String): ShowOutcome<List<Show>> {
        val query = params.trim()
        if (query.length < MIN_QUERY_LENGTH) return Outcome.Success(emptyList())
        return repository.search(query)
    }
}
