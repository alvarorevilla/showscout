package com.alvarorevilla.showscout.core.architecture.domain.result

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.fail
import org.junit.Test

/** Spec A1–A5: `fold`, `map` and `getOrNull` of [Outcome]. */
class OutcomeTest {

    @Test
    fun `GIVEN a Success WHEN fold THEN only onSuccess runs with the value`() {
        // Given
        val outcome: Outcome<Int, DataError> = Outcome.Success(VALUE)

        // When
        val result = outcome.fold(onSuccess = {
            it * FACTOR
        }, onFailure = { fail(UNEXPECTED_BRANCH) })

        // Then
        assertEquals(VALUE * FACTOR, result)
    }

    @Test
    fun `GIVEN a Failure WHEN fold THEN only onFailure runs with the error`() {
        // Given
        val outcome: Outcome<Int, DataError> = Outcome.Failure(DataError.Network)

        // When
        val result = outcome.fold(onSuccess = { fail(UNEXPECTED_BRANCH) }, onFailure = { it })

        // Then
        assertEquals(DataError.Network, result)
    }

    @Test
    fun `GIVEN a Success WHEN map THEN the value is transformed`() {
        // Given
        val outcome: Outcome<Int, DataError> = Outcome.Success(VALUE)

        // When
        val result = outcome.map { it * FACTOR }

        // Then
        assertEquals(Outcome.Success(VALUE * FACTOR), result)
    }

    @Test
    fun `GIVEN a Failure WHEN map THEN the same failure is returned and transform never runs`() {
        // Given
        val outcome: Outcome<Int, DataError> = Outcome.Failure(DataError.Server(SERVER_ERROR_CODE))

        // When
        val result = outcome.map<Int, DataError, Int> { fail(UNEXPECTED_BRANCH) }

        // Then
        assertSame(outcome, result)
    }

    @Test
    fun `GIVEN a Success WHEN getOrNull THEN the value`() {
        // Given
        val outcome: Outcome<Int, DataError> = Outcome.Success(VALUE)

        // When
        val result = outcome.getOrNull()

        // Then
        assertEquals(VALUE, result)
    }

    @Test
    fun `GIVEN a Failure WHEN getOrNull THEN null`() {
        // Given
        val outcome: Outcome<Int, DataError> = Outcome.Failure(DataError.Unknown)

        // When
        val result = outcome.getOrNull()

        // Then
        assertNull(result)
    }

    private companion object {
        const val VALUE = 21
        const val FACTOR = 2
        const val SERVER_ERROR_CODE = 503
        const val UNEXPECTED_BRANCH = "This branch must not run"
    }
}
