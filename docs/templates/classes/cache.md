# In-memory cache (TTL)

- **Module:** `:feature:shows:data` · pkg `data.cache`
- TTL + `Mutex` + injected `TimeSource`. Network stays outside the lock. Only successful results cached. Provided as `@Singleton`.

```kotlin
class InMemoryShowCache(
    private val ttl: Duration = 3.minutes,
    private val timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
) {
    private data class Entry(val shows: List<Show>, val at: ComparableTimeMark)
    private val mutex = Mutex()
    private val entries = mutableMapOf<String, Entry>()

    suspend fun get(key: String): List<Show>? = mutex.withLock {
        val e = entries[key] ?: return null
        if (e.at.elapsedNow() < ttl) e.shows else { entries.remove(key); null }
    }
    suspend fun put(key: String, shows: List<Show>) = mutex.withLock {
        entries[key] = Entry(shows, timeSource.markNow())
    }
}
```
