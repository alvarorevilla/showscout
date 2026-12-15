# Spec — ISSUE-5 Core data archetype

> Superseded by #57, #81, #125: the cache clock is `ElapsedRealtimeTimeSource`, not `TimeSource.Monotonic`, and caches hold at most 50 entries (#81); `clear` removed (#57); a timeout maps to `Timeout` (#125).

| | |
|---|---|
| Issue | [#5](https://github.com/alvarorevilla/showscout/issues/5) |
| Milestone | v0.3.0 |
| Status | Approved |

## Context
The reusable data-layer machinery, written and tested once: safe remote calls (`BaseDataSource.safeCall`), the
TTL cache engine (`InMemoryCache`) and the cache-first policy (`BaseRepository.cacheFirst`). Every feature's data
sources and repositories extend these.

## Scope
`:core:architecture:data` (android-library + Hilt):
- `BaseDataSource(dispatchers, logger)` with `safeCall`.
- `InMemoryCache<K, V>(ttl, timeSource)`.
- `BaseRepository` with `cacheFirst`.
- `CoreDataModule`: binds `AppDispatchers` → `DefaultAppDispatchers` and provides `TimeSource.WithComparableMarks`
  = `TimeSource.Monotonic`.

## Out of scope
Concrete data sources and repositories (#9, #10); the `Logger` binding (#14).

## Requirements
| Id | Requirement |
|---|---|
| R1 | `safeCall` runs its block on `AppDispatchers.io` and returns `Success` with its value. |
| R2 | Exceptions map once: HTTP 404 → `NotFound`, 429 → `RateLimited`, 5xx → `Server(code)`, other HTTP → `Unknown`, `IOException` → `Network`, any other `Exception` → `Unknown`. |
| R3 | `CancellationException` is rethrown: never a `Failure`, never logged. |
| R4 | Every mapped failure is logged once through `Logger`, with the original exception. |
| R5 | `InMemoryCache` returns a value younger than the TTL and `null` at or after it (the expired entry is also evicted, an internal memory detail not observable from outside); rewriting restarts the TTL; keys are independent; `clear` empties it; concurrent reads and writes stay consistent (`Mutex`). |
| R6 | `cacheFirst`: a cached value is returned without fetching; on a miss it fetches, stores only a `Success`, and returns the fetch result. |
| R7 | Tests use virtual time and `TestTimeSource`: no real waits. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a block that returns **WHEN** `safeCall` **THEN** `Success` with the value, run on the io dispatcher (a distinct test dispatcher) | `BaseDataSourceTest`; mutation without `withContext(io)` fails |
| A2 | **GIVEN** HTTP 404 / 429 / 500 / 503 / 599 / 600 / 400, `IOException`, other exception **WHEN** `safeCall` **THEN** `NotFound` / `RateLimited` / `Server(code)` ×3 / `Unknown` / `Unknown` / `Network` / `Unknown` | `BaseDataSourceTest`; mutation of the 5xx bound fails |
| A3 | **GIVEN** a block that throws `CancellationException`, or a suspended call whose job is cancelled **WHEN** `safeCall` **THEN** it is rethrown / the job ends cancelled, and nothing is logged | `BaseDataSourceTest`; mutation without the rethrow fails |
| A4 | **GIVEN** a failing block **WHEN** `safeCall` **THEN** the logger holds the original exception | `BaseDataSourceTest` with `RecordingLogger` |
| A5 | **GIVEN** cached values **WHEN** reading before, at and after the TTL, after a rewrite, with two keys, after `clear` and with 1 000 concurrent writes and 1 000 concurrent reads of expired entries **THEN** R5 holds | `InMemoryCacheTest` |
| A6 | **GIVEN** a hit / a miss with `Success` / a miss with `Failure` **WHEN** `cacheFirst` **THEN** no fetch / stored and returned / not stored and returned | `BaseRepositoryTest` |
| A7 | **GIVEN** the phone **THEN** the app still launches with no crash | `device-check` |
