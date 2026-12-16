package com.alvarorevilla.showscout.core.architecture.data.cache

import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.TimeSource
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Thread-safe cache whose entries expire [ttl] after being stored; past [maxEntries] the least
 * recently used goes. Expiry is checked on read, with no timer.
 */
class InMemoryCache<K : Any, V : Any>(
    private val ttl: Duration,
    private val timeSource: TimeSource.WithComparableMarks,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES
) {
    init {
        require(maxEntries > 0) { MAX_ENTRIES_NOT_POSITIVE }
    }

    private data class Entry<V>(val value: V, val storedAt: ComparableTimeMark)

    // Reads lock too: a read reorders the map and may evict.
    private val mutex = Mutex()

    // Access order: the first entry is the least recently used.
    private val entries = LinkedHashMap<K, Entry<V>>(INITIAL_CAPACITY, LOAD_FACTOR, ACCESS_ORDER)

    suspend fun get(key: K): V? = mutex.withLock {
        val entry = entries[key] ?: return@withLock null
        if (entry.storedAt.elapsedNow() < ttl) {
            entry.value
        } else {
            entries.remove(key)
            null
        }
    }

    suspend fun put(key: K, value: V): Unit = mutex.withLock {
        entries[key] = Entry(value, timeSource.markNow())
        if (entries.size > maxEntries) entries.remove(entries.keys.first())
    }

    internal companion object {
        /** Plenty for a session of searches; small enough to never matter in memory. */
        const val DEFAULT_MAX_ENTRIES = 50
        private const val INITIAL_CAPACITY = 16
        private const val LOAD_FACTOR = 0.75f
        private const val ACCESS_ORDER = true
        private const val MAX_ENTRIES_NOT_POSITIVE = "maxEntries must be positive"
    }
}
