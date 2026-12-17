# Architecture — cancellation

## Summary
A new query cancels the ongoing search at the keystroke, so an earlier response can never reach the screen.
This comes from `flatMapLatest` over a `StateFlow` of attempts (`LatestAttemptRunner`, used by `SearchLoadPlanner` and
by the detail) plus cooperative cancellation all the way down to Retrofit; `CancellationException` is always rethrown.
A replaced load is canceled in the call and its answers are dropped on delivery; as a safety net, each result carries
its query and the reducer drops any that is not the state's.

## Follow one search
From a keystroke to the screen, in order:

1. The field's text lives in a `TextFieldState`, `searchField`, held by [`SearchViewModel`](../../feature/shows/presentation/src/main/kotlin/com/alvarorevilla/showscout/feature/shows/presentation/search/SearchViewModel.kt). Every committed
   write reaches `followField`, through one `snapshotFlow`.
2. `followField` normalizes the text (`SearchQuery.normalize`) and, if it changed, sets the state's query and
   calls `type` on [`SearchLoadPlanner`](../../feature/shows/presentation/src/main/kotlin/com/alvarorevilla/showscout/feature/shows/presentation/search/SearchLoadPlanner.kt).
3. The planner calls `replace` on [`LatestAttemptRunner`](../../core/architecture/presentation/src/main/kotlin/com/alvarorevilla/showscout/core/architecture/presentation/mvi/LatestAttemptRunner.kt).
   That call **cancels the running load at once**, and `flatMapLatest` starts the new one.
4. The new load waits 350 ms if it is a typed valid query, then runs `resultsFor`, which calls `SearchShowsUseCase` with a
   `SearchQuery`.
5. [`ShowRepositoryImpl`](../../feature/shows/data/src/main/kotlin/com/alvarorevilla/showscout/feature/shows/data/repository/ShowRepositoryImpl.kt) answers from the cache while it is valid, otherwise from
   [`ShowRemoteDataSourceImpl`](../../feature/shows/data/src/main/kotlin/com/alvarorevilla/showscout/feature/shows/data/remote/ShowRemoteDataSourceImpl.kt). Retrofit cancels the HTTP call
   together with the load, and `safeCall` rethrows the cancellation instead of turning it into an error.
6. The answer reaches the state only if its attempt is still the current one. The reducer applies it only if it
   belongs to the state's query (`ifCurrent`).
7. The screen draws `contentFor(field text)` from [`SearchState`](../../feature/shows/presentation/src/main/kotlin/com/alvarorevilla/showscout/feature/shows/presentation/search/SearchState.kt).

**What the brief needs:** step 3. The cancellation in the call stops the old request, and a canceled load never
delivers its answer. **What hardens it:** the attempt filter of step 6 (it drops an answer of a replaced attempt,
should one arrive after its cancel), `followField` before each result, `ifCurrent` in the reducer, and `contentFor` on
the screen, which closes the one frame between a keystroke and the state update.

**Extras beyond the brief**, each in its own piece (a module, a class or an interface):
- the automatic retry when the connection comes back (`retryWhenOnline` and `retryConnectivityErrors`, both in `:core:architecture:presentation`);
- the image preload behind the `ImagePreloader` interface (`loadWithSkeleton`);
- the highly rated start list (`GetHighlyRatedShowsUseCase`).

## How it works
One owner of the text, the field's `TextFieldState`; one command that follows it, `followField(text)`; one planner
that runs the loads.
```kotlin
// SearchViewModel
private fun followField(text: String) {     // after every committed write (one snapshotFlow), and before
    savedStateHandle[KEY_QUERY] = text      // Search, Retry and each result; never inside an edit
    val query = SearchQuery.normalize(text)
    if (query == currentState.query) return // the same search: nothing restarts
    dispatch(SearchResult.QueryChanged(query)) // the state first: a load may answer inside type()
    planner.type(query)                     // replaces the load: the running one is canceled now
}

// SearchLoadPlanner
loads.results { load ->                     // LatestAttemptRunner<Load(query, waitsDebounce)>
    flow {
        if (load.waitsDebounce) delay(350)
        started = load                      // keyboard Search knows this one already ran
        emitAll(fetch(load.query))
    }
}

// LatestAttemptRunner (shared with the detail)
attempts                                    // MutableStateFlow<Attempt(request, number)>
    .flatMapLatest { attempt ->             // a new attempt cancels the previous one
        flow {
            running = currentCoroutineContext().job // replace() cancels it in the call
            emitAll(run(attempt.request).map { Answer(attempt, it) })
        }
    }
    .filter { it.attempt == attempts.value } // drops an answer of a replaced attempt, should one arrive after its cancel
```
| Input | Load | Effect |
|---|---|---|
| Typed text (normalized text changed: trimmed, single spaces) | a valid query waits for the debounce; a cleared field or a 1-character text applies at once | The running load is canceled now; the new one waits 350 ms, so fast typing sends one request |
| Same normalized text (a trailing space) | none | Nothing restarts, no state is emitted; `followField` decides it against the state's query |
| Keyboard Search | immediate | Follows the field, then searches its text now; ignored once that search has started; after an error it acts as Retry |
| Retry, back online after a connectivity error | immediate, next attempt | Follows the field, then runs its text again now (the runner's attempt number makes it a new value) |
| Restored query (process death) | immediate | Runs once, at start |

While a load waits (strict): one character shows `TooShort`, anything else the skeleton. The previous content never
stays under a new text: the state follows a write at the snapshot apply, and in the frame before that the screen
draws the waiting content of the field's text (`SearchState.contentFor`), whatever wrote the field.

Timeline for a slow first request:
```
t=0     "from"   → load(from) waits for the debounce
t=350            → request for "from" starts (slow)
t=450   "lost"   → load(from) CANCELED, its HTTP request dropped; skeleton at once
t=800            → request for "lost" starts → Loaded(lost) → results
"from" results are never dispatched; if one ever were, the reducer would drop it (query ≠ state's query).
```
- Retrofit `suspend` calls are canceled cooperatively: the HTTP request is dropped.
- `BaseDataSource.safeCall` catches `CancellationException` first and rethrows it, so cancellation is never turned into a `Failure`.
- `viewModelScope` cancels the whole pipeline when the ViewModel is cleared.
- The detail cancels the same way, through the same `LatestAttemptRunner`: a Retry cancels the running load in the
  call and an answer of the replaced attempt never reaches the screen, even one being delivered as the user taps.

## Why
- **`flatMapLatest` vs manual `Job` cancellation.** `job?.cancel(); job = launch { ... }` needs mutable state, can race between cancel and dispatch, and must be repeated for debounce and retry. `flatMapLatest` states the rule declaratively ("only the latest load matters") and is testable with virtual time. *Rejected:* manual `Job` handling, also in the detail.
- **Strict about superseded loads, on any dispatcher.** `flatMapLatest` cancels the running load only when its collector next runs: on a queued main dispatcher a request answering at the instant of a Retry would complete first, and an answer already in its buffer would still be delivered. So `LatestAttemptRunner` also cancels the running attempt in `replace()`, in the call, and pairs each answer with its attempt, dropping it on delivery unless that attempt is still the requested one. Dropping by query alone cannot tell two attempts of the same query apart. The planner and the detail share the runner: a flow of attempt numbers with `flatMapLatest` alone would let an answer being delivered when the user taps Retry land after it. *Rejected:* launching each load by hand (the debounce, the started load and the cancellation spread over the ViewModel again); a copy of the two protections in each screen.
- **Cancel at the keystroke, debounce inside the load.** With `debounce` before `flatMapLatest`, the running search would stay alive for 350 ms after the text changes, and an answer landing then would show under the new text. *Rejected:* canceling only when the debounce emits.
- **Retry and keyboard Search as new loads** instead of a separate `launch`: they are canceled by a new text exactly like any other load. A side `launch` could finish after a newer query and show stale data.
- **One owner of the text.** The field's `TextFieldState` holds it; the saved copy, the normalized query (`SearchState.query`, the query the content belongs to) and the load are derived from it by `followField`. Search, Retry and every result follow the field first, so none acts on an older copy. *Rejected:* copies in the state, the saved handle, the requested and the started load, kept in step by a snapshot counter (`fieldSyncs`).
- **Nothing runs inside an edit; one `snapshotFlow` follows every committed write.** The field's `InputTransformation` only caps the length. It is an API to change or reject input: it runs before the edit commits (a load answering inside it would re-follow the old text and leave the state on it, or on the skeleton for good), it also runs on cursor moves, and the clear button, undo and programmatic writes skip it. `snapshotFlow` sees every write, of any kind, once committed. *Rejected:* following edits from the transformation.
- **The state moves before the load.** `followField` dispatches `QueryChanged` before `planner.type`: on `Dispatchers.Main.immediate` a load whose answer needs no suspension (cached list, posters in memory) runs inside `type`, and its result must find the state already on its query. *Rejected:* deferring every answer with `yield()` (an unconfined dispatcher does not defer it, and on the phone it costs a frame).
- **The screen withholds content of another text.** The state follows at the snapshot apply, which can come a frame after the field draws a write; `SearchScreen` draws `SearchState.contentFor(field text)` in a `derivedStateOf`, the waiting content when the state's query is not the field's. It is the one guarantee of "never a frame of another text's content" for every kind of write, and it recomposes the content only when its answer changes, not per keystroke. The reducer still owns the content. *Rejected:* routing the clear button through the ViewModel (undo and programmatic writes would still need the check, and the field would get a second write path).
- **`snapshotFlow` of a never-equal value** (`FieldWrite`). `snapshotFlow` drops a value equal to the last it emitted, but Search, Retry and each result follow the field ahead of it, before the apply: the field can return to the last emitted text ("from" → "lost", Search, → "from" within one apply) while the state and the load are "lost".
- **Results carry their query**, so the reducer can drop one that is not the state's: correct even if a future change lets a stale result slip through. The field is followed before each result is applied (its committed text, never inside an edit), so an answer arriving as the user types is dropped, never shown under the new text.
- **Rethrowing `CancellationException`**: swallowing it lets a canceled coroutine keep running and emit an error state for a search the user has abandoned.
- **Debounce in the planner** (not in the UI) keeps the timing testable with `advanceTimeBy`, on the planner alone (`SearchLoadPlannerTest`).

## Rules
- All search work MUST run inside the planner's runner; never `launch` a search elsewhere. Any other load a user can retry (the detail) MUST run through a `LatestAttemptRunner` too. `results` has one collector, the ViewModel's.
- Nothing MUST run inside an edit of the field (no side effect in an `InputTransformation`); follow committed writes.
- Everything about the query MUST be derived from the field through `followField`; never keep another copy of the text.
- Code that catches exceptions MUST rethrow `CancellationException` before any generic `catch`, and do nothing else in that `catch` (detekt `SuspendFunSwallowedCancellation`); a test that counts cancellations uses `recordingCancellation` (`:core:testing`), a `finally`.
- MUST NOT use `runCatching` in suspend code (it catches `CancellationException`); `CancellationRulesTest` bans it in all production code, since a lambda run in a coroutine is suspend code without the keyword.
- MUST NOT use `GlobalScope` or a custom scope for screen work; use `viewModelScope`.
- Dispatchers MUST come from `AppDispatchers` so tests run on a `TestDispatcher`.

## Proven at every level
- Planner: debounce only for typed valid queries, Search and Retry at once, each load canceling the previous one (`SearchLoadPlannerTest`).
- ViewModel: a keystroke, a keyboard Search, a Retry or a reconnection cancels the load in flight; the canceled queries are asserted on the repository and their results never reach the state (`SearchCancellationTest`, `SearchImmediateMainTest`); the detail's Retry cancels its load (`DetailViewModelTest`).
- Planner: a replaced load is canceled in the call, also when its answer is due at that instant, and its buffered answers never arrive (`SearchLoadPlannerTest`).
- Order: on a queued and an eager main, with answers that suspend and answers that do not, a cleared field shows the highly rated list without a detour and Search before the apply never leaves the skeleton (`SearchFollowOrderTest`).
- Randomized: typing (its snapshot apply sometimes late), waits, Retry, Search, reconnections and failures over 256 fixed seeds, on a queued and an eager main dispatcher: every state belongs to the field, no superseded request completes (no exemption at the instant of a Retry), the final content is the field's (`SearchFuzzTest`).
- Screen: content that is not the field's text's is withheld (`SearchScreenTest`); through the real field, typing, paste, the clear button, undo and a programmatic write never show another text's rows in the next frame (`SearchFieldWritesTest`); random writes of every kind, Search and waits, checked frame by frame (`SearchScreenFuzzTest`).
- Network: canceling the search coroutine cancels the **OkHttp call** itself, observed with an `EventListener`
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
Tests that prove it: [SearchViewModelTest](../../feature/shows/presentation/src/test/kotlin/com/alvarorevilla/showscout/feature/shows/presentation/search/SearchViewModelTest.kt) and [SearchCancellationTest](../../feature/shows/presentation/src/test/kotlin/com/alvarorevilla/showscout/feature/shows/presentation/search/SearchCancellationTest.kt) (fast typing, cancellation at the keystroke, retry) · [errors](errors.md)
