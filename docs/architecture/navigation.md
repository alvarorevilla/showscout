# Architecture — navigation (Navigation 3)

- Routes are serializable `NavKey`s owned by the feature: `SearchKey`, `DetailKey(showId: Int)`. Only the id is passed.
- The feature exposes its entries: `fun EntryProviderScope<NavKey>.showsEntries(backStack)`. `:app` only hosts them in a `NavDisplay`.
- The back stack is state (`rememberNavBackStack(SearchKey)`); a ViewModel-store entry decorator scopes one ViewModel per entry.
- `DetailViewModel` receives the id through **assisted injection** (`@AssistedInject` + `hiltViewModel(creationCallback)`).
