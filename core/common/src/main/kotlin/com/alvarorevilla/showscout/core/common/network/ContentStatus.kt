package com.alvarorevilla.showscout.core.common.network

/**
 * What a screen's visible content means for the automatic retry ([retryWhenOnline]): three states,
 * so a reconnection tells an error to retry now from a load whose outcome is still to come. See
 * decision "Back-online retry".
 */
sealed interface ContentStatus {
    /** A connectivity error is on screen: a reconnection can fix it. */
    data object WaitingForNetwork : ContentStatus

    /**
     * A load is in flight: its outcome is still to come.
     *
     * @property load which load, compared with `equals` (so it needs a stable one): a
     *   reconnection's retry follows the load in flight then and ends when another one starts (a
     *   new search typed before the answer). Search uses the query, so a reload of the same text
     *   keeps it.
     */
    data class Loading(val load: Any) : ContentStatus

    /** Anything else: results, another error, a hint. Nothing a reconnection can fix. */
    data object Settled : ContentStatus
}
