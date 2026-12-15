# Spec — ISSUE-10 Shows cache and repository

> Superseded by #70, #129: `ShowRepository` is bound unscoped, `@Singleton` only on the stateful caches (#70); the port takes a `SearchQuery`, normalized by its type; the cache key is `query.value.lowercase()` (#129).

| | |
|---|---|
| Issue | [#10](https://github.com/alvarorevilla/showscout/issues/10) |
| Milestone | v0.4.0 |
| Status | Approved |

## Context
Implements the cache requirement of the statement: results per query cached in memory for 5 minutes; a valid
entry is served without network; an expired one is fetched again and replaced. `ShowRepositoryImpl` is the single
entry point that coordinates the remote and the caches.

## Scope
`:feature:shows:data`:
- `ShowSearchCacheDataSource` (normalized query → `List<Show>`) and `ShowDetailCacheDataSource` (id → `Show`):
  `internal`, `@Singleton`, TTL 5 min, both over `InMemoryCache` with the injected `TimeSource`.
- `internal ShowRepositoryImpl : BaseRepository(), ShowRepository` with `cacheFirst`; search key
  `trim().lowercase()`, request `trim()`.
- `ShowDataModule`: `@Binds @Singleton ShowRepository`.
- `FakeShowRemoteDataSource` in the module `src/test`.

`:app` (owner decision: bound here and now, so the graph is complete as soon as the repository exists):
- `LogcatLogger` (debug) and `NoOpLogger` (release), chosen with `BuildConfig.DEBUG` in `LoggerModule`.
- A Robolectric `@HiltAndroidTest` that injects the real `ShowRepository` and `Logger` (Hilt testing was already
  chosen for E2E; `hilt-android-testing` enters the catalog now).

## Out of scope
Request de-duplication of identical concurrent queries; disk cache.

## Requirements
| Id | Requirement |
|---|---|
| R1 | A cached search within the TTL returns the cached value without calling the remote. |
| R2 | At exactly 5 minutes, or later, the entry is expired: the remote is called and the new value replaces the old one. |
| R3 | A `Failure` is never cached: the next call goes to the remote again. |
| R4 | `"Girls"` and `" girls "` share one entry; the remote receives the trimmed query with its original casing. |
| R5 | Different queries are cached independently; the detail cache is keyed by id and independent from the search cache. |
| R6 | A cancelled request stores nothing and the `CancellationException` reaches the caller. |
| R7 | The app graph provides `ShowRepository` and a `Logger`: Logcat in debug, nothing in release. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a cached query, 4 min 59 s later **WHEN** searching **THEN** cached value, remote called once | `ShowRepositoryImplTest` |
| A2 | **GIVEN** a cached query, exactly 5 min later **WHEN** searching **THEN** remote called again and new value stored | same |
| A3 | **GIVEN** a failed search **WHEN** searching again **THEN** the remote is called again | same |
| A4 | **GIVEN** `"Girls"` cached **WHEN** searching `" girls "` **THEN** cache hit; the remote had received `"Girls"` | same |
| A5 | **GIVEN** two different queries **THEN** each calls the remote once and keeps its own result | same |
| A6 | **GIVEN** a cached detail within the TTL **WHEN** `getById` **THEN** remote not called; a search does not fill it | same |
| A7 | **GIVEN** a slow search **WHEN** it is cancelled **THEN** the job is cancelled and the next call hits the remote | same |
| A8 | **GIVEN** the Hilt app graph **WHEN** injecting `ShowRepository` and `Logger` **THEN** both resolve; `Logger` writes to Logcat in debug | `AppGraphTest`, `LogcatLoggerTest` |
| A9 | **GIVEN** the phone **THEN** the app launches with no crash | `device-check` |
