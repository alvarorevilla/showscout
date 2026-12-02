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
- **`mapNotNull` on search, `requireNotNull` on detail.** In a list, an invalid item is dropped and the rest is
  shown. For a single show there is nothing to fall back to, so an invalid record becomes an exception inside
  `safeCall` and therefore `DataError.Unknown` — never a crash.
- **Dispatchers are injected** (`AppDispatchers`), so tests run on a `TestDispatcher`.

## Rules
- Public interface `<Entity>RemoteDataSource` returning `ShowOutcome<T>`; `internal` impl `...Impl`.
- Extend `BaseDataSource(dispatchers, logger)`; the body of every function is a single `safeCall { }`.
- Map DTO → domain inside the `safeCall` block, so mapping failures are also captured.
- No caching, no business rules, no `try/catch`, no `runCatching`, no hardcoded `Dispatchers.IO`.

## Template
```kotlin
/**
 * Remote source of shows. Never throws for expected failures: network, HTTP and
 * malformed-data errors come back as `Outcome.Failure(DataError)`.
 */
interface ShowRemoteDataSource {
    suspend fun search(query: String): ShowOutcome<List<Show>>
    suspend fun getById(id: Int): ShowOutcome<Show>
}

/**
 * Retrofit-backed implementation. All calls run through [safeCall], which moves work to the
 * IO dispatcher, maps exceptions to `DataError` and rethrows `CancellationException` so a
 * superseded search is really cancelled.
 */
internal class ShowRemoteDataSourceImpl @Inject constructor(
    private val api: TvMazeApi,
    dispatchers: AppDispatchers,
    logger: Logger,
) : BaseDataSource(dispatchers, logger), ShowRemoteDataSource {

    /** Invalid results (no show, no id, blank name) are dropped; valid ones are kept. */
    override suspend fun search(query: String) = safeCall {
        api.searchShows(query).mapNotNull { it.show?.toDomain() }
    }

    /** An unusable record has no fallback, so it becomes a failure via [safeCall]. */
    override suspend fun getById(id: Int) = safeCall {
        requireNotNull(api.getShow(id).toDomain())
    }
}
```

## How to test it
With MockWebServer: 404 → `NotFound`; a query with special characters (`"law & order"`, emoji) arrives URL-encoded.
The repository is tested against `FakeShowRemoteDataSource` ([test-repository](../tests/test-repository.md)).
The real impl is covered end to end with MockWebServer ([test-e2e](../tests/test-e2e.md)), including error codes.

## Common mistakes it prevents
- Swallowing `CancellationException`, which lets a stale response overwrite a newer search.
- Inconsistent error mapping between endpoints.
- DTOs leaking into the repository or cache.
- Network calls on the main thread or on a hardcoded dispatcher that tests cannot control.
