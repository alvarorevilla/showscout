# Architecture — cache

## Summary
Search results, show details and the start screen's index page are cached in memory for **5 minutes**. A valid entry is returned without network; failures are never cached.
Three separate, typed cache data sources (search, detail, start-screen index) delegate to one generic engine, `InMemoryCache<K, V>`, which uses a `Mutex` and an injected `TimeSource`.

## How it works
```
ShowRepositoryImpl (extends BaseRepository)
  ├─ search(query) ─ cacheFirst(key = query.value.lowercase()) ─► ShowSearchCacheDataSource ─┐
  ├─ getIndex()    ─ cacheFirst(key = Unit)                    ─► ShowIndexCacheDataSource  ─┤
  └─ getById(id)   ─ cacheFirst(key = id)                      ─► ShowDetailCacheDataSource ─┤
                                                                                             ▼
                                        InMemoryCache<K, V>(ttl = cacheTtl, timeSource), at most 50 entries
                                        Mutex · Entry(value, storedAt: ComparableTimeMark)
```
- `ShowSearchCacheDataSource`: query normalized by its type, `SearchQuery` (trimmed, single spaces), lowercased → `List<Show>`.
- `ShowDetailCacheDataSource`: show id → `Show`.
- `ShowIndexCacheDataSource`: the first index page (the start screen) → `List<Show>`, a single entry.
- All three live in `:feature:shows:data` (pkg `data.cache`), are `@Singleton` (app scope, so the cache survives screen recreation) and expose `get` / `save`.
- `InMemoryCache` (`:core:architecture:data`): a `Mutex` guards every read and write; expiry is checked on read (`storedAt.elapsedNow() < ttl`) and expired entries are removed.
- `TimeSource.WithComparableMarks` is bound to `ElapsedRealtimeTimeSource` (`SystemClock.elapsedRealtimeNanos()`, counts deep sleep) in `CoreDataModule`; tests use `TestTimeSource`.
- Each cache holds at most 50 entries (`InMemoryCache.DEFAULT_MAX_ENTRIES`); when full, the least recently used goes first.
- The search key is the `SearchQuery` text (normalized once, by `SearchQuery.parse`: trimmed, single spaces), lowercased.
- `BaseRepository.cacheFirst`: `read(key)` hit → `Success` without network; miss → `fetch()` → `write` only if `Success`.
- The index's `write` skips an empty page, so only a non-empty `Success` is stored for it (`ShowRepositoryImpl.getIndex`).

## Why
- **Separate cache data sources over a generic engine, not one shared cache.** A single cache for everything would need `Any` keys/values, casts, and a risk of key collisions between queries and ids. Duplicating TTL logic per data source was also rejected. Result: one engine with the TTL/locking logic, plus thin typed data sources with clear names, independent tests and independent sizes and lifetimes.
- **Injected `TimeSource`.** Reading `System.currentTimeMillis()` would need real waits in tests and would follow wall-clock changes. A monotonic `TimeSource` is immune to clock changes, and `TestTimeSource` lets tests jump 5 minutes instantly.
- **`Mutex` over `ConcurrentHashMap`**: read-check-expire-remove must be atomic; a `Mutex` suspends instead of blocking a thread.
- **Cache domain `Show`, not DTOs**: entries are already validated and mapped; DTOs never leave the remote package.
- **Do not cache failures**: a transient network error must not block the next attempt for 5 minutes.
- **In memory only**: a disk cache for offline use is out of scope.

## Rules
- A new cached resource MUST get its own `XCacheDataSource` delegating to `InMemoryCache`; MUST NOT reuse another data source's cache.
- Cache data sources MUST be `@Singleton` (Konsist) and receive `TimeSource.WithComparableMarks` by injection.
- The query MUST be normalized once, by `SearchQuery.parse` (the port takes a `SearchQuery`, so nothing else can reach it); the repository only lowercases the key and sends the query as received.
- Repositories MUST go through `cacheFirst`; MUST NOT write a `Failure` to a cache.
- TTL MUST be a named constant (`cacheTtl = 5.minutes`).

## Pitfalls
- Forgetting `@Singleton`: each injection gets a fresh, empty cache and every call hits the network.
- Using a clock directly instead of injecting it makes TTL tests require real waits; `TimeSource.Monotonic` would also stop while the phone sleeps.
- Normalizing the key but not the request (or the reverse) breaks hits for `"FROM "` vs `"from"`.
- Two concurrent identical queries both miss and both fetch; request de-duplication is out of scope.
- TTL is strict: an entry read at exactly 5 minutes is expired (`elapsedNow() < ttl`).

## Related
Templates: [in-memory-cache](../templates/archetype/in-memory-cache.md) · [cache-data-source](../templates/classes/cache-data-source.md) · [base-repository](../templates/archetype/base-repository.md) · [repository](../templates/classes/repository.md) · tests: [test-cache](../templates/tests/test-cache.md) · [test-repository](../templates/tests/test-repository.md)
