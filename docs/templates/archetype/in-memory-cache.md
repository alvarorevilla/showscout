# Archetype — InMemoryCache

`:core:architecture:data` · pkg `core.architecture.data.cache`

```kotlin
class InMemoryCache<K : Any, V : Any>(
    private val ttl: Duration,
    private val timeSource: TimeSource.WithComparableMarks,
) {
    private data class Entry<V>(val value: V, val storedAt: ComparableTimeMark)

    private val mutex = Mutex()
    private val entries = mutableMapOf<K, Entry<V>>()

    suspend fun get(key: K): V? = mutex.withLock {
        val entry = entries[key] ?: return@withLock null
        if (entry.storedAt.elapsedNow() < ttl) entry.value else null.also { entries.remove(key) }
    }

    suspend fun put(key: K, value: V) = mutex.withLock {
        entries[key] = Entry(value, timeSource.markNow())
    }

    suspend fun clear() = mutex.withLock { entries.clear() }
}
```
`TimeSource.WithComparableMarks` is bound to `TimeSource.Monotonic` in `CoreDataModule`; tests use `TestTimeSource`. Used through cache data sources: [cache data source](../classes/cache-data-source.md).
