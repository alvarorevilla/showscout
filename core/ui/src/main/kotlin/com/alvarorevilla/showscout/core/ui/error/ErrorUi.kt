package com.alvarorevilla.showscout.core.ui.error

import androidx.annotation.StringRes
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.ui.R

/** An error's message and recovery, built together only by [toErrorUi]. */
@ConsistentCopyVisibility
data class ErrorUi internal constructor(@StringRes val messageRes: Int, val recovery: Recovery)

fun DataError.toErrorUi(): ErrorUi = when (this) {
    DataError.Network -> ErrorUi(R.string.error_network, Recovery.RetryWhenOnline)
    DataError.RateLimited -> ErrorUi(R.string.error_rate_limited, Recovery.Retry)
    DataError.Timeout -> ErrorUi(R.string.error_server, Recovery.Retry)
    is DataError.Server -> ErrorUi(R.string.error_server, Recovery.Retry)
    DataError.NotFound -> ErrorUi(R.string.error_not_found, Recovery.GoBack)
    DataError.Unknown -> ErrorUi(R.string.error_unknown, Recovery.Retry)
}
