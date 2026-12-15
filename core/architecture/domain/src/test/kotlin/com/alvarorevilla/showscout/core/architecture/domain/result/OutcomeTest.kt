package com.alvarorevilla.showscout.core.architecture.domain.result

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.fail
import org.junit.Test

/** The combinators of [Outcome]: `fold`, `map` and `onSuccess`. */
class OutcomeTest {

    @Test
    fun `GIVEN a Success WHEN fold THEN only onSuccess runs with the value`() {
        // Given
        val outcome: Outcome<Int, DataError> = Outcome.Success(VALUE)

        // When
        val result = outcome.fold(
            onSuccess = { it * FACTOR },
            onFailure = { fail(UNEXPECTED_BRANCH) }
        )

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
    fun `GIVEN a Success WHEN mapped THEN a Success of the transformed value`() {
        // Given
        val outcome: Outcome<Int, DataError> = Outcome.Success(VALUE)

        // When
        val mapped = outcome.map { it * FACTOR }

        // Then
        assertEquals(Outcome.Success(VALUE * FACTOR), mapped)
    }

    @Test
    fun `GIVEN a Failure WHEN mapped THEN the same failure, the transform never runs`() {
        // Given
        val outcome: Outcome<Int, DataError> = Outcome.Failure(DataError.Network)

        // When
        val mapped = outcome.map<Int, DataError, Int> { fail(UNEXPECTED_BRANCH) }

        // Then
        assertEquals(Outcome.Failure(DataError.Network), mapped)
    }

    @Test
    fun `GIVEN a Success WHEN onSuccess THEN the action gets the value and the outcome is kept`() {
        // Given
        val outcome: Outcome<Int, DataError> = Outcome.Success(VALUE)
        val seen = mutableListOf<Int>()

        // When
        val returned = outcome.onSuccess { seen += it }

        // Then
        assertEquals(listOf(VALUE), seen)
        assertSame(outcome, returned)
    }

    @Test
    fun `GIVEN a Failure WHEN onSuccess THEN the action never runs and the outcome is kept`() {
        // Given
        val outcome: Outcome<Int, DataError> = Outcome.Failure(DataError.Network)

        // When
        val returned = outcome.onSuccess { fail(UNEXPECTED_BRANCH) }

        // Then
        assertSame(outcome, returned)
    }

    private companion object {
        const val VALUE = 21
        const val FACTOR = 2
        const val UNEXPECTED_BRANCH = "This branch must not run"
    }
}
