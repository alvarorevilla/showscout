package com.alvarorevilla.showscout.core.architecture.data.cache

import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.TimeSource
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Thread-safe in-memory cache whose entries expire [ttl] after being stored.
 *
 * Time comes from an injected [timeSource] so production uses a monotonic clock and tests advance
 * virtual time. Expiry is checked lazily on read; there are no background timers.
 */
class InMemoryCache<K : Any, V : Any>(
    private val ttl: Duration,
    private val timeSource: TimeSource.WithComparableMarks
) {
    /** Value plus the instant it was stored, used to compute its age. */
    private data class Entry<V>(val value: V, val storedAt: ComparableTimeMark)

    /** Guards [entries]; `get` mutates the map too (eviction), so reads are locked as well. */
    private val mutex = Mutex()
    private val entries = mutableMapOf<K, Entry<V>>()

    /** Returns the value if present and younger than [ttl]; otherwise evicts it and returns `null`. */
    suspend fun get(key: K): V? = mutex.withLock {
        val entry = entries[key] ?: return@withLock null
        if (entry.storedAt.elapsedNow() < ttl) entry.value else null.also { entries.remove(key) }
    }

    /** Stores [value], replacing any previous entry and restarting its TTL. */
    suspend fun put(key: K, value: V) = mutex.withLock {
        entries[key] = Entry(value, timeSource.markNow())
    }

    /** Removes every entry. */
    suspend fun clear() = mutex.withLock { entries.clear() }
}
