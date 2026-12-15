package com.alvarorevilla.showscout.feature.shows.domain.model

import com.alvarorevilla.showscout.feature.shows.testing.aShow
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

/** Whether a show is still airing is decided from its typed status, never from a string. */
class ShowTest {

    @Test
    fun `GIVEN a running show WHEN asked whether it runs THEN true`() {
        // When
        val running = aShow(status = ShowStatus.Running).isRunning

        // Then
        assertTrue(running)
    }

    @Test
    fun `GIVEN any other status or none WHEN asked whether it runs THEN false`() {
        // Given: an unknown status spelled like the running one in another case is not running
        val statuses = listOf(
            ShowStatus.Ended,
            ShowStatus.ToBeDetermined,
            ShowStatus.InDevelopment,
            ShowStatus.Other(RUNNING_LOWERCASE),
            null
        )

        // When
        val running = statuses.map { status -> aShow(status = status).isRunning }

        // Then
        assertEquals(List(statuses.size) { false }, running)
    }

    private companion object {
        const val RUNNING_LOWERCASE = "running"
    }
}
