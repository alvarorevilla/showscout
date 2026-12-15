# Class — cache data source

`:feature:shows:data` · pkg `data.cache` · `@Singleton`, delegates to `InMemoryCache<K, V>`

## Purpose
Keeps recently fetched results in memory for 5 minutes so repeated searches and re-opened details do not hit the
network. There is one cache data source per responsibility: `ShowSearchCacheDataSource` (normalized query →
`List<Show>`), `ShowDetailCacheDataSource` (show id → `Show`) and `ShowIndexCacheDataSource` (the start list).

## Why it is designed this way
- **Three separate, typed cache data sources over a generic engine.** Each one names a responsibility and fixes its
  key and value types, so the repository cannot store a list under an id or a show under a query. The generic
  [InMemoryCache](../archetype/in-memory-cache.md) holds the hard parts once (TTL, `Mutex`, expiry on read).
  *Rejected:* injecting a raw `InMemoryCache<Any, Any>` or one shared cache keyed by strings — it loses type safety,
  mixes invalidation of unrelated data and cannot be tested per responsibility.
- **Composition, not inheritance.** The data source owns a private cache instance and exposes only `get` / `save`;
  consumers cannot depend on engine details.
- **`@Singleton`.** The cache lives in the app scope, so it survives configuration changes and navigation between
  search and detail.
- **Injected `TimeSource.WithComparableMarks`.** Production binds `ElapsedRealtimeTimeSource` (counts deep sleep, immune to wall-clock
  changes); tests pass `TestTimeSource` and advance time without real waits.
- **TTL as a named constant (5 minutes):** TVMaze data changes rarely, while a short TTL still bounds staleness and
  memory.
- **Stores domain models**, not DTOs, so a cache hit needs no re-mapping. Normalizing the key is the repository's
  job ([repository](repository.md)).

## Rules
- One class per cached responsibility, named `<Entity><Purpose>CacheDataSource`, annotated `@Singleton`
  (enforced by Konsist) and `internal`: only the repository uses it.
- Inject the time source; never call `System.currentTimeMillis()`, `TimeSource.Monotonic` or `SystemClock` directly.
- Expose only `suspend fun get(key): V?` and `suspend fun save(key, value)`.
- Key and value types are concrete; values are immutable domain models.

## Template
```kotlin
// :feature:shows:data · CacheTtl.kt
/**
 * How long search results, show details and the index page stay valid: one value for the three
 * caches. Five minutes keeps the most cache hits while a show's data rarely changes in that time.
 * *Rejected:* a shorter TTL (more requests for the same data); a TTL per cache (three values to
 * keep apart with no difference in how fast the data changes).
 */
internal val cacheTtl = 5.minutes

// :feature:shows:data · ShowSearchCacheDataSource.kt
/**
 * Search results by normalized query, kept for [cacheTtl]. App-scoped (`@Singleton`) so results
 * survive screen recreation. Thread safety and expiry belong to [InMemoryCache]; this class only
 * fixes the key/value types and the TTL, so search and detail entries can never collide.
 */
@Singleton
internal class ShowSearchCacheDataSource @Inject constructor(
    timeSource: TimeSource.WithComparableMarks
) {
    private val cache = InMemoryCache<String, List<Show>>(ttl = cacheTtl, timeSource = timeSource)

    /** `null` when absent or expired; the repository then fetches from the network. */
    suspend fun get(query: String): List<Show>? = cache.get(query)

    /** Called only after a successful fetch: failures are never cached. */
    suspend fun save(query: String, shows: List<Show>) = cache.put(query, shows)
}
```
`ShowDetailCacheDataSource` is identical with `InMemoryCache<Int, Show>` and `get(id: Int)` / `save(id: Int, show: Show)`;
`ShowIndexCacheDataSource` with `InMemoryCache<Unit, List<Show>>`: a single entry (the first index page), `get()` / `save(shows)`. All three share `cacheTtl`.

## How to test it
Create the data source with a `TestTimeSource`, save a value, advance time past the TTL and assert `get` returns
`null`. See [test-cache](../tests/test-cache.md).

## Common mistakes it prevents
- Tests that sleep to wait for expiry, or a TTL broken by wall-clock changes.
- Race conditions from concurrent reads and writes on a plain `HashMap`.
- Search and detail data sharing one untyped cache with colliding keys.
- A cache that is lost on every rotation because it was scoped to the ViewModel.
