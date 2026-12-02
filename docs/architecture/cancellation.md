# Architecture — cancellation

- The query lives in a `MutableStateFlow`. The pipeline `debounce(350) → map(trim) → distinctUntilChanged → combine(retry) → flatMapLatest` cancels the previous search coroutine as soon as a new query arrives, so an earlier slow response can never overwrite a newer one.
- Retrofit suspend calls are cancelled cooperatively: the HTTP request is dropped.
- `CancellationException` is always rethrown (by `BaseDataSource.safeCall`) and never turned into a `Failure`. `runCatching` is not used in suspend code.
- **Retry**: `Event.Retry` increments a counter combined with the query, so the same query re-runs immediately (bypassing `distinctUntilChanged`) inside the same cancellable pipeline.
