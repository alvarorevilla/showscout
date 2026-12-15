package com.alvarorevilla.showscout.core.designsystem.testing

import androidx.compose.ui.platform.UriHandler

/** Records the URLs it is asked to open. */
public class RecordingUriHandler : UriHandler {
    private val openedUris = mutableListOf<String>()

    /** The URLs opened so far, in order. */
    public val opened: List<String> get() = openedUris.toList()

    override fun openUri(uri: String) {
        openedUris += uri
    }
}
