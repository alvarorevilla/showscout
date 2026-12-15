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
  after its TTL. At most `maxEntries` (50 by default) are kept: when full, the least recently used goes first (access-ordered `LinkedHashMap`). Test it with a small explicit size: the entry read last survives, the least recently used goes.
- **Injected `TimeSource.WithComparableMarks`.** Production uses `ElapsedRealtimeTimeSource` (counts deep sleep), which is immune to
  wall-clock changes (unlike `System.currentTimeMillis()`). Tests inject `TestTimeSource` and advance time
  explicitly, so TTL behavior is verified instantly with no real waits.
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
 * Thread-safe in-memory cache whose entries expire [ttl] after being stored, holding at most
 * [maxEntries]: when full, the least recently used entry goes first, so it never grows with every
 * distinct query.
 *
 * Time comes from an injected [timeSource] so production uses a clock that counts deep sleep and
 * tests advance virtual time. Expiry is checked lazily on read; there are no background timers.
 */
public class InMemoryCache<K : Any, V : Any>(
    private val ttl: Duration,
    private val timeSource: TimeSource.WithComparableMarks,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES
) {
    init {
        require(maxEntries > 0) { MAX_ENTRIES_NOT_POSITIVE }
    }

    /** Value plus the instant it was stored, used to compute its age. */
    private data class Entry<V>(val value: V, val storedAt: ComparableTimeMark)

    /** Guards [entries]; `get` mutates the map too (eviction), so reads are locked as well. */
    private val mutex = Mutex()

    /**
     * In access order: a read moves the entry to the end, so the first one is the least recently
     * used.
     */
    private val entries = LinkedHashMap<K, Entry<V>>(INITIAL_CAPACITY, LOAD_FACTOR, ACCESS_ORDER)

    /**
     * Returns the value if present and younger than [ttl]; otherwise evicts it and returns `null`.
     */
    public suspend fun get(key: K): V? = mutex.withLock {
        val entry = entries[key] ?: return@withLock null
        if (entry.storedAt.elapsedNow() < ttl) {
            entry.value
        } else {
            entries.remove(key)
            null
        }
    }

    /** Stores [value], replacing any previous entry and restarting its TTL. */
    public suspend fun put(key: K, value: V): Unit = mutex.withLock {
        entries[key] = Entry(value, timeSource.markNow())
        if (entries.size > maxEntries) entries.remove(entries.keys.first())
    }

    internal companion object {
        /**
         * Entries per cache: plenty for a session of searches, small enough to never matter in
         * memory.
         */
        internal const val DEFAULT_MAX_ENTRIES = 50
        private const val INITIAL_CAPACITY = 16
        private const val LOAD_FACTOR = 0.75f
        private const val ACCESS_ORDER = true
        private const val MAX_ENTRIES_NOT_POSITIVE = "maxEntries must be positive"
    }
}
```
`TimeSource.WithComparableMarks` is bound to `ElapsedRealtimeTimeSource` in `CoreDataModule`; tests use `TestTimeSource`.
Used through cache data sources: [cache data source](../classes/cache-data-source.md).

## How to test it
Create it with `TestTimeSource`, `put`, advance time with `timeSource += …`, then `get`: a value is returned just
before the TTL and `null` just after. See [test-cache](../tests/test-cache.md).

## Common mistakes it prevents
- Race conditions on a plain map shared by concurrent coroutines.
- TTL tests that sleep for minutes, or break when the device clock changes.
- Duplicated expiry logic in every cache data source.
