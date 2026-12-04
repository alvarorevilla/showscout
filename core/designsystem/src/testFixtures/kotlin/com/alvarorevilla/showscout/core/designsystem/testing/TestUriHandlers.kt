package com.alvarorevilla.showscout.core.designsystem.testing

import androidx.compose.ui.platform.UriHandler

private const val NO_ACTIVITY = "No activity found to handle the link"

/** Records the URLs it is asked to open. */
class RecordingUriHandler : UriHandler {
    val opened = mutableListOf<String>()

    override fun openUri(uri: String) {
        opened += uri
    }
}

/** Behaves like Android when no app on the device can open the link. */
object FailingUriHandler : UriHandler {
    override fun openUri(uri: String) = throw IllegalArgumentException(NO_ACTIVITY)
}
