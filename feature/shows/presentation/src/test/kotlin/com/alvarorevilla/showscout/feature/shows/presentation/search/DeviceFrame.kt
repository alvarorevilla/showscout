package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.ComposeTestRule
import kotlin.concurrent.thread

/**
 * The next frame in the worst order a device can produce after a write to the field: the frame
 * sees the write (pending snapshot changes applied first, as Android's `GlobalSnapshotManager`
 * does), but the ViewModel follows it only after the frame is drawn. The apply is sent from
 * another thread, so the ViewModel's `snapshotFlow` resumes as a posted main-thread task and the
 * frame runs first. The screen must still never draw another text's content in that frame.
 *
 * *Rejected:* sending the apply on the test thread: the ViewModel then resumes in place
 * (`Dispatchers.Main.immediate`) and catches up before the frame, so the test passes without the
 * screen's guard.
 */
internal fun ComposeTestRule.nextDeviceFrame() {
    thread { Snapshot.sendApplyNotifications() }.join()
    mainClock.advanceTimeByFrame()
}
