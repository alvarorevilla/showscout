# Archetype — ErrorUi

`:core:ui` · pkg `core.ui.error`

## Purpose
Turns a `DataError` into what the screen needs: a localized message and **how the user recovers** (retry, retry
automatically when online, or go back). It is the only place where errors become UI.

## Why it is designed this way
- **Message and recovery travel together.** "Show not found" must not offer a Retry that always fails; "No
  connection" should also retry by itself when the network returns. Encoding the recovery next to the message keeps
  screens consistent.
- **Exhaustive `when` without `else`.** A new `DataError` case does not compile until it has a message and a
  recovery.
- **`@StringRes`, not `String`.** The reducer stays free of `Context` and the text follows the current locale.
- **Shared in `:core:ui`.** Every feature and `ScoutError` use the same mapping.

## Template
```kotlin
/** How the user gets out of an error state. */
enum class Recovery {
    /** Show a Retry button. */
    Retry,
    /** Show a Retry button and also retry automatically when the device is back online. */
    RetryWhenOnline,
    /** Retrying cannot help (e.g. the show no longer exists): offer Back instead. */
    GoBack,
}

/** Render model of an error: localized message plus the recovery the UI must offer. */
data class ErrorUi(@StringRes val messageRes: Int, val recovery: Recovery)

/** Single DataError → UI mapping. Exhaustive on purpose: no `else`. */
fun DataError.toErrorUi(): ErrorUi = when (this) {
    DataError.Network -> ErrorUi(R.string.error_network, Recovery.RetryWhenOnline)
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
