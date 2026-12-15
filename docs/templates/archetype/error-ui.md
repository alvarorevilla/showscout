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
- **It renders; it does not decide.** Whether an error waits for the network is the domain's rule
  (`DataError.isConnectivity`, [data-error](data-error.md)): the ViewModels retry by it from the `DataError` their
  state keeps, and `RetryWhenOnline` is how that rule is drawn (offline icon and "will retry" note, while offline).
  *Rejected:* a `retriesWhenOnline` property here that the ViewModels read back out of UI state.
- **`@StringRes`, not `String`.** The reducer stays free of `Context` and of resolved text.
- **Shared in `:core:ui`.** Every feature and `ScoutError` use the same mapping.

## Template
```kotlin
// :core:ui · Recovery.kt
/** How the user gets out of an error state. */
public enum class Recovery {
    /** Show a Retry button. */
    Retry,

    /**
     * Show a Retry button and also retry automatically when the device is back online; the screen
     * says so only while it is offline.
     */
    RetryWhenOnline,

    /** Retrying cannot help (the show no longer exists): offer Back instead. */
    GoBack
}

// :core:ui · ErrorUi.kt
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
```
`ScoutError(error: ErrorUi, isOffline: Boolean, onRetry, modifier = Modifier, onBack = null)` renders the message
(announced as a polite live region) and the action that matches `recovery`. A `RetryWhenOnline` error adds the offline
icon and the automatic-retry note only while `isOffline`; otherwise it shows the generic error icon. `onBack` is
optional: a start screen has nowhere to go back, so `GoBack` offers Retry.

## How to test it
One unit test per `DataError` case asserting message and recovery, plus one asserting `RetryWhenOnline` exactly for
`isConnectivity` errors; ViewModel tests assert the `DataError` kept in state (`SearchContent.Error(DataError.X)`).

## Common mistakes it prevents
- A Retry button that can never succeed.
- Different screens showing different messages for the same failure.
- Hardcoded or non-localized error text.
