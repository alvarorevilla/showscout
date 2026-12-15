package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.ComposeTestRule
import kotlin.concurrent.thread

/**
 * The next frame in the worst order a device can produce after a write to the field: the frame
 * sees the write (its pending snapshot changes are applied first, as Android's
 * `GlobalSnapshotManager` does before recomposing), but the ViewModel follows it only after the
 * frame is drawn.
 *
 * The apply is sent from another thread, so the ViewModel's `snapshotFlow` resumes as a posted
 * main-thread task (as a main dispatch does whenever it cannot run in place) instead of inside the
 * call; the frame then runs before the main looper does. The screen must still never draw another
 * text's content in that frame.
 *
 * *Rejected:* sending the apply on the test thread, right after the write or before the frame:
 * the ViewModel then resumes in place (`Dispatchers.Main.immediate`) and catches up before the
 * frame, so the frame under test can never show a stale content and the test passes without the
 * screen's guard; and sending no apply, which leaves the composition a frame behind the field's own
 * layout (the test framework applies only after recomposing, and its `GlobalSnapshotManager` does
 * not survive the first Robolectric test of a JVM), something a device never draws.
 */
internal fun ComposeTestRule.nextDeviceFrame() {
    thread { Snapshot.sendApplyNotifications() }.join()
    mainClock.advanceTimeByFrame()
}
