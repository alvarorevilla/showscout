# Architecture — navigation (Navigation 3)

## Summary
Navigation uses Navigation 3: the back stack is plain state, routes are serializable `NavKey`s owned by the feature, and the feature exposes its own entries.
`:app` only hosts them in a `NavDisplay`. `DetailViewModel` receives the show id through **assisted injection**.

## How it works
```kotlin
// :feature:shows:presentation · presentation.navigation
@Serializable data object SearchKey : NavKey
@Serializable data class DetailKey(val showId: Int) : NavKey

fun EntryProviderScope<NavKey>.showsEntries(backStack: NavBackStack<NavKey>) {
    entry<SearchKey> { SearchRoute(onShowClick = { backStack.add(DetailKey(it)) }) }
    entry<DetailKey> { key ->
        val vm = hiltViewModel<DetailViewModel, DetailViewModel.Factory>(
            creationCallback = { it.create(key.showId) },
        )
        DetailRoute(viewModel = vm, onBack = { backStack.removeLastOrNull() })
    }
}

// :app
val backStack = rememberNavBackStack(SearchKey)
NavDisplay(backStack, onBack = { backStack.removeLastOrNull() },
    entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
    entryProvider = entryProvider { showsEntries(backStack) })
```
Flow: row tap → `SearchEvent.ShowClicked(id)` → `SearchEffect.NavigateToDetail(id)` → `SearchRoute` calls `onShowClick(id)` → `backStack.add(DetailKey(id))`.
- Only the id is passed. Detail loads the `Show` through `GetShowUseCase` (cache-first by id).
- The ViewModel-store entry decorator scopes one ViewModel per back-stack entry, so popping Detail clears its ViewModel.
- `DetailViewModel` is `@HiltViewModel(assistedFactory = DetailViewModel.Factory::class)` with `@AssistedInject constructor(@Assisted showId: Int, getShow: GetShowUseCase)`.

## Why
- **Navigation 3 vs a `NavController` graph.** The back stack is a `List` the app owns, so navigating is `add` / `removeLastOrNull`, routes are typed objects (no string routes), and it fits Compose state naturally.
- **Feature-owned entries vs a central graph in `:app`.** If `:app` declared every screen, it would need the screens public and would hold route logic. With `showsEntries(backStack)` the feature owns its keys and wiring; `:app` only hosts. A second feature adds one line in `:app`.
- **Navigation as an `Effect`** keeps the ViewModel free of navigation APIs and makes "tap → navigate" a unit test on effects.
- **Pass only the id**: keys stay small and serializable for saved state; data is not duplicated or stale.
- **Assisted injection vs `SavedStateHandle`.** `SavedStateHandle["showId"]` is an untyped string lookup coupled to navigation args. An assisted `showId: Int` is a typed constructor parameter, so the test is simply `DetailViewModel(showId = 1, getShow)`.

## Rules
- Each feature MUST own its `NavKey`s and expose `EntryProviderScope<NavKey>.xEntries(backStack)` in `presentation.navigation`.
- `NavKey`s MUST be `@Serializable` and carry only ids/primitive arguments, never domain objects.
- ViewModels MUST NOT reference the back stack; navigation MUST be emitted as an `Effect` and handled in the `XRoute`.
- Screen arguments MUST be passed with assisted injection (`@AssistedInject` + `hiltViewModel(creationCallback)`).
- `:app` MUST NOT declare feature screens; it only calls the feature's entries function.

## Pitfalls
- Omitting `rememberViewModelStoreNavEntryDecorator()` scopes ViewModels to the Activity: two detail entries would share one ViewModel.
- Pushing a `DetailKey` from the screen on every recomposition instead of from an effect handler creates duplicate entries.
- Navigation 3 API names are still evolving; verify them against the version in the catalog on first sync.
- Effects are fire-once: collect them with `ObserveEffects` (`repeatOnLifecycle(STARTED)`), not in a bare `LaunchedEffect` that may miss them.

## Related
Templates: [navigation-entries](../templates/classes/navigation-entries.md) · [viewmodel](../templates/classes/viewmodel.md) · [effect](../templates/classes/effect.md) · [screen](../templates/classes/screen.md) · tests: [test-e2e](../templates/tests/test-e2e.md)
