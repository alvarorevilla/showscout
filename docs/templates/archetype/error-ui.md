# Archetype — ErrorUi

`:core:ui` · pkg `core.ui.error`

## Purpose
Turns a `DataError` into what the screen needs: a message resource and **how the user recovers** (retry, retry
automatically when online, or go back). It is the only place where errors become UI.

## Why it is designed this way
- **Message and recovery travel together.** "Show not found" must not offer a Retry that always fails; "No
  connection" should also retry by itself when the network returns. Encoding the recovery next to the message keeps
  screens consistent.
- **Exhaustive `when` without `else`.** A new `DataError` case does not compile until it has a message and a
  recovery.
- **`@StringRes`, not `String`.** The reducer stays free of `Context` and of resolved text.
- **Shared in `:core:ui`.** Every feature and `ScoutError` use the same mapping.

## Template
```kotlin
// Recovery.kt
/** How the user gets out of an error state. */
enum class Recovery {
    /** Show a Retry button. */
    Retry,

    /** Show a Retry button and also retry automatically when the device is back online. */
    RetryWhenOnline,

    /** Retrying cannot help (the show no longer exists): offer Back instead. */
    GoBack
}

// ErrorUi.kt
/**
 * Render model of an error: a message resource plus the recovery the UI must offer. Message and
 * recovery travel together so no screen offers a Retry that can never succeed. `@StringRes`, not
 * `String`: reducers stay free of `Context` and of resolved text.
 */
data class ErrorUi(@StringRes val messageRes: Int, val recovery: Recovery) {
    /** The one retry-when-online rule: both ViewModels retry by it, and ScoutError shows the offline icon. */
    val retriesWhenOnline: Boolean get() = recovery == Recovery.RetryWhenOnline
}

/** The single `DataError` → UI mapping. Exhaustive on purpose: a new error does not compile until mapped. */
fun DataError.toErrorUi(): ErrorUi = when (this) {
    DataError.Network -> ErrorUi(R.string.error_network, Recovery.RetryWhenOnline)
    DataError.Timeout -> ErrorUi(R.string.error_server, Recovery.Retry)
    DataError.RateLimited -> ErrorUi(R.string.error_rate_limited, Recovery.Retry)
    is DataError.Server -> ErrorUi(R.string.error_server, Recovery.Retry)
    DataError.NotFound -> ErrorUi(R.string.error_not_found, Recovery.GoBack)
    DataError.Unknown -> ErrorUi(R.string.error_unknown, Recovery.Retry)
}
```
`ScoutError(error: ErrorUi, onRetry, onBack = null)` renders the message (announced as a polite live region) and the
action that matches `recovery`. `onBack` is optional: a start screen has nowhere to go back, so `GoBack` offers Retry.

## How to test it
One unit test per `DataError` case asserting message and recovery; ViewModel tests assert the `ErrorUi` in state.

## Common mistakes it prevents
- A Retry button that can never succeed.
- Different screens showing different messages for the same failure.
- Hardcoded or non-localized error text.
