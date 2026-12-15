# Architecture — cancellation

## Summary
A new query cancels the ongoing search at the keystroke, so an earlier response can never reach the screen.
This comes from `flatMapLatest` over a `StateFlow` of loads (`SearchLoadPlanner`) plus cooperative cancellation all
the way down to Retrofit; `CancellationException` is always rethrown. As a safety net, each result carries its query
and the reducer drops any that is not the state's.

## How it works
One owner of the text, the field's `TextFieldState`; one command that follows it, `followField(text)`; one planner
that runs the loads.
```kotlin
// SearchViewModel
private fun followField(text: String) {     // every user edit (inputTransformation), every other write
    savedStateHandle[KEY_QUERY] = text      // (snapshotFlow), and before Search, Retry and each result
    if (!planner.isNewSearch(text)) return
    planner.type(text)                      // replaces the load: the running one is cancelled now
    dispatch(SearchResult.QueryChanged(planner.query))
}

// SearchLoadPlanner
requested                                   // MutableStateFlow<Load(query, waitsDebounce, attempt)>
    .flatMapLatest { load ->                // a new Load cancels the previous one at once
        flow {
            if (load.waitsDebounce) delay(350)
            started = load                  // keyboard Search knows this one already ran
            emitAll(fetch(load.query))
        }
    }
```
| Input | Load | Effect |
|---|---|---|
| Typed text (normalized text changed) | waits for the debounce | The running load is cancelled now; the new one waits 350 ms, so fast typing sends one request |
| Same normalized text (a trailing space) | none | Nothing restarts, no state is emitted; the planner decides it (`isNewSearch`) |
| Keyboard Search | immediate | Follows the field, then searches its text now; ignored if that search already ran and succeeded |
| Retry, back online after a connectivity error | immediate, next `attempt` | Follows the field, then runs its text again now (`attempt` makes it a new value) |
| Restored query (process death) | immediate | Runs once, at start |

While a load waits (strict): one character shows `TooShort`, anything else the skeleton. The previous content never
stays under a new text: the state follows each user edit in the same frame, through the field's input
transformation, so the screen draws `state.content` as is.

Timeline for a slow first request:
```
t=0     "from"   → load(from) waits for the debounce
t=350            → request for "from" starts (slow)
t=450   "lost"   → load(from) CANCELLED, its HTTP request dropped; skeleton at once
t=800            → request for "lost" starts → Loaded(lost) → results
"from" results are never dispatched; if one ever were, the reducer would drop it (query ≠ state's query).
```
- Retrofit `suspend` calls are cancelled cooperatively: the HTTP request is dropped.
- `BaseDataSource.safeCall` catches `CancellationException` first and rethrows it, so cancellation is never turned into a `Failure`.
- `viewModelScope` cancels the whole pipeline when the ViewModel is cleared.
- The detail cancels the same way: a Retry is the next value of a `MutableStateFlow` of attempts, and `flatMapLatest`
  cancels the running load.

## Why
- **`flatMapLatest` vs manual `Job` cancellation.** `job?.cancel(); job = launch { ... }` needs mutable state, can race between cancel and dispatch, and must be repeated for debounce and retry. `flatMapLatest` states the rule declaratively ("only the latest load matters") and is testable with virtual time. Rejected: manual `Job` handling, also in the detail.
- **Cancel at the keystroke, debounce inside the load.** With `debounce` before `flatMapLatest`, the running search stayed alive for 350 ms after the text changed, and an answer landing then was shown under the new text. Rejected: cancelling only when the debounce emits.
- **Retry and keyboard Search as new loads** instead of a separate `launch`: they are cancelled by a new text exactly like any other load. A side `launch` could finish after a newer query and show stale data.
- **One owner of the text.** The field's `TextFieldState` holds it; the saved copy, the normalized query (`SearchState.query`, the query the content belongs to) and the load are derived from it by `followField`. Search, Retry and every result follow the field first, so none acts on an older copy. Rejected: copies in the state, the saved handle, the requested and the started load, kept in step by a snapshot counter (`fieldSyncs`).
- **The field reports each user edit** through its `InputTransformation`, before the field shows it, so the state follows in the same frame. `snapshotFlow` alone saw an edit only after the snapshot apply: the previous rows showed for a frame under the new text. Rejected: the screen pairing the content with the field in composition (`contentFor`), which normalized in composition and recomposed the screen on every keystroke.
- **`snapshotFlow` of a never-equal value** (`FieldWrite`) covers writes outside the input path. `snapshotFlow` drops a value equal to the last it emitted, and after Search followed the field ahead of it, the field can return to that text ("from" → "lost", Search, → "from" within one apply) while the load is "lost".
- **Results carry their query**, so the reducer can drop one that is not the state's: correct even if a future change lets a stale result slip through. The field is followed before each result is applied, so an answer arriving as the user types is dropped, never shown under the new text.
- **Rethrowing `CancellationException`**: swallowing it lets a cancelled coroutine keep running and emit an error state for a search the user has abandoned.
- **Debounce in the planner** (not in the UI) keeps the timing testable with `advanceTimeBy`, on the planner alone (`SearchLoadPlannerTest`).

## Rules
- All search work MUST run inside the planner's `flatMapLatest` inner flow; never `launch` a search elsewhere.
- Everything about the query MUST be derived from the field through `followField`; never keep another copy of the text.
- Code that catches exceptions MUST rethrow `CancellationException` before any generic `catch`.
- MUST NOT use `runCatching` in suspend code (it catches `CancellationException`); `CancellationRulesTest` bans it in all production code, since a lambda run in a coroutine is suspend code without the keyword.
- MUST NOT use `GlobalScope` or a custom scope for screen work; use `viewModelScope`.
- Dispatchers MUST come from `AppDispatchers` so tests run on a `TestDispatcher`.

## Proven at every level
- Planner: debounce only for typed loads, Search and Retry at once, each load cancelling the previous one (`SearchLoadPlannerTest`).
- ViewModel: a keystroke, a keyboard Search, a Retry or a reconnection cancels the load in flight; the cancelled queries are asserted on the repository and their results never reach the state (`SearchCancellationTest`, `SearchImmediateMainTest`); the detail's Retry cancels its load (`DetailViewModelTest`).
- Randomized: typing (its snapshot apply sometimes late), waits, Retry, Search, reconnections and failures over 256 fixed seeds, on a queued and an eager main dispatcher: every state belongs to the field, no superseded request completes, the final content is the field's (`SearchFuzzTest`).
- Screen: the frame that shows a new text never shows the previous text's rows (`SearchScreenTest`).
- Network: cancelling the search coroutine cancels the **OkHttp call** itself, observed with an `EventListener`
  (`ShowRemoteDataSourceImplTest`); making the call non-cancellable fails that test.
- Phone: the E2E holds the old answer on the server and checks the new results appear first and the old ones never
  do (`SearchToDetailTest`).

## Pitfalls
- Debouncing before `flatMapLatest`: the old search survives the debounce window and its answer can land under the new text.
- Re-running "the last searched query" on Retry or keyboard Search instead of the field's text.
- A second copy of the query (in the state, a flow, a field of the ViewModel) that can disagree with the field.
- `catch (e: Exception)` without the preceding `catch (e: CancellationException) { throw e }` silently breaks cancellation.
- `withContext(NonCancellable)` around a network call defeats `flatMapLatest`.
- Tests that use `runBlocking` or real delays are slow and flaky; use `runTest`, `advanceTimeBy` and `advanceUntilIdle`.

## Related
Tests that prove it: [test-viewmodel](../templates/tests/test-viewmodel.md) (fast typing, cancellation at the keystroke, retry) · templates: [viewmodel](../templates/classes/viewmodel.md) · [base-data-source](../templates/archetype/base-data-source.md) · [errors](errors.md)
