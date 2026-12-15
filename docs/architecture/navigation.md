# Architecture — navigation (Navigation 3)

## Summary
Navigation uses Navigation 3: the back stack is plain state, routes are serializable `NavKey`s owned by the feature, and the feature exposes its own entries.
`:app` only hosts them in a `NavDisplay`. `DetailViewModel` receives the show id through **assisted injection**.

## How it works
```kotlin
// :feature:shows:presentation · presentation.navigation
@Serializable data object SearchKey : NavKey
@Serializable internal data class DetailKey(val showId: Int, val name: String) : NavKey

public fun EntryProviderScope<NavKey>.showsEntries(
    backStack: NavBackStack<NavKey>,
    searchActions: @Composable RowScope.() -> Unit = {} // top-right actions given by :app (#64)
) {
    entry<SearchKey> { SearchRoute(onShowClick = backStack::navigateToDetail, actions = searchActions) }
    entry<DetailKey> { key ->
        // DetailRoute obtains its ViewModel with assisted injection: hiltViewModel<DetailViewModel,
        // DetailViewModel.Factory>(creationCallback = { it.create(showId) }), one per entry.
        DetailRoute(showId = key.showId, knownName = key.name, onBack = { backStack.navigateBack() })
    }
}

// :app
val backStack = rememberNavBackStack(SearchKey)
NavDisplay(backStack, onBack = { backStack.popUnlessRoot() },
    entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
    entryProvider = entryProvider { showsEntries(backStack, searchActions = searchActions) })
```
Flow: row tap → `SearchEvent.ShowClicked(id, name)` → `SearchEffect.NavigateToDetail(id, name)` → `SearchRoute` calls
`onShowClick(id, name)` → `backStack.navigateToDetail(id, name)`.
- The id and the name known from the tapped row are passed. Detail loads the `Show` through `GetShowUseCase`
  (cache-first by id); the name is only for the top bar until the data arrives (#67).
- The ViewModel-store entry decorator scopes one ViewModel per back-stack entry, so popping Detail clears its ViewModel.
- Transitions (`:app`, `ScreenTransitions.kt`): screens slide side by side, the reverse on back and on the predictive
  back gesture (`ScreenTransitionsTest`).
- `DetailViewModel` is `@HiltViewModel(assistedFactory = DetailViewModel.Factory::class)` with `@AssistedInject constructor(@Assisted showId: Int, getShow: GetShowUseCase, networkMonitor: NetworkMonitor, imagePreloader: ImagePreloader)`.

## Why
- **Navigation 3 vs a `NavController` graph.** The back stack is a `List` the app owns, so navigating is `add` / `removeLastOrNull`, routes are typed objects (no string routes), and it fits Compose state naturally.
- **Feature-owned entries vs a central graph in `:app`.** If `:app` declared every screen, it would need the screens public and would hold route logic. With `showsEntries(backStack)` the feature owns its keys and wiring; `:app` only hosts. A second feature adds one line in `:app`.
- **Navigation as an `Effect`** keeps the ViewModel free of navigation APIs and makes "tap → navigate" a unit test on effects.
- **Pass the id, plus the name for the top bar**: keys stay small and serializable for saved state; the data is
  loaded by id, so it is never duplicated or stale. The name only fills the bar while loading (#67).
- **Assisted injection vs `SavedStateHandle`.** `SavedStateHandle["showId"]` is an untyped string lookup coupled to navigation args. An assisted `showId: Int` is a typed constructor parameter, so the test simply constructs `DetailViewModel(SHOW_ID, GetShowUseCase(repository), networkMonitor, imagePreloader)`.

## Guards
- `navigateToDetail` pushes only when `SearchKey` is on top: a double tap or two quick rows open one detail.
- `navigateBack` pops only when a `DetailKey` is on top: two quick backs (top bar twice, or after the system back)
  never pop search, because Navigation 3 cannot show an empty back stack.
- `popUnlessRoot` (the host's system Back) never pops the last screen: during an exit transition the system back
  handler can still fire after the detail's own back already popped it (found on the phone: it crashed with
  "NavDisplay backstack cannot be empty").

## Rules
- Each feature MUST own its `NavKey`s and expose `EntryProviderScope<NavKey>.xEntries(backStack)` in `presentation.navigation`.
- `NavKey`s MUST be `@Serializable` and carry only ids/primitive arguments, never domain objects.
- ViewModels MUST NOT reference the back stack; navigation MUST be emitted as an `Effect` and handled in the `XRoute`.
- Screen arguments MUST be passed with assisted injection (`@AssistedInject` + `hiltViewModel(creationCallback)`).
- `:app` MUST NOT declare feature screens; it only calls the feature's entries function.

## Pitfalls
- Omitting `rememberViewModelStoreNavEntryDecorator()` scopes ViewModels to the Activity: two detail entries would share one ViewModel.
- Pushing a `DetailKey` from the screen on every recomposition instead of from an effect handler creates duplicate entries.
- Navigation 3 1.2.2 API names are verified (the code compiles against them); recheck them when updating the version.
- Single pane on every device (owner decision); a list-detail layout for large screens (Material 3 adaptive with
  Navigation 3) is out of scope.
- An effect still queued when its entry is disposed would be delivered when the entry returns; the collector
  delivers immediately while composed, so in practice the window is a frame.
- Effects are fire-once: collect them with `ObserveEffects` (`repeatOnLifecycle(STARTED)`), not in a bare `LaunchedEffect` that may miss them.

## Related
Templates: [navigation-entries](../templates/classes/navigation-entries.md) · [viewmodel](../templates/classes/viewmodel.md) · [effect](../templates/classes/effect.md) · [screen](../templates/classes/screen.md) · tests: [test-e2e](../templates/tests/test-e2e.md)
