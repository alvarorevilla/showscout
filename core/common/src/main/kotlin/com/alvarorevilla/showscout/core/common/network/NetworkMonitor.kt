package com.alvarorevilla.showscout.core.common.network

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.withIndex

/** Device connectivity, as in Now in Android; implemented in `:core:network`. */
interface NetworkMonitor {
    /** Whether the connection is validated: the current state first, then only changes. */
    val isOnline: Flow<Boolean>
}

/**
 * At most one [retry] per reconnection: for content waiting for the network, or the outcome of the
 * load in flight across it. [isReturning] retries only an error already on screen and keeps
 * nothing. See decision "Back-online retry".
 */
suspend fun NetworkMonitor.retryWhenOnline(
    isReturning: Boolean,
    content: Flow<ContentStatus>,
    retry: () -> Unit
) {
    var seenIndex = NOT_SEEN
    // The load in flight at the last reconnection: its outcome may still use the retry.
    var retryForLoad: ContentStatus.Loading? = null
    combine(isOnline.withIndex(), content) { connection, status -> connection to status }
        .collect { (connection, status) ->
            val (index, online) = connection
            if (index != seenIndex) {
                seenIndex = index
                retryForLoad = null
                if (online && (index > 0 || isReturning)) {
                    if (status == ContentStatus.WaitingForNetwork) retry()
                    // Not on a return: that load started online; an online error is never retried.
                    if (index > 0) retryForLoad = status as? ContentStatus.Loading
                }
            } else if (retryForLoad != null && status != retryForLoad) {
                retryForLoad = null
                if (status == ContentStatus.WaitingForNetwork) retry()
            }
        }
}

private const val NOT_SEEN = -1
