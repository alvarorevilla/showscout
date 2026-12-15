# Layer — data (`:feature:shows:data`, `:feature:settings:data`)

## Responsibilities
- Implement the domain contract `ShowRepository`.
- Talk to TVMaze (`TvMazeApi`), map DTOs to domain, map exceptions to `DataError` (via `safeCall`).
- Cache results in memory (5 min TTL) and decide cache vs network (`cacheFirst`).
- Provide its own Hilt bindings (`ShowDataModule`).

Why: data isolates infrastructure. DTOs never leave this module, so a change in the TVMaze payload or in the cache strategy stays here. Hosting the Hilt module here lets implementations stay `internal`.

## Allowed dependencies
| May depend on | Must not depend on |
|---|---|
| `:feature:shows:domain` | `:feature:shows:presentation`, any other feature |
| `:core:architecture:data`, `:core:network`, `:core:common` | Compose, `ViewModel`, `:core:ui` |
| Retrofit, kotlinx.serialization, Hilt, DataStore (settings) | |

## Packages
| Package | Contents |
|---|---|
| `remote` | `TvMazeApi` (internal), `ShowRemoteDataSource` (+ internal impl extends `BaseDataSource`) |
| `remote.dto` | `@Serializable` DTOs (all fields nullable, default `null`): `ShowDto`, `SearchResultDto`, … |
| `mapper` | `ShowDto.toDomain(): Show?`; HTML stripped from the summary |
| `cache` | `ShowSearchCacheDataSource`, `ShowDetailCacheDataSource`, `ShowIndexCacheDataSource` (`@Singleton`, over `InMemoryCache`), `cacheTtl` |
| `repository` | `ShowRepositoryImpl` (internal, extends `BaseRepository`, uses `cacheFirst`) |
| `di` | `ShowDataModule` (Hilt bindings, `TvMazeApi` from Retrofit) |

Settings data: `DataStoreThemeSource` (Preferences DataStore; a `ThemeMode` stored under the boolean key earlier
versions wrote, decision "Theme mode"; read and write failures logged, decision "Preference errors"),
`SettingsRepositoryImpl` (extends `BaseRepository`, decision "Settings repository base"), `SettingsDataModule`.

Endpoints: `GET search/shows?q={query}` (max 10 results, no paging) · `GET shows?page=0` (index page, start screen) · `GET shows/{id}`. Base URL comes from `@BaseUrl` in `:core:network`.

## Rules
- DTOs MUST have every field nullable with a `null` default and no logic; they MUST NOT leave this module.
- Mappers MUST be `internal` extension functions; an invalid item (missing `id` or blank `name`) maps to `null` and is dropped with `mapNotNull`.
- Every remote call MUST be wrapped in `safeCall` (IO dispatcher, exception mapping, cancellation rethrown).
- The repository MUST use `cacheFirst`; search key `query.value.lowercase()` (the `SearchQuery` type already normalized it), detail key `id`, the index a single entry (key `Unit`); only `Success` is stored, and for the index only a non-empty `Success` (an empty page would leave the start screen with only a hint for the whole TTL).
- Cache data sources MUST be `@Singleton`, one per responsibility, delegating to `InMemoryCache`.
- Implementations (`ShowRepositoryImpl`, `ShowRemoteDataSourceImpl`, `TvMazeApi`) MUST be `internal`.
- `@Provides` / `@Binds` MUST contain no logic beyond construction.

## Pitfalls
- A non-null DTO field turns one missing JSON key into a failed search; keep everything nullable.
- Forgetting `stripHtml()` (`HtmlCompat`) on `summary` shows raw `<p>` tags and entities in Detail.
- `network?.name.nonBlank() ?: webChannel?.name.nonBlank()`: streaming shows have no `network`; keep the fallback.
- Blank optional strings (status, language, network, official site, IMDb id) map to `null`: an empty string would
  show an empty row or a broken link.
- The mapper types what has a rule (the status becomes a `ShowStatus`) and builds what it validated (the IMDb URL,
  next to the `^tt\d+$` check), so no other layer compares TVMaze's spelling or touches the id.
- `getById` uses `requireNotNull(...toDomain())`: an invalid DTO becomes `DataError.Unknown`, not a crash.
- Forgetting the `@Singleton` on a cache data source silently disables caching.
- Calling `api` outside `safeCall` leaks raw exceptions to the use case.

## Concurrency and cancellation
- Data **carries cancellation to the network**: Retrofit `suspend` calls are cancelled cooperatively, so when `flatMapLatest` cancels a search, the HTTP request is dropped.
- `safeCall` MUST rethrow `CancellationException` before mapping other exceptions; never `runCatching`, never `withContext(NonCancellable)`, never a custom or global scope.
- Data **guarantees main-safety**: `safeCall` runs on `AppDispatchers.io`, so callers never pick a dispatcher (Google's main-safe recommendation).
- The cache is thread-safe: `InMemoryCache` guards reads and writes with a `Mutex`.
→ [cancellation](../architecture/cancellation.md) · [cache](../architecture/cache.md)

## Errors
Data **maps** errors, once: `safeCall` turns exceptions into `DataError` (HTTP 404 → `NotFound`, 429 → `RateLimited`, 5xx → `Server(code)`, a timeout → `Timeout`, other `IOException` → `Network`, else → `Unknown`) and logs the original exception through `Logger` (debug builds only). Failures are never cached. → [errors](../architecture/errors.md)

## Enforced by architecture tests
Konsist ([test-architecture](../templates/tests/test-architecture.md)) fails the build when:
- a `*RepositoryImpl` is not `internal` or does not implement a domain `*Repository` port;
- a remote data source does not extend `BaseDataSource`;
- a `*CacheDataSource` lives outside a `cache` package or is not `@Singleton`.
Other rules on this page are checked in review.

## Tests
- `ShowRepositoryImplTest`: `FakeShowRemoteDataSource` (in this module's `src/test`, counts calls) + real cache data sources with `TestTimeSource` — hit within TTL, refetch after TTL, failure not cached, for search, detail and index.
- Mapper tests: invalid items dropped, HTML stripped, `webChannel` fallback, blank strings as `null`.

## Related
Templates: [dto](../templates/classes/dto.md) · [mapper](../templates/classes/mapper.md) · [api](../templates/classes/api.md) · [remote data source](../templates/classes/remote-data-source.md) · [cache data source](../templates/classes/cache-data-source.md) · [repository](../templates/classes/repository.md) · [di module](../templates/classes/di-module.md) · tests: [test-repository](../templates/tests/test-repository.md) · architecture: [cache](../architecture/cache.md) · [errors](../architecture/errors.md)
