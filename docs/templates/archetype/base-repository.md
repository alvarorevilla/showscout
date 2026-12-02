# Archetype — BaseRepository

`:core:architecture:data` · pkg `core.architecture.data.repository`

```kotlin
abstract class BaseRepository {

    /** Returns a valid cached value without network; otherwise fetches and stores only on success. */
    protected suspend fun <K : Any, V : Any> cacheFirst(
        key: K,
        read: suspend (K) -> V?,
        write: suspend (K, V) -> Unit,
        fetch: suspend () -> Outcome<V, DataError>,
    ): Outcome<V, DataError> {
        read(key)?.let { return Outcome.Success(it) }
        return fetch().also { result ->
            if (result is Outcome.Success) write(key, result.value)
        }
    }
}
```
