package com.alvarorevilla.showscout.core.architecture.domain.error

/**
 * Reason an operation failed, expressed in terms the UI can act on.
 *
 * Closed on purpose: every consumer handles every case with an exhaustive `when`.
 * Produced only by `BaseDataSource.safeCall`; turned into UI only by `toErrorUi()` in `:core:ui`.
 */
sealed interface DataError {
    /** No connectivity or the connection failed (any `IOException`). Retry when back online. */
    data object Network : DataError

    /** HTTP 429: the remote API is throttling requests. Retrying later is expected to succeed. */
    data object RateLimited : DataError

    /** HTTP 5xx. [code] is kept for diagnostics and tests; the UI shows one server message. */
    data class Server(val code: Int) : DataError

    /** HTTP 404: the resource does not exist (e.g. a removed show). Retrying cannot succeed. */
    data object NotFound : DataError

    /** Anything not classified above (other HTTP codes, parsing errors). Never dropped silently. */
    data object Unknown : DataError
}
