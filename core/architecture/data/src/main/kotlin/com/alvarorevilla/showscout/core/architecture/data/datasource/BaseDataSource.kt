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
private const val REMOTE_CALL_FAILED = "Remote call failed: "
private const val HTTP_NOT_FOUND = 404
private const val HTTP_TOO_MANY_REQUESTS = 429
private const val HTTP_SERVER_ERROR_MIN = 500
private const val HTTP_SERVER_ERROR_MAX = 599
private val httpServerErrors = HTTP_SERVER_ERROR_MIN..HTTP_SERVER_ERROR_MAX

/** Base for remote data sources: [safeCall] turns every failure but cancellation into a value. */
abstract class BaseDataSource(
    private val dispatchers: AppDispatchers,
    protected val logger: Logger
) {

    /** Runs [block] on [AppDispatchers.io]; a cancellation is rethrown, a JVM `Error` crashes. */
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

private fun Throwable.toDataError(): DataError = when (this) {
    is HttpException -> when (code()) {
        HTTP_NOT_FOUND -> DataError.NotFound
        HTTP_TOO_MANY_REQUESTS -> DataError.RateLimited
        in httpServerErrors -> DataError.Server(code())
        else -> DataError.Unknown
    }

    // Before IOException, which it extends: OkHttp's timeouts throw it.
    is InterruptedIOException -> DataError.Timeout

    is IOException -> DataError.Network

    else -> DataError.Unknown
}
