package com.alvarorevilla.showscout.log

import kotlin.test.assertIs
import kotlin.test.assertSame
import org.junit.Test

/** The build type picks the logger: Logcat in debug, nothing in release. */
class LoggerModuleTest {

    @Test
    fun `GIVEN a debug build WHEN choosing the logger THEN Logcat`() {
        // When
        val logger = loggerFor(isDebug = true)

        // Then
        assertIs<LogcatLogger>(logger)
    }

    @Test
    fun `GIVEN a release build WHEN choosing the logger THEN none`() {
        // When
        val logger = loggerFor(isDebug = false)

        // Then
        assertSame(NoOpLogger, logger)
    }
}
