package com.alvarorevilla.showscout.core.ui.error

/** How the user gets out of an error state. */
public enum class Recovery {
    /** Show a Retry button. */
    Retry,

    /**
     * Show a Retry button and also retry automatically when the device is back online; the screen
     * says so only while it is offline.
     */
    RetryWhenOnline,

    /** Retrying cannot help (the show no longer exists): offer Back instead. */
    GoBack
}
