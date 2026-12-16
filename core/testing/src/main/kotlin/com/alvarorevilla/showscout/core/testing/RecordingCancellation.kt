package com.alvarorevilla.showscout.core.testing

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive

/**
 * Runs [block] and calls [onCanceled] only when its coroutine was canceled; a `finally` sees the
 * cancellation without catching it, so it always reaches the caller.
 */
suspend fun <T> recordingCancellation(onCanceled: () -> Unit, block: suspend () -> T): T {
    var returned = false
    try {
        return block().also { returned = true }
    } finally {
        if (!returned && !currentCoroutineContext().isActive) onCanceled()
    }
}
