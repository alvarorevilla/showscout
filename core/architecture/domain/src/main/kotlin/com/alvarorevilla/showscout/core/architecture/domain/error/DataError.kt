package com.alvarorevilla.showscout.core.architecture.domain.error

/** Why an operation failed, built only by `BaseDataSource.safeCall`; drawn by `toErrorUi()`. */
sealed interface DataError {
    /** Whether a reconnection can fix it, so it is retried when back online. */
    val isConnectivity: Boolean get() = this == Network

    /** No connection, or it failed (any `IOException` but a timeout). */
    data object Network : DataError

    /** Online, but the answer came too late: no reconnection will retry it. */
    data object Timeout : DataError

    /** HTTP 429. */
    data object RateLimited : DataError

    /** HTTP 5xx; the UI shows one message for every [code]. */
    data class Server(val code: Int) : DataError

    /** HTTP 404: retrying cannot succeed. */
    data object NotFound : DataError

    /** Any other failure (other HTTP codes, parsing). */
    data object Unknown : DataError
}
