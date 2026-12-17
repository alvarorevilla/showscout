package com.alvarorevilla.showscout.feature.shows.data.cache

import com.alvarorevilla.showscout.core.architecture.data.cache.InMemoryCache
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.TimeSource

/** Search results by normalized query; the repository lowercases the key. */
@Singleton
internal class ShowSearchCacheDataSource @Inject constructor(
    timeSource: TimeSource.WithComparableMarks
) {
    private val cache = InMemoryCache<String, List<Show>>(ttl = cacheTtl, timeSource = timeSource)

    suspend fun get(query: String): List<Show>? = cache.get(query)

    suspend fun save(query: String, shows: List<Show>) = cache.put(query, shows)
}
