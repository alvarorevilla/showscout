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
  `onLost` the lost network may still be reported as active), so validation comes from `onCapabilitiesChanged` /
  `onLost`.
- **Only the current default network.** When the default moves (Wi-Fi to mobile data) Android sends no `onLost` for
  the old one, so a record per network kept it online after the new one was lost; an `onLost` for a former default
  is ignored.
- **`callbackFlow` + `conflate` + `distinctUntilChanged`.** Unregisters the callback when collection stops
  (`awaitClose`); `conflate` first so `trySend` never fails on a full buffer, then repeated values are dropped.
- **Starts with the current value.** Collectors get an immediate answer instead of waiting for the first callback.
- **Reconnections, not states.** `reconnections()` drops the first value (the current state), so a request that
  just failed while online is not repeated; `retryWhenOnline` adds one retry when the user comes back to a screen
  already online, because a reconnection nobody observed was not seen. Both screens share it.
- **Fake with a `MutableStateFlow`.** Tests switch connectivity on and off synchronously.

## Rules
- Only ViewModels collect it, through `retryWhenOnline` inside `whileObserved(isReturning)` (so only while the screen is observed); composables never observe connectivity.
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
 * already online. Shared by every screen with automatic retry.
 */
fun NetworkMonitor.reconnections(): Flow<Unit> = isOnline
    .drop(1)
    .filter { online -> online }
    .map { }

/**
 * Automatic retry while a screen is observed, whenever [shouldRetry] says the visible error waits
 * for the network:
 * - on every reconnection;
 * - immediately, once, when the user is [returning] to the screen and the device is online: a
 *   reconnection that happened while nobody observed the screen was missed.
 *
 * Not on the first observation: an error that happened while online must not be repeated just
 * because the screen appeared.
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
private const val TAG = "NetworkMonitor"
private const val REGISTRATION_FAILED = "Default-network callback refused; automatic retry is off"

/**
 * [NetworkMonitor] backed by `ConnectivityManager`'s default-network callback.
 *
 * - Only a *validated* connection counts as online (a captive portal does not).
 * - State comes from the callback arguments. Android advises against querying `ConnectivityManager`
 *   inside callbacks: in `onLost` the lost network can still be reported as active.
 * - Only the current default network counts: when the default moves (Wi-Fi to mobile data) Android
 *   sends no `onLost` for the old one, so a per-network record would keep it online forever.
 * - The callback is registered while the flow is collected and unregistered when it stops. If
 *   Android refuses it (too many callbacks, a denied permission on some builds), the failure is
 *   logged and the flow ends after the seeded value, as with no `ConnectivityManager`: automatic
 *   retry is a convenience, so it never crashes the app; Retry still works.
 */
internal class ConnectivityManagerNetworkMonitor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val logger: Logger
) : NetworkMonitor {

    override val isOnline: Flow<Boolean> = callbackFlow {
        val manager = context.getSystemService<ConnectivityManager>()
        if (manager == null) {
            send(false)
            close()
            return@callbackFlow
        }
        val callback = object : ConnectivityManager.NetworkCallback() {
            // The default network and whether it is validated. Seeded once, before registering;
            // the callbacks run one at a time on the system's callback thread.
            @Volatile var current: Network? = manager.activeNetwork

            @Volatile var validated =
                current?.let { manager.getNetworkCapabilities(it) }.isValidated()

            // onAvailable carries no capabilities; onCapabilitiesChanged always follows it.
            override fun onCapabilitiesChanged(
                network: Network,
                capabilities: NetworkCapabilities
            ) {
                current = network
                validated = capabilities.isValidated()
                trySend(validated)
            }

            // A former default lost after the switch changes nothing: it no longer carries traffic.
            override fun onLost(network: Network) {
                if (network != current) return
                current = null
                validated = false
                trySend(false)
            }
        }
        // The seeded value first, then the callbacks: a callback fired while registering is never
        // overtaken by the older seed.
        send(callback.validated)
        try {
            manager.registerDefaultNetworkCallback(callback)
        } catch (e: RuntimeException) {
            logger.warn(TAG, REGISTRATION_FAILED, e)
            close()
            return@callbackFlow
        }
        awaitClose { manager.unregisterNetworkCallback(callback) }
    }
        // conflate first, so trySend never fails on a full buffer; then drop repeated values.
        .conflate()
        .distinctUntilChanged()

    private fun NetworkCapabilities?.isValidated(): Boolean =
        this?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
}

// :core:testing
/**
 * Connectivity controlled by the test. Backed by a `StateFlow`, so it starts with [online],
 * emits only changes and never repeats a value, like the real monitor.
 */
class TestNetworkMonitor(online: Boolean = true) : NetworkMonitor {
    private val state = MutableStateFlow(online)

    override val isOnline: Flow<Boolean> = state

    /** Simulates the device going online or offline. */
    fun setOnline(online: Boolean) {
        state.value = online
    }
}

/**
 * The device goes offline and comes back: one reconnection for [monitor]. The offline value is
 * delivered first ([runCurrent]), so collectors see a return to online, not a repeated value.
 */
@OptIn(ExperimentalCoroutinesApi::class) // runCurrent
fun TestScope.reconnect(monitor: TestNetworkMonitor) {
    monitor.setOnline(false)
    runCurrent()
    monitor.setOnline(true)
}
```
Bound with `@Binds` in `NetworkMonitorModule` (`:core:network`). `:core:network` declares `ACCESS_NETWORK_STATE` and `INTERNET` in its own manifest, merged into the app.

## How to test it
ViewModel tests use `TestNetworkMonitor`. The Android implementation is tested on Robolectric
(`ConnectivityManagerNetworkMonitorTest`): offline without a validated network, online/offline through the
callbacks, a captive portal becoming validated, a switch of default network followed by its loss (offline, and online
again with the next validated network), a former default lost (still online), no `ConnectivityManager`, and the
callback unregistered when collection stops. `retryWhenOnline` is tested in `NetworkMonitorTest`: no retry on the
first observation, none on a return while offline until a reconnection, none when nothing waits for the network,
one on a return online. A mutation that accepts non-validated networks fails two of those tests.

## Common mistakes it prevents
- Leaking a registered `NetworkCallback`.
- Retry loops triggered by repeated "online" callbacks.
- Presentation depending on Android networking classes.
