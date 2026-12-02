# Archetype — BaseDataSource

`:core:architecture:data` · pkg `core.architecture.data.datasource` (depends on Retrofit for `HttpException`)

```kotlin
abstract class BaseDataSource(private val dispatchers: AppDispatchers) {

    protected suspend fun <T> safeCall(block: suspend () -> T): Outcome<T, DataError> =
        withContext(dispatchers.io) {
            try {
                Outcome.Success(block())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Outcome.Failure(e.toDataError())
            }
        }
}

internal fun Throwable.toDataError(): DataError = when (this) {
    is HttpException -> when (code()) {
        HTTP_TOO_MANY_REQUESTS -> DataError.RateLimited
        in HTTP_SERVER_ERRORS -> DataError.Server(code())
        else -> DataError.Unknown
    }
    is IOException -> DataError.Network
    else -> DataError.Unknown
}

private const val HTTP_TOO_MANY_REQUESTS = 429
private val HTTP_SERVER_ERRORS = 500..599
```
