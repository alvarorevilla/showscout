package com.alvarorevilla.showscout.core.architecture.data.cache

import android.os.SystemClock
import kotlin.time.AbstractLongTimeSource
import kotlin.time.DurationUnit

/** The cache clock: it counts deep sleep and ignores the wall clock. See decision "Cache clock". */
internal object ElapsedRealtimeTimeSource : AbstractLongTimeSource(DurationUnit.NANOSECONDS) {
    override fun read(): Long = SystemClock.elapsedRealtimeNanos()
}
