package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.ComposeTestRule
import kotlin.concurrent.thread

/**
 * The next frame sees the write, but the ViewModel follows it only after the frame: the apply is
 * sent from another thread, so its `snapshotFlow` resumes as a posted main-thread task. See
 * decision "Frame-order test".
 */
internal fun ComposeTestRule.nextDeviceFrame() {
    thread { Snapshot.sendApplyNotifications() }.join()
    mainClock.advanceTimeByFrame()
}
