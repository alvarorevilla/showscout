package com.alvarorevilla.showscout.feature.shows.data.cache

import com.alvarorevilla.showscout.core.architecture.data.cache.InMemoryCache
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource

/** Statement requirement: entries live 2–5 minutes; the maximum keeps the most hits. */
private val TTL = 5.minutes

/**
 * Search results by normalized query, kept for [TTL]. App-scoped (`@Singleton`) so results
 * survive screen recreation. Thread safety and expiry belong to [InMemoryCache]; this class only
 * fixes the key/value types and the TTL, so search and detail entries can never collide.
 */
@Singleton
internal class ShowSearchCacheDataSource @Inject constructor(
    timeSource: TimeSource.WithComparableMarks
) {
    private val cache = InMemoryCache<String, List<Show>>(ttl = TTL, timeSource = timeSource)

    /** `null` when absent or expired; the repository then fetches from the network. */
    suspend fun get(query: String): List<Show>? = cache.get(query)

    /** Called only after a successful fetch: failures are never cached. */
    suspend fun save(query: String, shows: List<Show>) = cache.put(query, shows)
}
