# Class — repository

Interface: `:feature:shows:domain` · pkg `domain.repository`
Implementation: `:feature:shows:data` · pkg `data.repository` · extends `BaseRepository`

## Purpose
Single entry point for show data. It decides where data comes from (cache or network) and returns
`ShowOutcome<T>`; callers never know which source answered.

## Why it is designed this way
- **Interface in domain, implementation in data (dependency inversion).** Use cases depend on `ShowRepository`,
  which lives next to them, so the domain module never depends on Retrofit, Hilt or the data module; the dependency
  points inward ([modules](../../architecture/modules.md)). Domain tests use `FakeShowRepository`.
  *Rejected:* interface in the data module — the domain would then depend on data and on its transitive
  infrastructure.
- **Extends `BaseRepository` and uses `cacheFirst`.** The read-cache → fetch → store-only-on-success policy is
  written and tested once in the [base](../archetype/base-repository.md). Every repository gets the same guarantee:
  failures are never cached, so a retry always reaches the network. The index stores only a non-empty page: an empty
  one would leave the start screen with only a hint for the whole TTL, although the next request may fill it.
- **Only the case is normalized here:** the port takes a `SearchQuery`, already trimmed and single-spaced by its type
  (a `String` "already normalized" was only a comment); `lowercase()` makes `"Lost"` and `"LOST"` share one cache
  entry. The remote call still sends the normalized (not lowercased) query, matching what the user typed.
- **No try/catch.** Errors are already values (`Outcome`) produced by the remote data source; the repository only
  composes sources.
- **Collaborators are injected interfaces or typed caches,** so the implementation is tested with fakes and a
  `TestTimeSource`, not mocks of HTTP.

## Rules
- Domain: `interface <Entity>Repository` with `suspend` functions returning `ShowOutcome<T>`; only domain types.
- Data: `internal class <Entity>RepositoryImpl @Inject constructor(...) : BaseRepository(), <Entity>Repository`.
- Each function composes sources through `cacheFirst`; normalize keys before reading or writing.
- No business rules (they belong to use cases), no mapping of DTOs (it belongs to the remote data source).
- Bind the impl with `@Binds` (unscoped: it is stateless; its caches are the singletons) in the feature's DI module ([di-module](di-module.md)).

## Template
```kotlin
// :feature:shows:domain · ShowRepository.kt
/**
 * Port of the shows feature: what the domain needs, defined here and implemented by the data layer
 * (`ShowRepositoryImpl`). Callers never know whether the cache or the network answered.
 * Functions are main-safe and never throw for expected failures: they return a [ShowOutcome].
 */
public interface ShowRepository {
    /** Shows matching [query]; its type guarantees it is normalized and long enough. */
    public suspend fun search(query: SearchQuery): ShowOutcome<List<Show>>

    /** The first page of the TVMaze index (shows ordered by id), for the start screen. */
    public suspend fun getIndex(): ShowOutcome<List<Show>>

    /** The show with [id], or `DataError.NotFound` when it no longer exists. */
    public suspend fun getById(id: Int): ShowOutcome<Show>
}

// :feature:shows:data · ShowRepositoryImpl.kt
/**
 * Cache-first [ShowRepository]: a valid cached entry is returned without network; otherwise the
 * remote result is returned and stored only when it is a success. The single entry point that
 * coordinates the sources, so no caller can read the network around the cache.
 */
internal class ShowRepositoryImpl @Inject constructor(
    private val remote: ShowRemoteDataSource,
    private val searchCache: ShowSearchCacheDataSource,
    private val detailCache: ShowDetailCacheDataSource,
    private val indexCache: ShowIndexCacheDataSource
) : BaseRepository(),
    ShowRepository {

    /**
     * [query] is normalized by its type (trimmed, single spaces); the key only ignores case, and
     * the request keeps the user's casing.
     */
    override suspend fun search(query: SearchQuery): ShowOutcome<List<Show>> = cacheFirst(
        key = query.value.lowercase(),
        read = searchCache::get,
        write = searchCache::save,
        fetch = { remote.searchShows(query.value) }
    )

    /**
     * An empty page is not stored: it leaves the start screen with only a hint, which would then
     * stay for the whole TTL although the next request may fill it.
     */
    override suspend fun getIndex(): ShowOutcome<List<Show>> = cacheFirst(
        key = Unit,
        read = { indexCache.get() },
        write = { _, shows -> if (shows.isNotEmpty()) indexCache.save(shows) },
        fetch = { remote.getShowIndex() }
    )

    override suspend fun getById(id: Int): ShowOutcome<Show> = cacheFirst(
        key = id,
        read = detailCache::get,
        write = detailCache::save,
        fetch = { remote.getShowById(id) }
    )
}
```

## How to test it
Use `FakeShowRemoteDataSource`, real cache data sources and a `TestTimeSource`: assert a cache hit skips the
remote, failures and an empty index page are not stored and entries expire. See [test-repository](../tests/test-repository.md) and
[fake](../tests/fake.md).

## Common mistakes it prevents
- The domain depending on the data module or on Retrofit.
- Caching failures, which would make Retry return the same error for 5 minutes.
- Duplicate cache entries for queries that differ only in case or whitespace.
- Each repository reimplementing the cache policy slightly differently.
