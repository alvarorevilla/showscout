package com.alvarorevilla.showscout.core.testing

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive

/**
 * Runs [block] and calls [onCancelled] only when it ends because its coroutine was cancelled: it
 * did not return and the coroutine is no longer active. Any other failure is not recorded. A
 * `finally` sees the cancellation without catching it, so it always reaches the caller. One helper
 * for every fake and test that counts cancellations. *Rejected:* catching `CancellationException`,
 * recording and rethrowing (detekt `SuspendFunSwallowedCancellation` requires the rethrow first,
 * and production code must never learn the shape); recording every exit that did not return (a
 * failure would count as a cancellation).
 */
public suspend fun <T> recordingCancellation(onCancelled: () -> Unit, block: suspend () -> T): T {
    var returned = false
    try {
        return block().also { returned = true }
    } finally {
        if (!returned && !currentCoroutineContext().isActive) onCancelled()
    }
}
