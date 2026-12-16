package com.alvarorevilla.showscout.feature.shows.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.usecase.UseCase
import com.alvarorevilla.showscout.feature.shows.domain.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.SearchQuery
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import javax.inject.Inject

class SearchShowsUseCase @Inject constructor(private val repository: ShowRepository) :
    UseCase<SearchQuery, ShowOutcome<List<Show>>> {

    override suspend fun invoke(params: SearchQuery): ShowOutcome<List<Show>> =
        repository.search(params)
}
