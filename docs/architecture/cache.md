# Architecture — cache

- Two **separate** cache data sources in `:feature:shows:data`, one per responsibility:
  - `ShowSearchCacheDataSource`: normalized query (`trim().lowercase()`) → `List<Show>`.
  - `ShowDetailCacheDataSource`: show id → `Show`.
- Both delegate to the generic, typed `InMemoryCache<K, V>` engine (`:core:architecture:data`): TTL **5 minutes**, a `Mutex` guarding reads and writes, expiry checked on read, injected `TimeSource` (real monotonic clock in production, `TestTimeSource` in tests).
- The repository combines sources with `BaseRepository.cacheFirst`: a valid entry is returned without hitting the network; otherwise it fetches and stores only successful results.
- Cache data sources are `@Singleton`, so the cache survives screen recreation (app scope).
