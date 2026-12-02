# Class — ViewModel

Extends `BaseMviViewModel`. The search is a cancellable flow that dispatches internal events to the reducer.

```kotlin
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchShows: SearchShowsUseCase,
) : BaseMviViewModel<SearchState, SearchEvent, SearchEffect>(SearchState()) {

    private val query = MutableStateFlow("")
    private val retry = MutableStateFlow(0)

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    override fun onInitialize() {
        combine(query.debounce(DEBOUNCE_MS).map { it.trim() }.distinctUntilChanged(), retry) { q, _ -> q }
            .flatMapLatest(::searchFlow)
            .onEach(::dispatch)
            .launchIn(viewModelScope)
    }

    override fun onEvent(event: SearchEvent) = when (event) {
        is SearchEvent.QueryChanged -> { query.value = event.query; dispatch(event) }
        SearchEvent.Retry -> retry.update { it + 1 }
        is SearchEvent.ShowClicked -> sendEffect(SearchEffect.NavigateToDetail(event.showId))
        SearchEvent.Cleared, SearchEvent.Loading, is SearchEvent.Loaded, is SearchEvent.Failed -> dispatch(event)
    }

    override fun reduce(state: SearchState, event: SearchEvent): SearchState = when (event) {
        is SearchEvent.QueryChanged -> state.copy(query = event.query)
        SearchEvent.Cleared -> state.copy(content = SearchContent.Idle)
        SearchEvent.Loading -> state.copy(content = SearchContent.Loading)
        is SearchEvent.Loaded -> state.copy(
            content = if (event.shows.isEmpty()) SearchContent.Empty
            else SearchContent.Success(event.shows.map(Show::toUiModel)),
        )
        is SearchEvent.Failed -> state.copy(content = SearchContent.Error(event.error.toMessageRes()))
        SearchEvent.Retry, is SearchEvent.ShowClicked -> state
    }

    private fun searchFlow(q: String): Flow<SearchEvent> =
        if (q.length < MIN_QUERY_LENGTH) flowOf(SearchEvent.Cleared)
        else flow {
            emit(SearchEvent.Loading)
            emit(searchShows(q).fold(onSuccess = SearchEvent::Loaded, onFailure = SearchEvent::Failed))
        }

    private companion object {
        const val DEBOUNCE_MS = 350L
        const val MIN_QUERY_LENGTH = 2
    }
}
```

Detail uses **assisted injection** for the id:
```kotlin
@HiltViewModel(assistedFactory = DetailViewModel.Factory::class)
class DetailViewModel @AssistedInject constructor(
    @Assisted private val showId: Int,
    private val getShow: GetShowUseCase,
) : BaseMviViewModel<DetailState, DetailEvent, DetailEffect>(DetailState()) {
    override fun onInitialize() = load()
    // load(): dispatch(Loading); dispatch(getShow(showId).fold(::Loaded, ::Failed))

    @AssistedFactory
    interface Factory { fun create(showId: Int): DetailViewModel }
}
```
