package com.alvarorevilla.showscout.core.architecture.data.cache

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.architecture.data.di.CoreDataModule
import java.time.Duration
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.shadows.ShadowSystemClock

/**
 * Spec #81 A1: the cache clock counts deep sleep. Robolectric's `SystemClock` stands in for the
 * device: advancing it is what the elapsed-realtime clock does while the phone sleeps.
 */
@RunWith(AndroidJUnit4::class)
class ElapsedRealtimeTimeSourceTest {

    @Test
    fun `GIVEN the core data module WHEN it provides the clock THEN it is the elapsed-realtime one`() {
        assertSame(ElapsedRealtimeTimeSource, CoreDataModule.provideTimeSource())
    }

    @Test
    fun `GIVEN a mark WHEN the elapsed-realtime clock advances THEN the mark sees that time`() {
        // Given
        val mark = ElapsedRealtimeTimeSource.markNow()

        // When: six minutes pass, as during deep sleep
        ShadowSystemClock.advanceBy(Duration.ofMinutes(SLEEP_MINUTES))

        // Then
        assertTrue(mark.elapsedNow() >= SLEEP_MINUTES.minutes)
    }

    private companion object {
        const val SLEEP_MINUTES = 6L
    }
}
