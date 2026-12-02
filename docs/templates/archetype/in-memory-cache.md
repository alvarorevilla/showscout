# Archetype — InMemoryCache

`:core:architecture:data` · pkg `core.architecture.data.cache`

## Purpose
A generic, typed key-value store with time-based expiry. Cache data sources delegate to it so TTL handling,
thread safety and clock handling are written and tested once (see [cache](../../architecture/cache.md)).

## Why it is designed this way
- **Generic engine, separate cache data sources.** `InMemoryCache<K, V>` knows nothing about shows; each feature
  wraps it in a small class per responsibility (search results by query, detail by id). Separate instances keep
  key spaces and types apart and let each be injected where needed.
- **`Mutex` guards both reads and writes.** The backing `mutableMapOf` is not thread-safe, and `get` is not
  read-only: it removes an expired entry. Concurrent searches on the IO pool could otherwise corrupt the map.
  A coroutine `Mutex` suspends instead of blocking a thread, unlike `synchronized`.
- **Expiry checked on read (lazy).** No timers or background jobs: an entry is evicted the first time it is read
  after its TTL. With at most a handful of entries, memory held by stale entries is negligible.
- **Injected `TimeSource.WithComparableMarks`.** Production uses `TimeSource.Monotonic`, which is immune to
  wall-clock changes (unlike `System.currentTimeMillis()`). Tests inject `TestTimeSource` and advance time
  explicitly, so TTL behaviour is verified instantly with no real waits.
- **`ttl` as a constructor parameter.** The 5-minute value is a product decision made by the cache data source,
  not by the engine.
- **In memory only.** Results must survive screen recreation, not process death; cache data sources are
  `@Singleton`, which gives app-scope lifetime without the cost of a database.
- **`suspend` API.** Required by `Mutex`; it also fits the `read`/`write` lambdas of `BaseRepository.cacheFirst`.

## Rules
- Do not inject `InMemoryCache` directly into repositories; wrap it in a cache data source.
- Keys must have stable `equals`/`hashCode` (strings, ids, data classes); normalize them before use.
- Store immutable values only; the cache returns the same instance it stored.
- Never construct a `TimeSource` inside the cache or a cache data source; always inject it.

## Template
```kotlin
/**
 * Thread-safe in-memory cache whose entries expire [ttl] after being stored.
 *
 * Time comes from an injected [timeSource] so production uses a monotonic clock and tests advance
 * virtual time. Expiry is checked lazily on read; there are no background timers.
 */
class InMemoryCache<K : Any, V : Any>(
    private val ttl: Duration,
    private val timeSource: TimeSource.WithComparableMarks,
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
```
`TimeSource.WithComparableMarks` is bound to `TimeSource.Monotonic` in `CoreDataModule`; tests use `TestTimeSource`.
Used through cache data sources: [cache data source](../classes/cache-data-source.md).

## How to test it
Create it with `TestTimeSource`, `put`, advance time with `timeSource += …`, then `get`: a value is returned just
before the TTL and `null` just after. See [test-cache](../tests/test-cache.md).

## Common mistakes it prevents
- Race conditions on a plain map shared by concurrent coroutines.
- TTL tests that sleep for minutes, or break when the device clock changes.
- Duplicated expiry logic in every cache data source.
