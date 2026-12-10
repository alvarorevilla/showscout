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
- **State from the callback arguments.** Android advises against querying `ConnectivityManager` inside callbacks (in
  `onLost` the lost network may still be reported as active), so validation is tracked per network from
  `onCapabilitiesChanged` / `onLost`.
- **`callbackFlow` + `conflate` + `distinctUntilChanged`.** Unregisters the callback when collection stops
  (`awaitClose`); `conflate` first so `trySend` never fails on a full buffer, then repeated values are dropped.
- **Starts with the current value.** Collectors get an immediate answer instead of waiting for the first callback.
- **Reconnections, not states.** `reconnections()` drops the first value (the current state), so a request that
  just failed while online is not repeated; `retryWhenOnline` adds one retry when the user comes back to a screen
  already online, because a reconnection nobody observed was not seen. Both screens share it.
- **Fake with a `MutableStateFlow`.** Tests switch connectivity on and off synchronously.

## Rules
- Only ViewModels collect it, through `retryWhenOnline` inside `whileObserved()` (so only while the screen is observed); composables never observe connectivity.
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

/**
 * Emits each time the device comes back online. The monitor's first value is the current state,
 * not a reconnection: reacting to it would repeat a request that just failed while the device was
 * already online (found by the detail tests). Shared by every screen with automatic retry.
 */
fun NetworkMonitor.reconnections(): Flow<Unit> = isOnline
    .drop(1)
    .filter { online -> online }
    .map { }

/**
 * Automatic retry while a screen is observed: on every reconnection, and once at once when the user
 * is [returning] to the screen and the device is already online, because a reconnection that
 * happened while nobody observed it was not seen. [shouldRetry] says whether the visible error waits
 * for the network. Not on the first observation: an error that happened while online must not be
 * repeated just because the screen appeared.
 */
suspend fun NetworkMonitor.retryWhenOnline(
    returning: Boolean,
    shouldRetry: () -> Boolean,
    retry: () -> Unit
) {
    if (returning && isOnline.first() && shouldRetry()) retry()
    reconnections().collect { if (shouldRetry()) retry() }
}

// :core:network
/**
 * [NetworkMonitor] backed by `ConnectivityManager`'s default-network callback.
 *
 * - Only a *validated* connection counts as online (a captive portal does not).
 * - State comes from the callback arguments. Android advises against querying `ConnectivityManager`
 *   inside callbacks: in `onLost` the lost network can still be reported as active.
 * - The callback is registered while the flow is collected and unregistered when it stops.
 */
internal class ConnectivityManagerNetworkMonitor @Inject constructor(
    @ApplicationContext private val context: Context
) : NetworkMonitor {

    override val isOnline: Flow<Boolean> = callbackFlow {
        val manager = context.getSystemService<ConnectivityManager>()
        if (manager == null) {
            send(false)
            close()
            return@callbackFlow
        }
        // Validation state per network, from the callbacks. Seeded once, before registering.
        val validated = ConcurrentHashMap<Network, Boolean>()
        manager.activeNetwork?.let { network ->
            validated[network] = manager.getNetworkCapabilities(network).isValidated()
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            // onAvailable carries no capabilities; onCapabilitiesChanged always follows it.
            override fun onCapabilitiesChanged(
                network: Network,
                capabilities: NetworkCapabilities
            ) {
                validated[network] = capabilities.isValidated()
                trySend(validated.containsValue(true))
            }

            override fun onLost(network: Network) {
                validated.remove(network)
                trySend(validated.containsValue(true))
            }
        }
        manager.registerDefaultNetworkCallback(callback)
        send(validated.containsValue(true)) // immediate first value
        awaitClose { manager.unregisterNetworkCallback(callback) }
    }
        // conflate first, so trySend never fails on a full buffer; then drop repeated values.
        .conflate()
        .distinctUntilChanged()

    private fun NetworkCapabilities?.isValidated(): Boolean =
        this?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
}

// :core:testing
/** Connectivity controlled by the test. */
class TestNetworkMonitor(online: Boolean = true) : NetworkMonitor {
    private val state = MutableStateFlow(online)
    override val isOnline: Flow<Boolean> = state
    fun setOnline(online: Boolean) { state.value = online }
}
```
Bound with `@Binds` in `NetworkMonitorModule` (`:core:network`). `:core:network` declares `ACCESS_NETWORK_STATE` and `INTERNET` in its own manifest, merged into the app.

## How to test it
ViewModel tests use `TestNetworkMonitor`. The Android implementation is tested on Robolectric
(`ConnectivityManagerNetworkMonitorTest`): offline without a validated network, online/offline through the
callbacks, a captive portal becoming validated, no `ConnectivityManager`, and the callback unregistered when
collection stops. A mutation that accepts non-validated networks fails two of those tests.

## Common mistakes it prevents
- Leaking a registered `NetworkCallback`.
- Retry loops triggered by repeated "online" callbacks.
- Presentation depending on Android networking classes.
