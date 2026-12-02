# Presentation layer (`:feature:shows:presentation`)

Compose UI with an MVI-light / UDF ViewModel. No domain logic in composables.

## Contents
- `search/SearchViewModel`, `search/SearchUiState`, `search/SearchScreen`, `search/model/ShowUiModel`.
- `detail/DetailViewModel`, `detail/DetailUiState`, `detail/DetailScreen`.

## UI state
```kotlin
sealed interface SearchUiState {
    data object Idle : SearchUiState
    data object Loading : SearchUiState
    data object Empty : SearchUiState
    data class Success(val shows: List<ShowUiModel>) : SearchUiState
    data class Error(@StringRes val messageRes: Int) : SearchUiState
}
```

## ViewModel (search pipeline)
```kotlin
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchShows: SearchShowsUseCase,
) : ViewModel() {
    private val query = MutableStateFlow("")

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<SearchUiState> = query
        .debounce(DEBOUNCE_MS)
        .map { it.trim() }
        .distinctUntilChanged()
        .flatMapLatest { q -> if (q.length < 2) flowOf(SearchUiState.Idle) else searchFlow(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState.Idle)

    fun onQueryChange(value: String) { query.value = value }

    private fun searchFlow(q: String) = flow {
        emit(SearchUiState.Loading)
        emit(
            when (val result = searchShows(q)) {
                is Outcome.Success ->
                    if (result.value.isEmpty()) SearchUiState.Empty
                    else SearchUiState.Success(result.value.map(Show::toUiModel))
                is Outcome.Failure -> SearchUiState.Error(result.error.toMessageRes())
            }
        )
    }
    private companion object { const val DEBOUNCE_MS = 350L }
}
```
`flatMapLatest` cancels the previous search, so results from an earlier query are never shown.

## Screen (stateful route → stateless screen)
```kotlin
@Composable
fun SearchRoute(onShowClick: (Int) -> Unit, viewModel: SearchViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SearchScreen(state = state, onQueryChange = viewModel::onQueryChange, onShowClick = onShowClick)
}
```
- `LazyColumn(items(shows, key = { it.id }))`.
- Images via Coil (`AsyncImage`) with placeholder/error.
- One preview per state (Idle/Loading/Empty/Error/Success).

## Detail
`DetailViewModel` reads the show id from the navigation route, calls `GetShowUseCase`, and maps the `Outcome` to `DetailUiState` (Loading / NotFound / Content). The detail shows the poster plus several fields (genres, premiere, rating, network, status, summary).

## Tests (write first)
- Typing fast ("g", "gi", "girls") triggers a single search (debounce).
- A slow previous search does not overwrite a newer one (fake with per-query delay).
- Blank query → Idle; empty results → Empty; failure → Error.
