# Class — navigation entries

`:feature:shows:presentation` · pkg `presentation.navigation` · `NavKey` routes + `EntryProviderScope<NavKey>` extension

## Purpose
Declares the feature's destinations (`SearchKey`, `DetailKey`) and how each one is rendered. `:app` only hosts these
entries in a `NavDisplay` with a back stack. Verify exact Navigation 3 API names on first sync.

## Why it is designed this way
- **Navigation 3: the back stack is plain state** (`rememberNavBackStack(SearchKey)`), a list the app adds to and
  removes from. Navigating is `backStack.add(key)`; going back is `removeLastOrNull()`. No graph DSL or string
  routes ([navigation](../../architecture/navigation.md)).
- **Feature-owned entries.** The feature knows its screens, keys and how to build their ViewModels, so it exposes
  `showsEntries(backStack)`. `:app` composes features without knowing their internals, and adding a screen does not
  touch `:app`. *Rejected:* a central navigation file in `:app` — it would depend on every screen's details and grow
  with each feature.
- **Typed, `@Serializable` keys.** `DetailKey(showId: Int)` is checked at compile time and can be saved and restored
  across process death. *Rejected:* string routes with path arguments.
- **Only the id is passed.** The key must be small and serializable, and the source of truth for a show is the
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
- Each `entry<Key>` builds its Route and wires callbacks to `backStack.add` / `removeLastOrNull`.
- ViewModels with arguments use assisted injection via `creationCallback`; never pass domain objects in keys.

## Template
```kotlin
/** Start destination. An object: it has no arguments. */
@Serializable data object SearchKey : NavKey

/** Carries only the id; the detail screen loads the show through its use case. */
@Serializable data class DetailKey(val showId: Int) : NavKey

/**
 * Entries owned by the shows feature. `:app` calls this inside its `entryProvider`;
 * it is the only place that mutates the back stack for this feature.
 */
fun EntryProviderScope<NavKey>.showsEntries(backStack: NavBackStack<NavKey>) {
    entry<SearchKey> {
        SearchRoute(onShowClick = { showId -> backStack.navigateToDetail(showId) })
    }
    entry<DetailKey> { key ->
        // Assisted injection: the runtime id goes to the factory, Hilt provides the rest.
        val viewModel = hiltViewModel<DetailViewModel, DetailViewModel.Factory>(
            creationCallback = { factory -> factory.create(key.showId) },
        )
        DetailRoute(viewModel = viewModel, onBack = { backStack.removeLastOrNull() })
    }
}

/**
 * Opens the detail only from the search screen. A double tap (or two rows tapped quickly) would
 * otherwise push several detail entries before the first transition finishes.
 */
internal fun NavBackStack<NavKey>.navigateToDetail(showId: Int) {
    if (lastOrNull() is SearchKey) add(DetailKey(showId))
}

// :app — host only; no feature knowledge beyond the start key and the entries function.
val backStack = rememberNavBackStack(SearchKey)
NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    // Per-entry saveable state and per-entry ViewModel store (cleared on pop).
    entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
    entryProvider = entryProvider { showsEntries(backStack) },
)
```

## How to test it
Unit test `navigateToDetail`: GIVEN the search key on top WHEN called twice THEN exactly one `DetailKey` is pushed.
Navigation is verified end to end: search, tap a result, assert the detail screen for that id, press back
([test-e2e](../tests/test-e2e.md)). The effect that triggers it is covered in [test-viewmodel](../tests/test-viewmodel.md).

## Common mistakes it prevents
- `:app` depending on every screen's internals.
- Untyped string routes and arguments parsed by hand.
- Large or stale objects stored in navigation state.
- ViewModels shared across entries or leaking after the entry is popped.
