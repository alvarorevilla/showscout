package com.alvarorevilla.showscout.core.ui.error

/** How the user gets out of an error. */
enum class Recovery {
    Retry,

    /** Retry, and also automatically when back online. */
    RetryWhenOnline,

    /** Back, as retrying cannot help. */
    GoBack
}
