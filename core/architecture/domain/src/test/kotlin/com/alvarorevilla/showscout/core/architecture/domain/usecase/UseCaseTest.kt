package com.alvarorevilla.showscout.core.architecture.domain.usecase

import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** A use case without input is called with no argument. */
class UseCaseTest {

    /** Records the input it was run with. */
    private class RecordingUseCase : UseCase<Unit, Int> {
        val inputs = mutableListOf<Unit>()

        override suspend fun invoke(params: Unit): Int {
            inputs += params
            return RESULT
        }
    }

    @Test
    fun `GIVEN a use case without input WHEN invoked with no argument THEN it runs once`() =
        runTest {
            // Given
            val useCase = RecordingUseCase()

            // When
            useCase()

            // Then
            assertEquals(listOf(Unit), useCase.inputs)
        }

    @Test
    fun `GIVEN a use case without input WHEN invoked with no argument THEN its result`() = runTest {
        // When
        val result = RecordingUseCase()()

        // Then
        assertEquals(RESULT, result)
    }

    private companion object {
        const val RESULT = 42
    }
}
