# Spec — ISSUE-130 Search with one owner of the text and shared helpers

| | |
|---|---|
| Issue | [#130](https://github.com/alvarorevilla/showscout/issues/130) |
| Milestone | v1.0.1 |
| Status | Approved |

## Context
Part 2 of 4 of the strict-review follow-up. The search query lives in five places (`TextFieldState`,
`SavedStateHandle`, `SearchState.query`, the requested `Load`, the `started` load), held together by a snapshot
counter (`fieldSyncs`), and the screen compared the field with a copy of its text in composition, recomposing on
every keystroke. `syncFieldText()` both reads the field and changes four things. Search and
Detail also copy five blocks (retry when online, load with skeleton and posters, the link message, the route's
snackbar, two lists), Detail cancels with a manual `Job`, and every screen registers its own system network callback.

## Scope
- The search field's `TextFieldState` is the only owner of the text. One command, `followField()`, reads it and
  derives the saved copy, the normalized query and the load; keyboard Search, Retry and every result read it first.
- `SearchLoadPlanner`: which load runs (debounce only for typed loads, immediate Search and Retry, a repeat after a
  failure), and the `flatMapLatest` that cancels the previous one. Unit-tested on its own.
- `SearchState.query` becomes the normalized query the content belongs to, set only by the reducer; the sync counter
  is removed (review: the screen withholds content of another text with `SearchState.contentFor` in a
  `derivedStateOf`).
- `DetailViewModel` loads through the `LatestAttemptRunner` the search planner uses (review: a flow of attempts with
  `flatMapLatest` only let a replaced answer land after a Retry).
- The automatic retry also covers a connectivity error that lands after a reconnection during its request, once per
  reconnection, and only that request: the visible content is a three-state stream (waiting for the network,
  loading, settled), so settled content drops the retry and a later error while online is not repeated.
- One `snapshotFlow` (of a never-equal value) follows every committed write to the field; nothing runs inside an
  edit (review: following edits from the field's `InputTransformation` ran before the commit and missed the clear
  button, undo and programmatic writes).
- Shared helpers: `retryConnectivityErrors` and `loadWithSkeleton` (`:core:architecture:presentation`),
  `rememberMessageShower` (`:core:ui`), `linkFailedEffect` and one `ShowList` (shows presentation).
- `ConnectivityManagerNetworkMonitor` is a singleton sharing one callback flow on an `@ApplicationScope` scope.
- Long functions split (`ScoutAsyncImage` with a pure `placeholderFor`, the monitor's callback and registration,
  `WindowTheme.apply`, the detail body, a pure `detailRows`); every UI composable takes `modifier`.
- The randomized fuzz test of the formal review, as a permanent test.

## Out of scope
- Any visible change: screenshots verify unchanged.
- Renames, visibility and test shape (#131); build flags and Konsist rules (#132).

## Requirements
| Id | Requirement |
|---|---|
| R1 | The search field's `TextFieldState` is the only owner of the text; the saved copy, the normalized query and the load are derived from it by one command. No sync counter: the reducer emits content for the query it belongs to, and the screen draws it only while that query is the field's text (else the waiting content). |
| R2 | `SearchLoadPlanner` decides and runs the loads: typed loads wait 350 ms, keyboard Search and Retry run at once on the current text, every load cancels the previous one (`flatMapLatest` down to the HTTP call), Search repeats a failed or still-waiting search, and only connectivity errors are retried when back online. |
| R3 | Every existing behaviour and test holds (adapted in mechanics only); the fuzz scenario (typing, waits, Retry, Search, reconnection, failures over 200+ seeds) proves that every emitted state belongs to the field, no superseded call completes and the final content matches the field. |
| R4 | Detail cancels like search, through the same `LatestAttemptRunner`: a Retry cancels the running load in the call and a replaced answer never arrives; no manual `Job`. |
| R5 | One helper each for retry-when-online, load-with-skeleton-and-preload, the link-failed message, the route's message snackbar and the two search lists. |
| R6 | One system network callback for the whole app: the monitor is a `@Singleton` sharing one upstream (`shareIn`, `WhileSubscribed`) on an injected `@ApplicationScope` scope; the registration guard stays. |
| R7 | The long functions are split; every UI composable takes `modifier: Modifier = Modifier`; `UiModeManager` is read with `getSystemService<UiModeManager>()`. |
| R8 | Typing does not recompose the screen: the screen reads the field's text only inside a `derivedStateOf` whose answer changes with the search, and a keystroke that keeps the same search emits no state. |
| R9 | Review: nothing runs inside an edit; the state moves before the load, so a load answering inside the call (eager main, no suspension) is applied, and keyboard Search after any write never leaves the skeleton for good. |
| R10 | Review: no frame draws another text's content after typing, paste, the clear button, undo or a programmatic write. |
| R11 | Review: a replaced load is cancelled in the call and its answers never arrive, also for a Retry or Search of the same query (no "tie" exemption in the fuzz test). |
| R12 | Review: the automatic retry subscribes to the monitor once and the monitor never repeats a value; returning after the 5 s timeout with a connectivity error retries once. |
| R13 | Review: in both screens, a Retry tapped while an older answer is being delivered wins at any interleaving: the older answer never lands after it. |
| R14 | A connectivity error that lands after a reconnection during its request (still online) is retried once automatically, in both screens; the retry belongs to that request only (any other outcome, or another request started before it, drops it) and a return to the screen retries only an error already on screen, so an error that happens later while online is never repeated; going offline drops the retry; at most one retry per reconnection, so an error under a connection that looks online never loops. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a planner **WHEN** a text is typed **THEN** its load starts after 350 ms; a blank or one-character text at once (R2) | `SearchLoadPlannerTest` |
| A2 | **GIVEN** a planner **WHEN** Search or Retry **THEN** the current text runs at once and the previous load is cancelled (R2) | `SearchLoadPlannerTest` |
| A3 | **GIVEN** a search that ran and succeeded **WHEN** Search **THEN** nothing; after a failure or during the debounce **THEN** run again (R2) | `SearchLoadPlannerTest` |
| A4 | **GIVEN** the same text with other spaces **WHEN** typed **THEN** not a new search (R1, R2) | `SearchViewModelTest`, `SearchCancellationTest` |
| A5 | **GIVEN** random typing (its apply sometimes late), waits, Retry, Search, reconnections and failures **WHEN** run over 256 fixed seeds, on a queued and an eager main dispatcher **THEN** every state belongs to its query (and, eager, to the field), no superseded call completes, the final content matches the field (R3) | `SearchFuzzTest` |
| A6 | **GIVEN** Search on a new text **WHEN** the old one is back in one frame **THEN** it is searched (R3) | `SearchCancellationTest`, `SearchImmediateMainTest` |
| A6b | **GIVEN** a text typed before its snapshot apply **WHEN** an older answer arrives **THEN** it is never shown under the new text (R1) | `SearchCancellationTest` |
| A7 | **GIVEN** results **WHEN** another text is typed into the real screen **THEN** the rows are gone in the same frame (R1) | `SearchScreenTest`, `SearchFieldWritesTest` |
| A8 | **GIVEN** results **WHEN** a keystroke keeps the same search **THEN** no state is emitted (R8) | `SearchViewModelTest` |
| A9 | **GIVEN** a slow detail load, or its answer being delivered **WHEN** Retry, 0 to 12 main-thread tasks after the answer is released **THEN** the first is cancelled and its result never lands (R4, R13) | `DetailViewModelTest`, `LatestAttemptRunnerTest` |
| A10 | **GIVEN** a connectivity error, another error or none **WHEN** back online **THEN** only the connectivity error retries (R5) | `RetryConnectivityErrorsTest` |
| A11 | **GIVEN** a slow, fast, failed or successful request **WHEN** loaded with the skeleton **THEN** Loading only after 150 ms, images preloaded only on success, folded into one result (R5) | `LoadWithSkeletonTest` |
| A12 | **GIVEN** a message **WHEN** shown from a route **THEN** the snackbar shows its text (R5) | `MessageShowerTest` |
| A13 | **GIVEN** two collectors of the monitor **WHEN** collecting **THEN** one system callback; the app graph gives one monitor (R6) | `ConnectivityManagerNetworkMonitorTest`, `AppGraphTest` |
| A14 | **GIVEN** a show **WHEN** its detail rows are built **THEN** only the known ones, in order (R7) | `DetailRowsTest` |
| A15 | **GIVEN** an image state **WHEN** the placeholder is chosen **THEN** the skeleton while loading, the icon on error or without a URL, none on success (R7) | `PlaceholderForTest` |
| A16 | Everything else: no behaviour or visible change | `./gradlew spotlessCheck detekt testDebugUnitTest -Proborazzi.test.verify=true koverVerify koverHtmlReport compileDebugAndroidTestKotlin` |
| A17 | **GIVEN** results **WHEN** the field is cleared, or blanked and searched before the apply, on a queued and an eager main with answers that need no suspension **THEN** the top-rated list, no detour, loaded once (R9) | `SearchFollowOrderTest` |
| A18 | **GIVEN** rows **WHEN** the field is changed by typing, paste, the clear button, undo or code **THEN** the next frame shows none of them; random writes of every kind checked frame by frame, a drawn network error only under its own text (R10) | `SearchFieldWritesTest`, `SearchScreenFuzzTest`, `SearchScreenTest` |
| A19 | **GIVEN** an answer due at the instant of a Retry, or buffered **WHEN** Retry **THEN** cancelled, never delivered (R11) | `SearchLoadPlannerTest`, `SearchFuzzTest` |
| A20 | **GIVEN** a collector arriving while sharing stops **WHEN** it subscribes **THEN** no repeated value, one retry; returning online after 5 s **THEN** one retry (R12) | `ConnectivityManagerNetworkMonitorTest`, `NetworkMonitorTest`, `SearchViewModelTest` |
| A21 | **GIVEN** an answer on its way **WHEN** a new attempt replaces it any number of main-thread tasks later, or as it is delivered **THEN** it never reaches the collector; the running attempt is cancelled in the call (R13) | `LatestAttemptRunnerTest`, `SearchLoadPlannerTest`, `DetailViewModelTest` |
| A22 | **GIVEN** a request in flight across a reconnection **WHEN** its network error lands online **THEN** one retry, and none more until the next reconnection (R14) | `DetailViewModelTest`, `SearchViewModelTest`, `RetryConnectivityErrorsTest`, `NetworkMonitorTest` |
| A23 | **GIVEN** a reconnection or a return to the screen with settled content (results, a success of the request in flight), or a reconnection during a request replaced before its answer (a new text, a cleared field) **WHEN** a later request fails with a network error while online **THEN** no automatic retry; offline in between **THEN** the retry waits for the next reconnection (R14) | `NetworkMonitorTest`, `RetryConnectivityErrorsTest`, `SearchReconnectionTest` |
| A24 | **GIVEN** a detail whose connection drops and returns while it is still Starting (before the skeleton) **WHEN** the same load shows the skeleton and then fails with a network error **THEN** it is retried exactly once: Starting and Loading are one load (R14) | `DetailViewModelTest` "GIVEN a reconnection before the skeleton WHEN the error lands while Loading THEN one retry" |

## Decisions
- [Search text owner](../../docs/architecture/decisions.md) (new).
- [Search load planner](../../docs/architecture/decisions.md) (new).
- [Detail retry trigger](../../docs/architecture/decisions.md) (new; the shared `LatestAttemptRunner` from the review).
- [Shared network monitor](../../docs/architecture/decisions.md) (new).
- Updated: "Retry", "Shared behaviour", "Search field state", "Content under the field", "Field writes and the
  snapshotFlow" (replaces "Sync counter"), "Back-online retry" (an error landing after a reconnection, scoped to the request in flight).
