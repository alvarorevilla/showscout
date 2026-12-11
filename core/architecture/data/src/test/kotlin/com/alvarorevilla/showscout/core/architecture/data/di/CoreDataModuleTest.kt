package com.alvarorevilla.showscout.core.architecture.data.di

import com.alvarorevilla.showscout.core.architecture.data.cache.ElapsedRealtimeTimeSource
import kotlin.test.assertSame
import org.junit.Test

/** The cache clock the app gets is the one that counts deep sleep. */
class CoreDataModuleTest {

    @Test
    fun `GIVEN the core data module WHEN it provides the clock THEN the elapsed-realtime one`() {
        // When
        val clock = CoreDataModule.provideTimeSource()

        // Then
        assertSame(ElapsedRealtimeTimeSource, clock)
    }
}
