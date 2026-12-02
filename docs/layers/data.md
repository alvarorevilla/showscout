# Layer — data (`:feature:shows:data`)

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
| Retrofit, kotlinx.serialization, Hilt | |

## Packages
| Package | Contents |
|---|---|
| `remote` | `TvMazeApi` (internal), `ShowRemoteDataSource` (+ internal impl extends `BaseDataSource`) |
| `remote.dto` | `@Serializable` DTOs (all fields nullable, default `null`): `ShowDto`, `SearchResultDto`, … |
| `remote.mapper` | `ShowDto.toDomain(): Show?`; HTML stripped from the summary |
| `cache` | `ShowSearchCacheDataSource`, `ShowDetailCacheDataSource` (`@Singleton`, over `InMemoryCache`) |
| `repository` | `ShowRepositoryImpl` (internal, extends `BaseRepository`, uses `cacheFirst`) |
| `di` | `ShowDataModule` (Hilt bindings, `TvMazeApi` from Retrofit) |

Endpoints: `GET search/shows?q={query}` (max 10 results, no paging) · `GET shows/{id}`. Base URL comes from `@BaseUrl` in `:core:network`.

## Rules
- DTOs MUST have every field nullable with a `null` default and no logic; they MUST NOT leave this module.
- Mappers MUST be `internal` extension functions; an invalid item (missing `id` or blank `name`) maps to `null` and is dropped with `mapNotNull`.
- Every remote call MUST be wrapped in `safeCall` (IO dispatcher, exception mapping, cancellation rethrown).
- The repository MUST use `cacheFirst`; search key `query.trim().lowercase()`, detail key `id`; only `Success` is stored.
- Cache data sources MUST be `@Singleton`, one per responsibility, delegating to `InMemoryCache`.
- Implementations (`ShowRepositoryImpl`, `ShowRemoteDataSourceImpl`, `TvMazeApi`) MUST be `internal`.
- `@Provides` / `@Binds` MUST contain no logic beyond construction.

## Pitfalls
- A non-null DTO field turns one missing JSON key into a failed search; keep everything nullable.
- Forgetting `stripHtml()` on `summary` shows raw `<p>` tags in Detail.
- `network?.name ?: webChannel?.name`: streaming shows have no `network`; keep the fallback.
- `getById` uses `requireNotNull(...toDomain())`: an invalid DTO becomes `DataError.Unknown`, not a crash.
- Forgetting the `@Singleton` on a cache data source silently disables caching.
- Calling `api` outside `safeCall` leaks raw exceptions to the use case.

## Tests
- `ShowRepositoryImplTest`: `FakeShowRemoteDataSource` (in this module's `src/test`, counts calls) + real cache data sources with `TestTimeSource` — hit within TTL, refetch after TTL, failure not cached.
- Mapper tests: invalid items dropped, HTML stripped, `webChannel` fallback.

## Related
Templates: [dto](../templates/classes/dto.md) · [mapper](../templates/classes/mapper.md) · [api](../templates/classes/api.md) · [remote data source](../templates/classes/remote-data-source.md) · [cache data source](../templates/classes/cache-data-source.md) · [repository](../templates/classes/repository.md) · [di module](../templates/classes/di-module.md) · tests: [test-repository](../templates/tests/test-repository.md) · architecture: [cache](../architecture/cache.md) · [errors](../architecture/errors.md)
