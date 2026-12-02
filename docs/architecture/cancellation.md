# Architecture — cancellation

The query is a `StateFlow`. The pipeline `debounce → distinctUntilChanged → flatMapLatest` cancels the previous search coroutine when a new query arrives, so a slow earlier response can never overwrite a newer one.

Retrofit's suspend calls are cancelled cooperatively, so the HTTP request is actually dropped. `CancellationException` is always rethrown, never turned into an error value (`runCatching` is banned in suspend code for this reason).
