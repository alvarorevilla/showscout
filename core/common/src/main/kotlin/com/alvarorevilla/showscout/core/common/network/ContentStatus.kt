package com.alvarorevilla.showscout.core.common.network

/**
 * What a screen's visible content means for the automatic retry ([retryWhenOnline]). Three states,
 * because a reconnection must tell an error to retry now from a load whose outcome is still to
 * come: only that outcome may use the reconnection's retry. *Rejected:* a `Boolean` "waits for the
 * network", which could not see a load in flight, so the retry was kept until any later error used
 * it, also one that happened minutes later while online.
 */
enum class ContentStatus {
    /** A connectivity error is on screen: a reconnection can fix it. */
    WaitingForNetwork,

    /** A load is in flight: its outcome is still to come. */
    Loading,

    /** Anything else: results, another error, a hint. Nothing a reconnection can fix. */
    Settled
}
