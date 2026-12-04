# Architecture — cancellation

## Summary
A new query cancels the ongoing search, so an earlier slow response can never overwrite a newer one.
This comes from `flatMapLatest` over a `StateFlow` of queries plus cooperative cancellation all the way down to Retrofit; `CancellationException` is always rethrown.

## How it works
```kotlin
combine(query.debounce(350).map { it.trim() }.distinctUntilChanged(), retry) { q, _ -> q }
    .flatMapLatest(::searchFlow)      // new q → previous searchFlow is cancelled
    .onEach(::dispatch)
    .launchIn(viewModelScope)
```
| Stage | Effect |
|---|---|
| `MutableStateFlow` query | Holds the latest text; intermediate values are conflated |
| `debounce(350)` | No request until typing pauses for 350 ms |
| `map(trim)` + `distinctUntilChanged` | `"girls "` and `"girls"` do not trigger a second search |
| `combine(retry)` | A retry counter re-emits the same query on demand |
| `flatMapLatest` | Cancels the previous inner flow when a new value arrives |

Timeline for a slow first request:
```
t=0     "girls"  → searchFlow("girls") starts, request ongoing (slow)
t=500   "gossip" → searchFlow("girls") CANCELLED, request dropped
                 → searchFlow("gossip") starts → Loaded(gossip results)
"girls" results are never dispatched.
```
- Retrofit `suspend` calls are cancelled cooperatively: the HTTP request is dropped.
- `BaseDataSource.safeCall` catches `CancellationException` first and rethrows it, so cancellation is never turned into a `Failure`.
- **Retry:** `Event.Retry` increments a counter combined with the query, so the same query re-runs immediately (bypassing `distinctUntilChanged` and `debounce`) inside the same cancellable pipeline.
- `viewModelScope` cancels the whole pipeline when the ViewModel is cleared.

## Why
- **`flatMapLatest` vs manual `Job` cancellation.** `job?.cancel(); job = launch { ... }` needs mutable state, can race between cancel and dispatch, and must be repeated for debounce and retry. `flatMapLatest` states the rule declaratively ("only the latest query matters") and is testable with virtual time. Rejected: manual `Job` handling.
- **Retry as a counter in the pipeline** instead of a separate `launch`: a retried search is cancelled by a new query exactly like any other. A side `launch` could finish after a newer query and show stale data.
- **Rethrowing `CancellationException`**: swallowing it lets a cancelled coroutine keep running and emit an error state for a search the user has abandoned.
- **Debounce in the ViewModel** (not in the UI) keeps the timing testable with `advanceTimeBy`.

## Rules
- All search work MUST run inside the `flatMapLatest` inner flow; never `launch` a search elsewhere.
- Code that catches exceptions MUST rethrow `CancellationException` before any generic `catch`.
- MUST NOT use `runCatching` in suspend code (it catches `CancellationException`).
- MUST NOT use `GlobalScope` or a custom scope for screen work; use `viewModelScope`.
- Dispatchers MUST come from `AppDispatchers` so tests run on a `TestDispatcher`.

## Proven at every level
- ViewModel: a newer query cancels the older search; its result never reaches the state (`SearchViewModelTest`).
- Network: cancelling the search coroutine cancels the **OkHttp call** itself, observed with an `EventListener`
  (`ShowRemoteDataSourceImplTest`); making the call non-cancellable fails that test.
- Phone: the E2E holds the old answer on the server and checks the new results appear first and the old ones never
  do (`SearchToDetailTest`).

## Pitfalls
- Putting `retry` before `distinctUntilChanged` makes retry a no-op for the same query.
- `catch (e: Exception)` without the preceding `catch (e: CancellationException) { throw e }` silently breaks cancellation.
- `withContext(NonCancellable)` around a network call defeats `flatMapLatest`.
- Tests that use `runBlocking` or real delays are slow and flaky; use `runTest`, `advanceTimeBy` and `advanceUntilIdle`.

## Related
Tests that prove it: [test-viewmodel](../templates/tests/test-viewmodel.md) (fast typing, slow previous search, retry) · templates: [viewmodel](../templates/classes/viewmodel.md) · [base-data-source](../templates/archetype/base-data-source.md) · [errors](errors.md)
