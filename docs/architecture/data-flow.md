# Architecture — data flow of a search

```
SearchScreen → SearchViewModel (query StateFlow)
  → SearchShowsUseCase(query)
  → ShowRepository (interface, domain)
  → ShowRepositoryImpl (data)
      → InMemoryShowCache  (hit → return without network)
      → ShowRemoteDataSource → TvMazeApi (HTTP) → ShowMapper (DTO → Show) → cache.put
  → ShowOutcome<List<Show>>
  → ViewModel maps to UiState → recomposition
```
