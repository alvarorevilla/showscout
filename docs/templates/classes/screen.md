# Screen (stateful route + stateless screen)

- **Module:** `:feature:shows:presentation`
- Stateful `XRoute` (owns the VM) → stateless `XScreen(state, callbacks)`; one preview per state.

```kotlin
@Composable
fun SearchRoute(onShowClick: (Int) -> Unit, viewModel: SearchViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SearchScreen(state = state, onQueryChange = viewModel::onQueryChange, onShowClick = onShowClick)
}

@Composable
internal fun SearchScreen(
    state: SearchUiState,
    onQueryChange: (String) -> Unit,
    onShowClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // TextField(onValueChange = onQueryChange)
    // when (state) { Idle/Loading/Empty/Error/Success ->
    //   LazyColumn { items(state.shows, key = { it.id }) { ShowRow(it, onClick = { onShowClick(it.id) }) } } }
}
```
