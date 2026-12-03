package com.alvarorevilla.showscout.core.testing

import java.io.IOException
import kotlin.test.assertEquals
import org.junit.Test

/** Spec A4: warnings are recorded in order, with their messages and causes. */
class RecordingLoggerTest {

    @Test
    fun `GIVEN a logger WHEN two warnings are logged THEN both are recorded in order with their causes`() {
        // Given
        val logger = RecordingLogger()
        val cause = IOException()

        // When
        logger.warn(TAG, FIRST_MESSAGE, cause)
        logger.warn(TAG, SECOND_MESSAGE)

        // Then
        assertEquals(
            listOf(
                RecordingLogger.Warning(TAG, FIRST_MESSAGE, cause),
                RecordingLogger.Warning(TAG, SECOND_MESSAGE, null)
            ),
            logger.warnings
        )
    }

    private companion object {
        const val TAG = "Test"
        const val FIRST_MESSAGE = "First failure"
        const val SECOND_MESSAGE = "Second failure"
    }
}
