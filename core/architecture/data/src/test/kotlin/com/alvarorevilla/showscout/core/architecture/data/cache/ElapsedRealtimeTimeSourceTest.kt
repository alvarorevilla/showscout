package com.alvarorevilla.showscout.core.architecture.data.cache

import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.shadows.ShadowSystemClock

/** The cache clock counts deep sleep (Robolectric's `SystemClock` stands in for the device). */
@RunWith(AndroidJUnit4::class)
class ElapsedRealtimeTimeSourceTest {

    @Test
    fun `GIVEN a mark WHEN the elapsed-realtime clock advances THEN the mark sees that time`() {
        // Given
        val mark = ElapsedRealtimeTimeSource.markNow()

        // When: six minutes pass, as during deep sleep
        ShadowSystemClock.advanceBy(Duration.ofMinutes(SLEEP_MINUTES))

        // Then: exactly that time
        assertEquals(SLEEP_MINUTES.minutes, mark.elapsedNow())
    }

    private companion object {
        const val SLEEP_MINUTES = 6L
    }
}
