# Class — navigation entries

Owned by the feature (`presentation.navigation`); `:app` only hosts them. Verify exact Navigation 3 API names on first sync.

```kotlin
@Serializable data object SearchKey : NavKey
@Serializable data class DetailKey(val showId: Int) : NavKey

fun EntryProviderScope<NavKey>.showsEntries(backStack: NavBackStack<NavKey>) {
    entry<SearchKey> {
        SearchRoute(onShowClick = { backStack.add(DetailKey(it)) })
    }
    entry<DetailKey> { key ->
        val viewModel = hiltViewModel<DetailViewModel, DetailViewModel.Factory>(
            creationCallback = { factory -> factory.create(key.showId) },
        )
        DetailRoute(viewModel = viewModel, onBack = { backStack.removeLastOrNull() })
    }
}

// :app
val backStack = rememberNavBackStack(SearchKey)
NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
    entryProvider = entryProvider { showsEntries(backStack) },
)
```
