# Class — navigation entries

`:feature:shows:presentation` · pkg `presentation.navigation` · `NavKey` routes + `EntryProviderScope<NavKey>` extension

## Purpose
Declares the feature's destinations (`SearchKey`, `DetailKey`) and how each one is rendered. `:app` only hosts these
entries in a `NavDisplay` with a back stack. Navigation 3 1.2.2 API names are verified (the code compiles against them).

## Why it is designed this way
- **Navigation 3: the back stack is plain state** (`rememberNavBackStack(SearchKey)`), a list the app adds to and
  removes from. Navigating is adding a key; going back is removing it, through guards (`navigateToDetail`, `navigateBack`). No graph DSL or string
  routes ([navigation](../../architecture/navigation.md)).
- **Feature-owned entries.** The feature knows its screens, keys and how to build their ViewModels, so it exposes
  `showsEntries(backStack)`. `:app` composes features without knowing their internals, and adding a screen does not
  touch `:app`. *Rejected:* a central navigation file in `:app` — it would depend on every screen's details and grow
  with each feature.
- **Typed, `@Serializable` keys.** `DetailKey(showId: Int, name: String)` is checked at compile time and can be saved and restored
  across process death. *Rejected:* string routes with path arguments.
- **The id, plus the known name for the top bar, is passed.** The key must be small and serializable, and the source of truth for a show is the
  repository (usually answering from the 5-minute cache). Passing the whole `Show` would bloat saved state and could
  show outdated data.
- **Assisted injection bridges key → ViewModel.** `hiltViewModel<DetailViewModel, DetailViewModel.Factory>` with a
  `creationCallback` hands `key.showId` to the [ViewModel](viewmodel.md) as a typed constructor argument.
- **The ViewModel-store entry decorator** gives each back-stack entry its own ViewModel, cleared when the entry is
  popped; the saveable-state decorator keeps `rememberSaveable` state per entry.
- **Routes receive callbacks, not the back stack.** `SearchRoute(onShowClick = ...)` stays reusable and testable;
  only this file mutates the back stack.

## Rules
- One `@Serializable` `NavKey` per destination; arguments are primitives/ids only.
- Expose one `fun EntryProviderScope<NavKey>.<feature>Entries(backStack)` per feature.
- Each `entry<Key>` builds its Route and wires callbacks to the guarded `navigateToDetail` / `navigateBack`.
- ViewModels with arguments use assisted injection via `creationCallback`; never pass domain objects in keys.

## Template
```kotlin
// :feature:shows:presentation · SearchKey.kt
/** Start destination. An object: it has no arguments. */
@Serializable
public data object SearchKey : NavKey

// :feature:shows:presentation · DetailKey.kt
/**
 * The id, which the detail loads the show by (from the detail cache while its entry is valid, else
 * the network), and the [name] already known from the tapped row, so the top bar shows it from the
 * first frame. Small and serializable, so the saved back stack restores both after process death.
 */
@Serializable
internal data class DetailKey(val showId: Int, val name: String) : NavKey

// :feature:shows:presentation · ShowsNavigation.kt
/**
 * Entries owned by the shows feature: `:app` calls this inside its `entryProvider` and knows
 * nothing about the screens. The only place that changes the back stack for this feature.
 * [searchActions] go at the top right of the search screen; the app gives them (the theme switch),
 * so this feature knows nothing about settings.
 */
public fun EntryProviderScope<NavKey>.showsEntries(
    backStack: NavBackStack<NavKey>,
    searchActions: @Composable RowScope.() -> Unit = {}
) {
    entry<SearchKey> {
        SearchRoute(onShowClick = backStack::navigateToDetail, actions = searchActions)
    }
    entry<DetailKey> { key ->
        DetailRoute(showId = key.showId, knownName = key.name, onBack = {
            backStack.navigateBack()
        })
    }
}

/**
 * Opens a detail only from search. A double tap, or two rows tapped before the transition ends,
 * would otherwise push several details; the first one wins.
 */
internal fun NavBackStack<NavKey>.navigateToDetail(showId: Int, name: String) {
    if (lastOrNull() is SearchKey) add(DetailKey(showId, name))
}

/**
 * Leaves a detail. Back is a queued effect and the detail stays tappable during its exit
 * transition, so two quick backs (top bar twice, or after the system back) must not pop search
 * too: Navigation 3 cannot show an empty back stack.
 */
internal fun NavBackStack<NavKey>.navigateBack() {
    if (lastOrNull() is DetailKey) removeLastOrNull()
}

// :app · ShowScoutApp.kt
/**
 * App shell: hosts the features' navigation entries and knows nothing about their screens. The
 * back stack is saved state (serializable keys), so it survives rotation and process death.
 * [searchActions] (the theme switch) come from the activity, which owns the settings.
 */
@Composable
internal fun ShowScoutApp(searchActions: @Composable RowScope.() -> Unit) {
    val backStack = rememberNavBackStack(SearchKey)
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.popUnlessRoot() },
        // Screens slide side by side; the predictive back gesture follows the same path.
        transitionSpec = { pushTransition() },
        popTransitionSpec = { popTransition() },
        predictivePopTransitionSpec = { popTransition() },
        // Per entry: its saveable UI state, and its own ViewModel store, cleared when it is popped.
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider {
            // The theme switch goes at the top right of the search screen.
            showsEntries(backStack, searchActions = searchActions)
        }
    )
}
```

## How to test it
Unit tests for the guards: `navigateToDetail` twice pushes one `DetailKey`; `navigateBack` twice keeps `SearchKey`.
The saved back stack is tested through `rememberNavBackStack`'s real saver with `StateRestorationTester`.
Navigation is verified end to end: search, tap a result, assert the detail screen for that id, press back
([test-e2e](../tests/test-e2e.md)). The effect that triggers it is covered in [test-viewmodel](../tests/test-viewmodel.md).

## Common mistakes it prevents
- `:app` depending on every screen's internals.
- Untyped string routes and arguments parsed by hand.
- Large or stale objects stored in navigation state.
- ViewModels shared across entries or leaking after the entry is popped.
