package com.alvarorevilla.showscout.feature.shows.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.usecase.UseCase
import com.alvarorevilla.showscout.feature.shows.domain.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.SearchQuery
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import javax.inject.Inject

/**
 * Searches shows by free text. The rules on the text (normalized, 2 to 100 characters) are
 * [SearchQuery]'s: a query too short to search cannot be built, so it never reaches the repository
 * or the network. *Rejected:* taking a `String` and returning an empty success for a short one,
 * which kept the rule here and a copy of it in the screen. Failures from the repository are
 * propagated untouched; this class never catches.
 */
public class SearchShowsUseCase @Inject constructor(private val repository: ShowRepository) :
    UseCase<SearchQuery, ShowOutcome<List<Show>>> {

    override suspend fun invoke(params: SearchQuery): ShowOutcome<List<Show>> =
        repository.search(params)
}
