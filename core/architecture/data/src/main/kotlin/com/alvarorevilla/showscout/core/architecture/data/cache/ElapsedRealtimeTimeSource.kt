package com.alvarorevilla.showscout.core.architecture.data.cache

import android.os.SystemClock
import kotlin.time.AbstractLongTimeSource
import kotlin.time.DurationUnit

/**
 * The clock of the cache TTLs: `SystemClock.elapsedRealtimeNanos()`, monotonic and counting deep
 * sleep, so an entry expires while the phone sleeps. `TimeSource.Monotonic` (`System.nanoTime`)
 * stops in deep sleep on Android; the wall clock can be changed by the user.
 */
internal object ElapsedRealtimeTimeSource : AbstractLongTimeSource(DurationUnit.NANOSECONDS) {
    override fun read(): Long = SystemClock.elapsedRealtimeNanos()
}
