# Class — screen

Stateful route + stateless screen; effects collected with the lifecycle; one preview per state.

```kotlin
@Composable
fun SearchRoute(onShowClick: (Int) -> Unit, viewModel: SearchViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ObserveEffects(viewModel.effect) { effect ->
        when (effect) { is SearchEffect.NavigateToDetail -> onShowClick(effect.showId) }
    }
    SearchScreen(state = state, onEvent = viewModel::onEvent)
}

@Composable
internal fun SearchScreen(state: SearchState, onEvent: (SearchEvent) -> Unit, modifier: Modifier = Modifier) {
    // TextField(state.query, onValueChange = { onEvent(SearchEvent.QueryChanged(it)) })
    // when (state.content) { Idle → hint; Loading → skeleton; Empty; Error → [Retry]; Success →
    //   LazyColumn { items(shows, key = { it.id }) { ShowRow(it) { onEvent(ShowClicked(it.id)) } } } }
}
```
`ObserveEffects` lives in `:core:ui` (collects with `repeatOnLifecycle(STARTED)`).
