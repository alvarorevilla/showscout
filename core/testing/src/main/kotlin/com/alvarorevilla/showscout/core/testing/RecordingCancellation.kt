package com.alvarorevilla.showscout.core.testing

/**
 * Runs [block] and calls [onCancelled] when it ends without returning: for the blocks the fakes
 * and tests wait on (`delay`, `await`, a repository call) only cancellation does that. A `finally`
 * sees the cancellation without catching it, so it always reaches the caller. One helper for
 * every fake and test that counts cancellations. *Rejected:* catching `CancellationException`,
 * recording and rethrowing (detekt `SuspendFunSwallowedCancellation` requires the rethrow first,
 * and production code must never learn the shape).
 */
public suspend fun <T> recordingCancellation(onCancelled: () -> Unit, block: suspend () -> T): T {
    var returned = false
    try {
        return block().also { returned = true }
    } finally {
        if (!returned) onCancelled()
    }
}
