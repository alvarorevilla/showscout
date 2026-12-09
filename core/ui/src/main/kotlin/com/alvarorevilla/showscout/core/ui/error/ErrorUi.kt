package com.alvarorevilla.showscout.core.ui.error

import androidx.annotation.StringRes
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.ui.R

/** How the user gets out of an error state. */
enum class Recovery {
    /** Show a Retry button. */
    Retry,

    /** Show a Retry button and also retry automatically when the device is back online. */
    RetryWhenOnline,

    /** Retrying cannot help (the show no longer exists): offer Back instead. */
    GoBack
}

/**
 * Render model of an error: a localized message plus the recovery the UI must offer. Message and
 * recovery travel together so no screen offers a Retry that can never succeed. `@StringRes`, not
 * `String`: reducers stay free of `Context` and the text follows the current locale.
 */
data class ErrorUi(@StringRes val messageRes: Int, val recovery: Recovery) {
    /** The one retry-when-online rule: both ViewModels retry by it, and ScoutError shows the offline icon. */
    val retriesWhenOnline: Boolean get() = recovery == Recovery.RetryWhenOnline
}

/** The single `DataError` → UI mapping. Exhaustive on purpose: a new error does not compile until mapped. */
fun DataError.toErrorUi(): ErrorUi = when (this) {
    DataError.Network -> ErrorUi(R.string.error_network, Recovery.RetryWhenOnline)
    DataError.RateLimited -> ErrorUi(R.string.error_rate_limited, Recovery.Retry)
    is DataError.Server -> ErrorUi(R.string.error_server, Recovery.Retry)
    DataError.NotFound -> ErrorUi(R.string.error_not_found, Recovery.GoBack)
    DataError.Unknown -> ErrorUi(R.string.error_unknown, Recovery.Retry)
}
