# Code templates

The canonical shape for each type of class. **When you create a new class, copy its template here and fill it in** so every class of the same type looks the same. Package base: `com.alvarorevilla.showscout`.

> The `shows` feature is the live reference: any new feature is cloned from it. These templates keep individual classes consistent.

---

## DTO — `:feature:shows:data` · `data.remote.dto`
All fields nullable; no business logic.
```kotlin
@Serializable
data class ShowDto(
    val id: Int? = null,
    val name: String? = null,
    val genres: List<String>? = null,
    val premiered: String? = null,
    val rating: RatingDto? = null,
    val language: String? = null,
    val status: String? = null,
    val network: NetworkDto? = null,
    val officialSite: String? = null,
    val image: ImageDto? = null,
    val summary: String? = null,
)
```

## Mapper — `:feature:shows:data` · `data.remote.mapper`
Top-level `internal` extension; drops invalid items by returning null.
```kotlin
internal fun ShowDto.toDomain(): Show? {
    val id = id ?: return null
    val name = name?.takeIf { it.isNotBlank() } ?: return null
    return Show(
        id = id,
        name = name,
        genres = genres.orEmpty(),
        premiered = premiered,
        rating = rating?.average,
        language = language,
        status = status,
        network = network?.name,
        officialSite = officialSite,
        imageUrl = image?.medium,
        summary = summary.orEmpty().stripHtml(),
    )
}
```

## API — `:feature:shows:data` · `data.remote`
Retrofit interface; one HTTP verb per function.
```kotlin
internal interface TvMazeApi {
    @GET("search/shows") suspend fun searchShows(@Query("q") query: String): List<SearchResultDto>
    @GET("shows/{id}")   suspend fun getShow(@Path("id") id: Int): ShowDto
}
```

## Data source — `:feature:shows:data` · `data.remote`
Interface + `internal` impl. Returns domain models wrapped in `Outcome`. Rethrows cancellation.
```kotlin
interface ShowRemoteDataSource {
    suspend fun search(query: String): ShowOutcome<List<Show>>
    suspend fun getById(id: Int): ShowOutcome<Show?>
}

internal class ShowRemoteDataSourceImpl @Inject constructor(
    private val api: TvMazeApi,
    private val dispatchers: AppDispatchers,
) : ShowRemoteDataSource {
    override suspend fun search(query: String): ShowOutcome<List<Show>> =
        withContext(dispatchers.io) {
            try {
                Outcome.Success(api.searchShows(query).mapNotNull { it.show?.toDomain() })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Outcome.Failure(e.toSearchError())
            }
        }
}
```

## Cache — `:feature:shows:data` · `data.cache`
In-memory, TTL, `Mutex`, injected `TimeSource`. Network stays outside the lock.
```kotlin
class InMemoryShowCache(
    private val ttl: Duration = 3.minutes,
    private val timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
) {
    private data class Entry(val shows: List<Show>, val at: ComparableTimeMark)
    private val mutex = Mutex()
    private val entries = mutableMapOf<String, Entry>()

    suspend fun get(key: String): List<Show>? = mutex.withLock {
        val e = entries[key] ?: return null
        if (e.at.elapsedNow() < ttl) e.shows else { entries.remove(key); null }
    }
    suspend fun put(key: String, shows: List<Show>) = mutex.withLock {
        entries[key] = Entry(shows, timeSource.markNow())
    }
}
```

## Repository — interface in `domain`, impl in `data`
```kotlin
// domain · domain.repository
interface ShowRepository {
    suspend fun search(query: String): ShowOutcome<List<Show>>
    suspend fun getById(id: Int): ShowOutcome<Show?>
}

// data · data.repository  (cache-first; only Success is cached)
@Singleton
internal class ShowRepositoryImpl @Inject constructor(
    private val remote: ShowRemoteDataSource,
    private val cache: InMemoryShowCache,
) : ShowRepository {
    override suspend fun search(query: String): ShowOutcome<List<Show>> {
        val key = query.trim().lowercase()
        cache.get(key)?.let { return Outcome.Success(it) }
        return when (val result = remote.search(key)) {
            is Outcome.Success -> result.also { cache.put(key, it.value) }
            is Outcome.Failure -> result
        }
    }
    override suspend fun getById(id: Int): ShowOutcome<Show?> = remote.getById(id)
}
```

## Entity — `:feature:shows:domain` · `domain.model`
Immutable `data class`; essential fields non-null.
```kotlin
data class Show(
    val id: Int,
    val name: String,
    val genres: List<String>,
    val premiered: String?,
    val rating: Double?,
    val language: String?,
    val status: String?,
    val network: String?,
    val officialSite: String?,
    val imageUrl: String?,
    val summary: String,
)
```

## Result & error — `Outcome` in `:core:common`, `SearchError` in `domain`
```kotlin
// :core:common · core.common.result
sealed interface Outcome<out T, out E> {
    data class Success<T>(val value: T) : Outcome<T, Nothing>
    data class Failure<E>(val error: E) : Outcome<Nothing, E>
}
inline fun <T, E, R> Outcome<T, E>.fold(onSuccess: (T) -> R, onFailure: (E) -> R): R = when (this) {
    is Outcome.Success -> onSuccess(value)
    is Outcome.Failure -> onFailure(error)
}

// domain · domain.error
sealed interface SearchError { data object Network; data object RateLimited; data object Unknown }
typealias ShowOutcome<T> = Outcome<T, SearchError>
```

## Use case — `:feature:shows:domain` · `domain.usecase`
Single responsibility, `suspend operator fun invoke`, no state, no try/catch.
```kotlin
class SearchShowsUseCase @Inject constructor(private val repository: ShowRepository) {
    suspend operator fun invoke(query: String): ShowOutcome<List<Show>> {
        val q = query.trim()
        if (q.length < MIN_QUERY_LENGTH) return Outcome.Success(emptyList())
        return repository.search(q)
    }
    private companion object { const val MIN_QUERY_LENGTH = 2 }
}
```

## UI state — `:feature:shows:presentation` · `presentation.search`
Immutable sealed interface.
```kotlin
sealed interface SearchUiState {
    data object Idle : SearchUiState
    data object Loading : SearchUiState
    data object Empty : SearchUiState
    data class Success(val shows: List<ShowUiModel>) : SearchUiState
    data class Error(@StringRes val messageRes: Int) : SearchUiState
}
```

## ViewModel — `:feature:shows:presentation`
MVI-light: private `MutableStateFlow`, state derived with the search pipeline.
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

## Screen — `:feature:shows:presentation`
Stateful route + stateless screen; one preview per state.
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
) { /* TextField + when(state) { ... LazyColumn(items, key = { it.id }) } */ }
```

## DI module — `:feature:shows:data` · `data.di`
```kotlin
@Module
@InstallIn(SingletonComponent::class)
internal abstract class ShowDataModule {
    @Binds @Singleton
    abstract fun bindRepository(impl: ShowRepositoryImpl): ShowRepository

    @Binds
    abstract fun bindRemoteDataSource(impl: ShowRemoteDataSourceImpl): ShowRemoteDataSource

    companion object {
        @Provides @Singleton
        fun provideCache(): InMemoryShowCache = InMemoryShowCache()

        @Provides @Singleton
        fun provideApi(retrofit: Retrofit): TvMazeApi = retrofit.create(TvMazeApi::class.java)
    }
}
```

---

## Test templates — `src/test`, names `` `GIVEN … WHEN … THEN …` ``

### Use case (fake repository)
```kotlin
@Test
fun `GIVEN repository returns shows WHEN invoke THEN returns them`() = runTest {
    repository.result = Outcome.Success(listOf(aShow))
    val result = useCase("girls")
    assertEquals(Outcome.Success(listOf(aShow)), result)
}
```

### Repository / cache (fake remote with callCount + TestTimeSource)
```kotlin
@Test
fun `GIVEN cached query within TTL WHEN search THEN remote not called`() = runTest {
    remote.result = Outcome.Success(listOf(aShow))
    repository.search("girls")
    timeSource += 2.minutes
    repository.search("girls")
    assertEquals(1, remote.callCount)
}

@Test
fun `GIVEN cache expired WHEN search THEN refetches`() = runTest {
    remote.result = Outcome.Success(listOf(aShow))
    repository.search("girls")
    timeSource += 4.minutes
    repository.search("girls")
    assertEquals(2, remote.callCount)
}
```

### ViewModel (MainDispatcherRule + Turbine / state.value)
```kotlin
@get:Rule val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

@Test
fun `GIVEN slow previous search WHEN new query THEN only latest results shown`() = runTest {
    remote.delays = mapOf("girls" to 1_000L, "gossip" to 100L)
    // onQueryChange("girls"); advanceTimeBy(...); onQueryChange("gossip"); advanceUntilIdle()
    // assert state is Success(gossip) and "girls" was cancelled
}
```
