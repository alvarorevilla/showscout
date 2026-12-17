package com.alvarorevilla.showscout.core.common.network

import kotlinx.coroutines.flow.Flow

/** Device connectivity, as in Now in Android; implemented in `:core:network`. */
interface NetworkMonitor {
    /** Whether the connection is validated: the current state first, then only changes. */
    val isOnline: Flow<Boolean>
}
