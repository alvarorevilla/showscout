package com.alvarorevilla.showscout.core.common.network

/**
 * What a screen's visible content means for the automatic retry ([retryWhenOnline]). Three states,
 * because a reconnection must tell an error to retry now from a load whose outcome is still to
 * come: only that outcome may use the reconnection's retry. *Rejected:* a `Boolean` "waits for the
 * network", which could not see a load in flight, so the retry was kept until any later error used
 * it, also one that happened minutes later while online.
 */
public sealed interface ContentStatus {
    /** A connectivity error is on screen: a reconnection can fix it. */
    public data object WaitingForNetwork : ContentStatus

    /**
     * A load is in flight: its outcome is still to come.
     *
     * @property load which load, compared with `equals` (so it needs a stable one): a
     *   reconnection's retry follows the load in flight then and ends when another one starts (a
     *   new search typed before the answer). Search uses the query, so a reload of the same text
     *   keeps it. *Rejected:* a load without identity, whose retry was used by whichever
     *   load ended next, also one started after the reconnection while online.
     */
    public data class Loading(val load: Any) : ContentStatus

    /** Anything else: results, another error, a hint. Nothing a reconnection can fix. */
    public data object Settled : ContentStatus
}
