package com.alvarorevilla.showscout.core.architecture.domain.error

/**
 * Reason an operation failed, expressed in terms the UI can act on.
 *
 * Closed on purpose: every consumer handles every case with an exhaustive `when`.
 * Produced only by `BaseDataSource.safeCall`; turned into UI only by `toErrorUi()` in `:core:ui`.
 */
public sealed interface DataError {
    /**
     * Whether a reconnection can fix it, so the app retries by itself when back online: only
     * [Network]. The rule lives on the error, so the ViewModels decide from the error they hold.
     * *Rejected:* reading it back from the UI model's recovery, which made a render model the
     * source of a behavior.
     */
    public val isConnectivity: Boolean get() = this == Network

    /**
     * No connectivity or the connection failed (any other `IOException`). Retry when back online.
     */
    public data object Network : DataError

    /**
     * Connected, but the answer did not arrive in time (a socket or call timeout). Not [Network]:
     * the phone is online, so waiting for a reconnection would never retry.
     */
    public data object Timeout : DataError

    /** HTTP 429: the remote API is throttling requests. Retrying later is expected to succeed. */
    public data object RateLimited : DataError

    /** HTTP 5xx. [code] is kept for diagnostics and tests; the UI shows one server message. */
    public data class Server(val code: Int) : DataError

    /** HTTP 404: the resource does not exist (e.g. a removed show). Retrying cannot succeed. */
    public data object NotFound : DataError

    /** Anything not classified above (other HTTP codes, parsing errors). Never dropped silently. */
    public data object Unknown : DataError
}
