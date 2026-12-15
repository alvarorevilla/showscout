package com.alvarorevilla.showscout.core.ui.error

import androidx.annotation.StringRes
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.ui.R

/**
 * Render model of an error: a message resource plus the recovery the UI must offer. Message and
 * recovery travel together so no screen offers a Retry that can never succeed. `@StringRes`, not
 * `String`: reducers stay free of `Context` and of resolved text. Built only by [toErrorUi]
 * (internal constructor and copy), so no screen pairs a message with another recovery.
 */
@ConsistentCopyVisibility
public data class ErrorUi internal constructor(
    @StringRes val messageRes: Int,
    val recovery: Recovery
)

/**
 * The single `DataError` → UI mapping. Exhaustive on purpose: a new error does not compile until
 * mapped. `RetryWhenOnline` renders [DataError.isConnectivity], the rule the ViewModels retry by;
 * it is not decided here.
 */
public fun DataError.toErrorUi(): ErrorUi = when (this) {
    DataError.Network -> ErrorUi(R.string.error_network, Recovery.RetryWhenOnline)
    DataError.RateLimited -> ErrorUi(R.string.error_rate_limited, Recovery.Retry)
    DataError.Timeout -> ErrorUi(R.string.error_server, Recovery.Retry)
    is DataError.Server -> ErrorUi(R.string.error_server, Recovery.Retry)
    DataError.NotFound -> ErrorUi(R.string.error_not_found, Recovery.GoBack)
    DataError.Unknown -> ErrorUi(R.string.error_unknown, Recovery.Retry)
}
