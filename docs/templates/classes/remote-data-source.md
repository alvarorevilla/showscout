# Class — remote data source

`:feature:shows:data` · pkg `data.remote` · interface + `internal` impl extending `BaseDataSource`

## Purpose
Wraps the [API](api.md) so the rest of the data layer only sees domain models and `Outcome<T, DataError>`.
It calls the endpoint, maps DTOs to `Show`, and converts every failure into a value.

## Why it is designed this way
- **Extends `BaseDataSource` and runs everything inside `safeCall`.** The base switches to the injected IO
  dispatcher, rethrows `CancellationException` and maps `HttpException` / `IOException` to `DataError` in one place
  ([errors](../../architecture/errors.md)). *Rejected:* `try/catch` or `runCatching` in each data source —
  duplicated mapping, and `runCatching` silently swallows cancellation, breaking `flatMapLatest`.
- **Interface + `internal` implementation.** The repository depends on the interface, so repository tests use a
  `FakeShowRemoteDataSource` with no HTTP stack ([fake](../tests/fake.md)). The impl stays invisible outside the
  module.
- **Mapping happens here, not in the repository.** DTOs stop at this class; the repository and the caches work with
  `Show` only.
- **`toValidShows` on lists, `requireNotNull` on detail.** In a list, an invalid item is dropped and the rest is
  shown; how many were dropped is logged, so a schema change that empties every list shows in the log. Each id is kept once, the first copy in the answer's order (`distinctBy`): the lists key their
  rows by id, and a key used twice crashes a lazy list. For a single show there is nothing to fall back to, so an invalid record becomes an exception inside
  `safeCall` and therefore `DataError.Unknown` — never a crash.
- **Dispatchers are injected** (`AppDispatchers`), so tests run on a `TestDispatcher`.

## Rules
- `internal` interface `<Entity>RemoteDataSource` returning `ShowOutcome<T>` (only the repository uses it); `internal` impl `...Impl`.
- Extend `BaseDataSource(dispatchers, logger)`; the body of every function is a single `safeCall { }`.
- Map DTO → domain inside the `safeCall` block, so mapping failures are also captured.
- No caching, no business rules, no `try/catch`, no `runCatching`, no hardcoded `Dispatchers.IO`.

## Template
```kotlin
// :feature:shows:data · ShowRemoteDataSource.kt
/**
 * Remote source of shows. An interface so the repository is tested with a fake, without HTTP.
 * Returns domain models: DTOs never leave this source.
 */
internal interface ShowRemoteDataSource {
    suspend fun searchShows(query: String): ShowOutcome<List<Show>>

    suspend fun getShowById(id: Int): ShowOutcome<Show>

    suspend fun getShowIndex(): ShowOutcome<List<Show>>
}

// :feature:shows:data · ShowRemoteDataSourceImpl.kt
private const val INVALID_SHOW = "The API returned a show without id or name"
private const val TAG = "ShowRemoteDataSourceImpl"
private const val ITEMS_DROPPED = "Invalid TVMaze items dropped: "
private const val OF = " of "

/**
 * TVMaze-backed [ShowRemoteDataSource]. Every call runs inside `safeCall` (io dispatcher, errors
 * mapped once, cancellation rethrown), and mapping happens inside it too, so a mapping failure is
 * a `DataError` and never a crash.
 */
internal class ShowRemoteDataSourceImpl @Inject constructor(
    private val api: TvMazeApi,
    dispatchers: AppDispatchers,
    logger: Logger
) : BaseDataSource(dispatchers, logger),
    ShowRemoteDataSource {

    /** Invalid items are dropped and logged; the rest of the list is still shown. */
    override suspend fun searchShows(query: String): ShowOutcome<List<Show>> = safeCall {
        api.searchShows(query).toValidShows { it.show?.toDomain() }
    }

    /** Invalid items are dropped and logged, as in [searchShows]. */
    override suspend fun getShowIndex(): ShowOutcome<List<Show>> = safeCall {
        api.getShowIndex().toValidShows { it.toDomain() }
    }

    /** A single invalid show has nothing to fall back to: it becomes `DataError.Unknown`. */
    override suspend fun getShowById(id: Int): ShowOutcome<Show> = safeCall {
        requireNotNull(api.getShowById(id).toDomain()) { INVALID_SHOW }
    }

    /**
     * Maps every item and keeps the valid ones, each id once: the lists key their rows by id, and
     * a key used twice crashes a lazy list. The count of invalid items is logged, so a change in
     * the TVMaze schema that empties every list shows up in the log instead of only as "no
     * results".
     * *Rejected:* dropping repeats in presentation, which every list would have to remember.
     */
    private fun <T> List<T>.toValidShows(toShow: (T) -> Show?): List<Show> {
        val shows = mapNotNull(toShow)
        val dropped = size - shows.size
        if (dropped > 0) logger.warn(TAG, "$ITEMS_DROPPED$dropped$OF$size")
        return shows.distinctBy(Show::id)
    }
}
```

## How to test it
With MockWebServer: 404 → `NotFound`; a malformed JSON body → `Unknown`; a server that never answers → `Timeout`
(a client with a short read timeout); invalid items dropped with one warning; an id repeated with other fields kept once, the first copy, in order; a query with special characters (`"law & order"`, emoji) arrives URL-encoded.
The repository is tested against `FakeShowRemoteDataSource` ([test-repository](../tests/test-repository.md)).
The real impl is covered end to end with MockWebServer ([test-e2e](../tests/test-e2e.md)), including error codes.

## Common mistakes it prevents
- Swallowing `CancellationException`, which lets a stale response overwrite a newer search.
- Inconsistent error mapping between endpoints.
- DTOs leaking into the repository or cache.
- Network calls on the main thread or on a hardcoded dispatcher that tests cannot control.
