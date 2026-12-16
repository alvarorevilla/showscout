package com.alvarorevilla.showscout.core.designsystem.testing

import androidx.compose.ui.platform.UriHandler

class RecordingUriHandler : UriHandler {
    private val openedUris = mutableListOf<String>()

    val opened: List<String> get() = openedUris.toList()

    override fun openUri(uri: String) {
        openedUris += uri
    }
}
