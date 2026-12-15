# Archetype — BaseDataSource

`:core:architecture:data` · pkg `core.architecture.data.datasource` (depends on Retrofit for `HttpException`)

## Purpose
The single boundary where exceptions from infrastructure (Retrofit, OkHttp) become values. Remote data sources
wrap every call in `safeCall { }` and get back an `Outcome<T, DataError>` that has already been moved off the main
thread and classified.

## Why it is designed this way
- **One mapping point.** Exceptions are translated once, here; repositories, use cases and ViewModels never see
  them. The table lives in [errors](../../architecture/errors.md).
- **`CancellationException` is rethrown first.** Coroutine cancellation is delivered as an exception. If it were
  caught and turned into `Failure`, a search cancelled by `flatMapLatest` (because the user kept typing) would
  surface as an error state, and the cancelled coroutine would keep running instead of stopping. The catch
  order matters: the cancellation clause must come before the generic one.
- **`try/catch` instead of `runCatching`.** `runCatching` catches `Throwable`, including cancellation, which is why
  it is forbidden in suspend code ([code-style](../../conventions/code-style.md)).
- **Catches `Exception`, not `Throwable`.** `Error`s such as `OutOfMemoryError` indicate a broken process and
  should crash, not become `DataError.Unknown`.
- **`withContext(dispatchers.io)` inside the base.** Callers never choose a dispatcher, and the injected
  [AppDispatchers](app-dispatchers.md) lets tests run it on a `TestDispatcher`. Retrofit suspend calls are
  main-safe already, but mapping and any blocking code in `block` also stay off the main thread.
- **Abstract class with a `protected` helper.** Subclasses inherit behavior, not just a contract, and `safeCall`
  is not part of their public API.
- **Logs the original exception (debug only).** The `DataError` tells the user what to do; the exception, sent to
  the injected [Logger](logger.md), tells the developer what failed. Cancellation is never logged.
- **Lives in the data module, not domain.** It needs Retrofit's `HttpException`; domain stays free of it.

## Rules
- Every remote data source implementation extends `BaseDataSource` and wraps each call in `safeCall { }`.
- Put only the remote call and the DTO-to-domain mapping inside `block`; no caching or business rules.
- Never catch exceptions inside `block`; let `safeCall` classify them.
- Add a new HTTP mapping here (and a `DataError` case if needed), never in a subclass.

## Template
```kotlin
private const val TAG = "BaseDataSource"
private const val REMOTE_CALL_FAILED = "Remote call failed as "
private const val HTTP_NOT_FOUND = 404
private const val HTTP_TOO_MANY_REQUESTS = 429
private const val HTTP_SERVER_ERROR_MIN = 500
private const val HTTP_SERVER_ERROR_MAX = 599
private val httpServerErrors = HTTP_SERVER_ERROR_MIN..HTTP_SERVER_ERROR_MAX

/**
 * Base for remote data sources: runs a call on the IO dispatcher and converts any exception into
 * `Outcome.Failure(DataError)`, except coroutine cancellation, which must keep propagating.
 */
public abstract class BaseDataSource(
    private val dispatchers: AppDispatchers,
    /** Also for subclasses, to report data they recover from (for example, items they drop). */
    protected val logger: Logger
) {

    /**
     * Executes [block] on [AppDispatchers.io] and returns its result as an [Outcome].
     *
     * `CancellationException` is rethrown so structured concurrency still works (a superseded
     * search stops instead of becoming an error). Only `Exception` is caught; JVM `Error`s should
     * crash. Every mapped failure is logged with its original exception (debug builds only).
     */
    protected suspend fun <T> safeCall(block: suspend () -> T): Outcome<T, DataError> =
        withContext(dispatchers.io) {
            try {
                Outcome.Success(block())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val error = e.toDataError()
                logger.warn(TAG, "$REMOTE_CALL_FAILED$error", e)
                Outcome.Failure(error)
            }
        }
}

/**
 * The single exception-to-error table: HTTP 404, 429 and 5xx by code, a timeout, other I/O as a
 * network failure, anything else unknown. Private: tested through `safeCall`, one case per row.
 */
private fun Throwable.toDataError(): DataError = when (this) {
    is HttpException -> when (code()) {
        HTTP_NOT_FOUND -> DataError.NotFound
        HTTP_TOO_MANY_REQUESTS -> DataError.RateLimited
        in httpServerErrors -> DataError.Server(code())
        else -> DataError.Unknown
    }

    // Before IOException, which it extends: OkHttp's socket and call timeouts throw it (any
    // InterruptedIOException maps here).
    is InterruptedIOException -> DataError.Timeout

    is IOException -> DataError.Network

    else -> DataError.Unknown
}
```
Implementations: [remote data source](../classes/remote-data-source.md).

## How to test it
Expose `safeCall` through a small test subclass and use `TestAppDispatchers` + `RecordingLogger`. Read the
dispatcher with `currentCoroutineContext()[ContinuationInterceptor]` (stable API). For cancellation, compare the
exception **message**, not the instance: kotlinx.coroutines may copy exceptions to recover stack traces.
`catch (e: Exception)` is intentional here; detekt's `TooGenericExceptionCaught` is disabled in
`config/detekt/detekt.yml` for this file and `ConnectivityManagerNetworkMonitor.kt` only (Android's refusal to register a
network callback is a hidden `RuntimeException` subclass).
Test the table through `safeCall`, one case per row, and check that a `CancellationException` thrown in
`block` propagates instead of producing `Failure`, and that a JVM `Error` is thrown, not mapped. With a `RecordingLogger`, assert that a failure is logged with its
cause and that cancellation is not logged. Repositories are tested against a fake remote data source
(see [fake](../tests/fake.md), [test-repository](../tests/test-repository.md)).

## Common mistakes it prevents
- A cancelled search showing an error screen, or a stale request continuing after cancellation.
- Network calls made on the main thread.
- Exceptions leaking past the data layer, or each data source mapping them differently.
