# Architecture — cancellation

## Summary
A new query cancels the ongoing search at the keystroke, so an earlier response can never reach the screen.
This comes from `flatMapLatest` over a `StateFlow` of loads plus cooperative cancellation all the way down to Retrofit;
`CancellationException` is always rethrown. As a safety net, each result carries its query and the reducer drops any
that is no longer the field's.

## How it works
```kotlin
requestedLoad                          // MutableStateFlow<Load(query, waitsDebounce, generation)>
    .flatMapLatest { next ->           // a new Load cancels the previous one at once
        flow {
            if (next.waitsDebounce) delay(350)
            started = next             // keyboard Search knows this one already ran
            emitAll(resultsFor(next.query))
        }
    }
    .onEach(::dispatch)
    .launchIn(viewModelScope)
```
| Input | Load | Effect |
|---|---|---|
| Typed text (trimmed text changed) | waits for the debounce | The running load is cancelled now; the new one waits 350 ms, so fast typing sends one request |
| Same trimmed text (a trailing space) | none | Nothing restarts and the content stays; `onQueryChanged` decides it once and the reducer reads `QueryChanged.isNewSearch` |
| Keyboard Search | immediate | Searches the field's text now; ignored if that search already ran and succeeded |
| Retry, back online after a network error | immediate, next `generation` | Re-runs the field's text now (`generation` makes it a new value) |
| Restored query (process death) | immediate | Runs once, at start |

While a load waits (strict, owner decision): one character shows `TooShort`, anything else the skeleton. The previous
content never stays under a new text.

Timeline for a slow first request:
```
t=0     "from"   → load(from) waits for the debounce
t=350            → request for "from" starts (slow)
t=450   "lost"   → load(from) CANCELLED, its HTTP request dropped; skeleton at once
t=800            → request for "lost" starts → Loaded(lost) → results
"from" results are never dispatched; if one ever were, the reducer would drop it (query ≠ field).
```
- Retrofit `suspend` calls are cancelled cooperatively: the HTTP request is dropped.
- `BaseDataSource.safeCall` catches `CancellationException` first and rethrows it, so cancellation is never turned into a `Failure`.
- `viewModelScope` cancels the whole pipeline when the ViewModel is cleared.

## Why
- **`flatMapLatest` vs manual `Job` cancellation.** `job?.cancel(); job = launch { ... }` needs mutable state, can race between cancel and dispatch, and must be repeated for debounce and retry. `flatMapLatest` states the rule declaratively ("only the latest query matters") and is testable with virtual time. Rejected: manual `Job` handling.
- **Cancel at the keystroke, debounce inside the load.** With `debounce` before `flatMapLatest`, the running search stayed alive for 350 ms after the text changed, and an answer landing then was shown under the new text. Rejected: cancelling only when the debounce emits.
- **Retry and keyboard Search as new loads** instead of a separate `launch`: they are cancelled by a new text exactly like any other load. A side `launch` could finish after a newer query and show stale data.
- **Results carry their query**, so the reducer can drop one that is not the field's: correct even if a future change lets a stale result slip through.
- **The screen pairs content with the field**: the field changes at once and the state a few dispatches later, so the screen shows the content only while it belongs to the field's text (`SearchState.contentFor`); in between it shows what a new search shows, never a previous result.
- **Rethrowing `CancellationException`**: swallowing it lets a cancelled coroutine keep running and emit an error state for a search the user has abandoned.
- **Debounce in the ViewModel** (not in the UI) keeps the timing testable with `advanceTimeBy`.

## Rules
- All search work MUST run inside the `flatMapLatest` inner flow; never `launch` a search elsewhere.
- Code that catches exceptions MUST rethrow `CancellationException` before any generic `catch`.
- MUST NOT use `runCatching` in suspend code (it catches `CancellationException`); `CancellationRulesTest` bans it in all production code, since a lambda run in a coroutine is suspend code without the keyword.
- MUST NOT use `GlobalScope` or a custom scope for screen work; use `viewModelScope`.
- Dispatchers MUST come from `AppDispatchers` so tests run on a `TestDispatcher`.

## Proven at every level
- ViewModel: a keystroke, a keyboard Search, a Retry or a reconnection cancels the load in flight; the cancelled queries are asserted on the repository and their results never reach the state (`SearchCancellationTest`).
- Network: cancelling the search coroutine cancels the **OkHttp call** itself, observed with an `EventListener`
  (`ShowRemoteDataSourceImplTest`); making the call non-cancellable fails that test.
- Phone: the E2E holds the old answer on the server and checks the new results appear first and the old ones never
  do (`SearchToDetailTest`).

## Pitfalls
- Debouncing before `flatMapLatest`: the old search survives the debounce window and its answer can land under the new text.
- Re-running "the last searched query" on Retry or keyboard Search instead of the field's text.
- `catch (e: Exception)` without the preceding `catch (e: CancellationException) { throw e }` silently breaks cancellation.
- `withContext(NonCancellable)` around a network call defeats `flatMapLatest`.
- Tests that use `runBlocking` or real delays are slow and flaky; use `runTest`, `advanceTimeBy` and `advanceUntilIdle`.

## Related
Tests that prove it: [test-viewmodel](../templates/tests/test-viewmodel.md) (fast typing, cancellation at the keystroke, retry) · templates: [viewmodel](../templates/classes/viewmodel.md) · [base-data-source](../templates/archetype/base-data-source.md) · [errors](errors.md)
