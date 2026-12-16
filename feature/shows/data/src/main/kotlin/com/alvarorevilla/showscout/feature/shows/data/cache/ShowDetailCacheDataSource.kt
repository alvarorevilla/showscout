package com.alvarorevilla.showscout.feature.shows.data.cache

import com.alvarorevilla.showscout.core.architecture.data.cache.InMemoryCache
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.TimeSource

/** Show details by id; a search result never stands in for a detail. */
@Singleton
internal class ShowDetailCacheDataSource @Inject constructor(
    timeSource: TimeSource.WithComparableMarks
) {
    private val cache = InMemoryCache<Int, Show>(ttl = cacheTtl, timeSource = timeSource)

    suspend fun get(id: Int): Show? = cache.get(id)

    suspend fun save(id: Int, show: Show) = cache.put(id, show)
}
