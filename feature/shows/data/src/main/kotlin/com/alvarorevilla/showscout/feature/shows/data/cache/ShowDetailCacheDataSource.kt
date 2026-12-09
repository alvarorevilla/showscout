package com.alvarorevilla.showscout.feature.shows.data.cache

import com.alvarorevilla.showscout.core.architecture.data.cache.InMemoryCache
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.TimeSource

/**
 * Show details by id, kept for [CACHE_TTL]. Separate from the search cache: different key and value,
 * and a search result never stands in for a detail.
 */
@Singleton
internal class ShowDetailCacheDataSource @Inject constructor(
    timeSource: TimeSource.WithComparableMarks
) {
    private val cache = InMemoryCache<Int, Show>(ttl = CACHE_TTL, timeSource = timeSource)

    /** `null` when absent or expired; the repository then fetches from the network. */
    suspend fun get(id: Int): Show? = cache.get(id)

    /** Called only after a successful fetch: failures are never cached. */
    suspend fun save(id: Int, show: Show) = cache.put(id, show)
}
