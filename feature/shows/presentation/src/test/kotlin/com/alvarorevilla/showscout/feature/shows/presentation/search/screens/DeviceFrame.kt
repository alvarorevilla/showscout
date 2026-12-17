package com.alvarorevilla.showscout.feature.shows.presentation.search.screens

import android.os.Looper
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.ComposeTestRule
import java.time.Duration
import kotlin.concurrent.thread
import org.robolectric.Shadows.shadowOf

/** Past the debounce, the request and the loading delay. */
private const val SETTLE_MS = 2_000L

/** Frames, then the ViewModel's delays, then the frames that draw their result. */
private const val SETTLE_ROUNDS = 3

/**
 * The next frame sees the write, but the ViewModel follows it only after the frame: the apply is
 * sent from another thread, so its `snapshotFlow` resumes as a posted main-thread task. See
 * decision "Frame-order test".
 */
internal fun ComposeTestRule.nextDeviceFrame() {
    thread { Snapshot.sendApplyNotifications() }.join()
    mainClock.advanceTimeByFrame()
}

/** Advances both clocks until all is drawn: the ViewModel's delays run on the main looper. */
internal fun ComposeTestRule.settle() = repeat(SETTLE_ROUNDS) {
    mainClock.advanceTimeBy(SETTLE_MS)
    shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(SETTLE_MS))
}
