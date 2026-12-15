package com.alvarorevilla.showscout.core.architecture.data.datasource

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.common.dispatchers.AppDispatchers
import com.alvarorevilla.showscout.core.common.log.Logger
import java.io.IOException
import java.io.InterruptedIOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import retrofit2.HttpException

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
