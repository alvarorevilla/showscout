# Spec — ISSUE-81 Cache TTL counts sleep, bounded caches, one query normalization

> Superseded by #129: `SearchQuery` normalizes the query, not `SearchShowsUseCase`.

| | |
|---|---|
| Issue | [#81](https://github.com/alvarorevilla/showscout/issues/81) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
Audit before v1.0.0. The cache TTL used `TimeSource.Monotonic` (`System.nanoTime`), which on Android stops while the
phone is in deep sleep: a search made before an hour of sleep could still be served from cache, breaking "expired →
network". The caches never shrink: an expired entry is removed only when the same key is read again. The query is
trimmed in four places and inner spaces are not normalized ("the  office" and "the office" are two entries).

## Scope
- `ElapsedRealtimeTimeSource` (`SystemClock.elapsedRealtimeNanos`, counts deep sleep) bound for the caches.
- `InMemoryCache` keeps at most 50 entries, evicting the least recently used (owner decision).
- `SearchShowsUseCase` normalizes the query once (trim, inner whitespace collapsed); the repository only lowercases
  the key and sends the query as received.
- KDocs that said the detail is "usually from cache" say when it is.

## Out of scope
- Disk cache, request de-duplication.

## Requirements
| Id | Requirement |
|---|---|
| R1 | The TTL clock counts time asleep. |
| R2 | Each cache holds at most 50 entries; the least recently used goes first. |
| R3 | One normalization of the query, in the domain; the cache key is that query lowercased. |
| R4 | No KDoc claims the detail comes "usually from cache". |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** the bound time source **WHEN** the elapsed-realtime clock advances (as in deep sleep) **THEN** a mark sees that time | `ElapsedRealtimeTimeSourceTest` (Robolectric) |
| A2 | **GIVEN** 50 entries **WHEN** a 51st is put **THEN** the least recently used is gone, a recently read one stays | `InMemoryCacheTest` |
| A3 | **GIVEN** "  the   office " **WHEN** searched **THEN** the repository receives "the office" | `SearchShowsUseCaseTest` |
| A4 | **GIVEN** "FROM" cached **WHEN** searching "from" **THEN** cache hit | `ShowRepositoryImplTest` |

## Decisions
[Cache clock, Cache size](../../docs/architecture/decisions.md) (owner decision for the size).
