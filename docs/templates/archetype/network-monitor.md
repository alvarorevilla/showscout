# Archetype — NetworkMonitor

Interface: `:core:common` · pkg `core.common.network` · implementation: `:core:network` · fake: `:core:testing`

## Purpose
Tells the app whether the device is online, as a `Flow<Boolean>`. ViewModels use it to **retry automatically** when
the connection comes back after a `DataError.Network` failure.

## Why it is designed this way
- **Same shape as Now in Android's `NetworkMonitor`.** Google's reference app exposes connectivity as a flow behind an
  interface; we follow it.
- **Interface in `:core:common` (pure Kotlin).** Presentation can depend on it without depending on data or Android
  networking classes, so the layer rules hold. The Android implementation lives in `:core:network`.
- **A flow, not a one-shot check.** "Is it online now?" is useless for auto-retry; the ViewModel needs to react to the
  *transition* back to online.
- **`callbackFlow` + `distinctUntilChanged` + `conflate`.** Wraps `ConnectivityManager.NetworkCallback`, unregisters
  the callback when collection stops (`awaitClose`), never emits the same value twice and never queues stale values.
- **Starts with the current value.** Collectors get an immediate answer instead of waiting for the first callback.
- **Fake with a `MutableStateFlow`.** Tests switch connectivity on and off synchronously.

## Rules
- Only ViewModels collect it, inside `viewModelScope`; composables never observe connectivity.
- Auto-retry only when the visible error is retryable on reconnection (`Recovery.RetryWhenOnline`); never retry
  successful or non-network states.
- Never block a request because the monitor says "offline": the request itself is the source of truth (the monitor
  can be wrong on captive portals); the monitor only *triggers* retries.

## Template
```kotlin
// :core:common
/**
 * Device connectivity as a stream. ViewModels use it to retry automatically after a network
 * failure. Same shape as Now in Android's `NetworkMonitor`; pure Kotlin so presentation can depend
 * on it without Android networking classes. Android implementation: `:core:network`.
 */
interface NetworkMonitor {
    /** `true` while the device has a validated internet connection; emits only on changes. */
    val isOnline: Flow<Boolean>
}

// :core:network
/**
 * [NetworkMonitor] backed by `ConnectivityManager`. The callback is registered while the flow is
 * collected and unregistered when collection stops, so it never leaks.
 */
internal class ConnectivityManagerNetworkMonitor @Inject constructor(
    @ApplicationContext private val context: Context,
) : NetworkMonitor {

    override val isOnline: Flow<Boolean> = callbackFlow {
        val manager = context.getSystemService<ConnectivityManager>()
        if (manager == null) { send(false); close(); return@callbackFlow }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(manager.isCurrentlyOnline()) }
            override fun onLost(network: Network) { trySend(manager.isCurrentlyOnline()) }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                trySend(manager.isCurrentlyOnline())
            }
        }
        manager.registerDefaultNetworkCallback(callback)
        send(manager.isCurrentlyOnline()) // immediate first value
        awaitClose { manager.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged().conflate()

    private fun ConnectivityManager.isCurrentlyOnline(): Boolean =
        getNetworkCapabilities(activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
}

// :core:testing
/** Connectivity controlled by the test. */
class TestNetworkMonitor(online: Boolean = true) : NetworkMonitor {
    private val state = MutableStateFlow(online)
    override val isOnline: Flow<Boolean> = state
    fun setOnline(online: Boolean) { state.value = online }
}
```
Bound with `@Binds` in `:core:network`'s Hilt module. Requires `ACCESS_NETWORK_STATE` in the app manifest.

## How to test it
ViewModel tests use `TestNetworkMonitor`: GIVEN a network error WHEN `setOnline(false)` then `setOnline(true)` THEN
the search runs again ([test-viewmodel](../tests/test-viewmodel.md)). The Android implementation is a thin adapter
over the platform callback and is covered by the E2E run.

## Common mistakes it prevents
- Leaking a registered `NetworkCallback`.
- Retry loops triggered by repeated "online" callbacks.
- Presentation depending on Android networking classes.
