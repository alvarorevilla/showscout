package com.alvarorevilla.showscout.core.architecture.domain.result

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import kotlin.test.assertEquals
import kotlin.test.fail
import org.junit.Test

/** Spec A1–A2: `fold` of [Outcome] (`map` and `getOrNull` were removed in #57, with their scenarios). */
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

    private companion object {
        const val VALUE = 21
        const val FACTOR = 2
        const val UNEXPECTED_BRANCH = "This branch must not run"
    }
}
