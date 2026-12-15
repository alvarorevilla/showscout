package com.alvarorevilla.showscout.core.designsystem.testing

import androidx.compose.ui.platform.UriHandler

private const val NO_ACTIVITY = "No activity found to handle the link"

/** Behaves like Android when no app on the device can open the link. */
public object FailingUriHandler : UriHandler {
    override fun openUri(uri: String): Nothing = throw IllegalArgumentException(NO_ACTIVITY)
}
