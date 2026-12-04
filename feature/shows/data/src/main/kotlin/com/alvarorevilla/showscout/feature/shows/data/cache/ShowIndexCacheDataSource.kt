package com.alvarorevilla.showscout.feature.shows.data.cache

import com.alvarorevilla.showscout.core.architecture.data.cache.InMemoryCache
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.TimeSource

/**
 * Pages of the TVMaze index by page number, kept for [CACHE_TTL]. Separate from the search cache,
 * so a page can never collide with a query.
 */
@Singleton
internal class ShowIndexCacheDataSource @Inject constructor(
    timeSource: TimeSource.WithComparableMarks
) {
    private val cache = InMemoryCache<Int, List<Show>>(ttl = CACHE_TTL, timeSource = timeSource)

    /** `null` when absent or expired; the repository then fetches from the network. */
    suspend fun get(page: Int): List<Show>? = cache.get(page)

    /** Called only after a successful fetch: failures are never cached. */
    suspend fun save(page: Int, shows: List<Show>) = cache.put(page, shows)
}
