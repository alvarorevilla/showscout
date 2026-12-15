package com.alvarorevilla.showscout.core.architecture.data.datasource

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.common.dispatchers.AppDispatchers
import com.alvarorevilla.showscout.core.testing.RecordingLogger
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import kotlin.coroutines.ContinuationInterceptor
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/** `safeCall` maps once, rethrows cancellation and logs every mapped failure. */
class BaseDataSourceTest {

    private val testDispatcher = StandardTestDispatcher()

    /** A distinct dispatcher for `io` on the same scheduler, so the test can see the switch. */
    private val ioDispatcher = StandardTestDispatcher(testDispatcher.scheduler)
    private val dispatchers = object : AppDispatchers {
        override val io: CoroutineDispatcher = ioDispatcher
        override val default: CoroutineDispatcher = testDispatcher
    }
    private val logger = RecordingLogger()
    private val dataSource = TestDataSource(dispatchers, logger)

    @Test
    fun `GIVEN a block that returns WHEN safeCall THEN Success with the value, on io`() =
        runTest(testDispatcher) {
            // Given
            var dispatcher: ContinuationInterceptor? = null

            // When
            val result = dataSource.call {
                dispatcher = currentCoroutineContext()[ContinuationInterceptor]
                VALUE
            }

            // Then
            assertEquals(Outcome.Success(VALUE), result)
            assertSame(ioDispatcher, dispatcher)
        }

    @Test
    fun `GIVEN HTTP 404 WHEN safeCall THEN NotFound`() =
        assertMapsTo(http(NOT_FOUND), DataError.NotFound)

    @Test
    fun `GIVEN HTTP 429 WHEN safeCall THEN RateLimited`() =
        assertMapsTo(http(TOO_MANY_REQUESTS), DataError.RateLimited)

    @Test
    fun `GIVEN HTTP 503 WHEN safeCall THEN Server with the code`() =
        assertMapsTo(http(SERVICE_UNAVAILABLE), DataError.Server(SERVICE_UNAVAILABLE))

    @Test
    fun `GIVEN HTTP 500 WHEN safeCall THEN Server with the code`() =
        assertMapsTo(http(FIRST_SERVER_ERROR), DataError.Server(FIRST_SERVER_ERROR))

    @Test
    fun `GIVEN HTTP 599 WHEN safeCall THEN Server with the code`() =
        assertMapsTo(http(LAST_SERVER_ERROR), DataError.Server(LAST_SERVER_ERROR))

    @Test
    fun `GIVEN HTTP 600 WHEN safeCall THEN Unknown`() =
        assertMapsTo(http(OUTSIDE_SERVER_ERRORS), DataError.Unknown)

    @Test
    fun `GIVEN another HTTP error WHEN safeCall THEN Unknown`() =
        assertMapsTo(http(BAD_REQUEST), DataError.Unknown)

    @Test
    fun `GIVEN an IOException WHEN safeCall THEN Network`() =
        assertMapsTo(IOException(), DataError.Network)

    @Test
    fun `GIVEN a socket timeout WHEN safeCall THEN Timeout, not Network`() =
        assertMapsTo(SocketTimeoutException(), DataError.Timeout)

    @Test
    fun `GIVEN a call timeout WHEN safeCall THEN Timeout`() =
        assertMapsTo(InterruptedIOException(), DataError.Timeout)

    @Test
    fun `GIVEN any other exception WHEN safeCall THEN Unknown`() =
        assertMapsTo(IllegalStateException(), DataError.Unknown)

    @Test
    fun `GIVEN a cancelled block WHEN safeCall THEN cancellation is rethrown and not logged`() =
        runTest(testDispatcher) {
            // Given
            val cancellation = CancellationException(CANCELLED)

            // When
            val thrown = assertFailsWith<CancellationException> {
                dataSource.call { throw cancellation }
            }

            // Then: same exception (coroutines may copy it to recover the stack trace, so compare
            // the message, not the instance), never mapped to a Failure and never logged.
            assertEquals(CANCELLED, thrown.message)
            assertTrue(logger.warnings.isEmpty())
        }

    @Test
    fun `GIVEN a suspended call WHEN its job is cancelled THEN no result and nothing is logged`() =
        runTest(testDispatcher) {
            // Given
            var result: Any? = null
            val job = launch { result = dataSource.call { awaitCancellation() } }
            runCurrent()

            // When
            job.cancel()
            runCurrent()

            // Then
            assertTrue(job.isCancelled)
            assertNull(result)
            assertTrue(logger.warnings.isEmpty())
        }

    @Test
    fun `GIVEN a JVM Error WHEN safeCall THEN it is thrown, not mapped and not logged`() =
        runTest(testDispatcher) {
            // Given
            val error = AssertionError(BROKEN)

            // When
            val thrown = assertFailsWith<AssertionError> { dataSource.call { throw error } }

            // Then: a bug must crash, never read as a network or unknown failure
            assertEquals(BROKEN, thrown.message)
            assertTrue(logger.warnings.isEmpty())
        }

    @Test
    fun `GIVEN a failing block WHEN safeCall THEN the original exception is logged`() =
        runTest(testDispatcher) {
            // Given
            val cause = IOException()

            // When
            dataSource.call { throw cause }

            // Then
            assertSame(cause, logger.warnings.single().throwable)
        }

    private fun assertMapsTo(exception: Exception, expected: DataError) = runTest(testDispatcher) {
        // When
        val result = dataSource.call { throw exception }

        // Then
        assertEquals(Outcome.Failure(expected), result)
    }

    private fun http(code: Int) =
        HttpException(Response.error<Unit>(code, EMPTY_BODY.toResponseBody()))

    /** Exposes the protected `safeCall` to the test. */
    private class TestDataSource(dispatchers: AppDispatchers, logger: RecordingLogger) :
        BaseDataSource(dispatchers, logger) {
        suspend fun call(block: suspend () -> Int) = safeCall(block)
    }

    private companion object {
        const val VALUE = 42
        const val NOT_FOUND = 404
        const val TOO_MANY_REQUESTS = 429
        const val SERVICE_UNAVAILABLE = 503
        const val FIRST_SERVER_ERROR = 500
        const val LAST_SERVER_ERROR = 599
        const val OUTSIDE_SERVER_ERRORS = 600
        const val BAD_REQUEST = 400
        const val EMPTY_BODY = "{}"
        const val CANCELLED = "superseded by a newer query"
        const val BROKEN = "broken invariant"
    }
}
