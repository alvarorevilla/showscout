# ViewModel (MVI-light / UDF)

- **Module:** `:feature:shows:presentation`
- Private `MutableStateFlow` query; state derived with debounce + distinctUntilChanged + flatMapLatest.

```kotlin
@HiltViewModel
class SearchViewModel @Inject constructor(private val searchShows: SearchShowsUseCase) : ViewModel() {
    private val query = MutableStateFlow("")

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<SearchUiState> = query
        .debounce(DEBOUNCE_MS).map { it.trim() }.distinctUntilChanged()
        .flatMapLatest { q -> if (q.length < 2) flowOf(SearchUiState.Idle) else searchFlow(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState.Idle)

    fun onQueryChange(value: String) { query.value = value }

    private fun searchFlow(q: String) = flow {
        emit(SearchUiState.Loading)
        emit(searchShows(q).fold(
            onSuccess = { if (it.isEmpty()) SearchUiState.Empty else SearchUiState.Success(it.map(Show::toUiModel)) },
            onFailure = { SearchUiState.Error(it.toMessageRes()) },
        ))
    }
    private companion object { const val DEBOUNCE_MS = 350L }
}
```
