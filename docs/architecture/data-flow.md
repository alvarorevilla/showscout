# Architecture — data flow of a search

```
SearchScreen ── onEvent(QueryChanged) ──► SearchViewModel
  query.debounce → distinctUntilChanged → combine(retry) → flatMapLatest
    → SearchShowsUseCase(query)
    → ShowRepository (interface, domain)
    → ShowRepositoryImpl.cacheFirst
        → ShowSearchCacheDataSource.get   (valid hit → no network)
        → ShowRemoteDataSource.safeCall → TvMazeApi → DTO.toDomain()
        → ShowSearchCacheDataSource.save  (only on Success)
    → Outcome<List<Show>, DataError>
  → internal Event (Loading / Loaded / Failed) → reduce(state, event) → new State
SearchScreen ◄── state (collectAsStateWithLifecycle)
```
