# Archetype — BaseRepository

`:core:architecture:data` · pkg `core.architecture.data.repository`

## Purpose
Provides the cache-first read policy as a reusable helper. A repository implementation describes how to read,
write and fetch; `cacheFirst` decides the order, so every cached read in the app behaves the same way
(see [cache](../../architecture/cache.md)).

## Why it is designed this way
- **Policy in the base, sources in the subclass.** The repository combines a cache data source and a remote data
  source but does not repeat the "check cache, else fetch, then store" logic for each method.
- **Functions as parameters (`read`, `write`, `fetch`).** The helper does not know about concrete cache classes,
  so it works with any key/value pair and with separate cache data sources per responsibility
  (`ShowSearchCacheDataSource`, `ShowDetailCacheDataSource`) without a common cache interface.
- **Only `Success` is cached.** Storing a `Failure` would keep showing an error for the whole TTL (5 minutes) even
  after connectivity returns, and Retry would hit the cache instead of the network. Failures are always retried.
- **A cache hit is wrapped in `Success`.** Callers cannot tell a cached value from a fresh one; caching is an
  implementation detail of the data layer.
- **Expiry is not handled here.** `read` returns `null` for both "missing" and "expired" because
  [InMemoryCache](in-memory-cache.md) owns the TTL; the repository only needs one question answered.
- **`K : Any, V : Any`.** `null` is reserved to mean "no valid entry", so values themselves cannot be nullable.
- **No locking across read-fetch-write.** Two concurrent misses for the same key may both fetch; the result is
  the same and the cache stays consistent (its own `Mutex` guards each operation). Deduplicating ongoing
  requests would add complexity with no visible benefit for this app.

## Rules
- Repository implementations that return `Outcome` extend `BaseRepository`, implement the domain interface and use
  `cacheFirst` for every cached read. The settings repository (no cache, no `Outcome`) implements its port only.
- Keys of equivalent requests must be equal: the search query arrives normalized by its type (`SearchQuery`), the repository only lowercases it (`query.value.lowercase()`).
- `fetch` must return the result of `safeCall`; never throw from it.
- Non-cached operations call the remote data source directly.

## Template
```kotlin
/** Base for repository implementations; provides the shared cache-first read policy. */
public abstract class BaseRepository {

    /**
     * Returns a valid cached value without touching the network; otherwise fetches and stores the
     * result only when it is a success, so a transient failure is never served from cache.
     *
     * @param key already-normalized cache key.
     * @param read the cached value, or `null` if missing or expired (TTL is the cache's concern).
     * @param write stores a fresh successful value.
     * @param fetch remote call, already wrapped in `safeCall`.
     */
    protected suspend fun <K : Any, V : Any> cacheFirst(
        key: K,
        read: suspend (K) -> V?,
        write: suspend (K, V) -> Unit,
        fetch: suspend () -> Outcome<V, DataError>
    ): Outcome<V, DataError> {
        read(key)?.let { return Outcome.Success(it) }
        return fetch().onSuccess { fresh -> write(key, fresh) }
    }
}
```
Implementations: [repository](../classes/repository.md).

## How to test it
Use a fake remote with a call counter and real cache data sources driven by `TestTimeSource`: assert a hit within
TTL skips the remote, an expired entry refetches, and a failure is not cached.
See [test-repository](../tests/test-repository.md).

## Common mistakes it prevents
- Caching an error and showing it for minutes after the network recovers.
- Retry appearing to do nothing because it is served from cache.
- Each repository implementing a slightly different caching order.
