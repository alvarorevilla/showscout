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
- **One system callback for the app.** The monitor is a `@Singleton` that shares one upstream with `shareIn` on the
  `@ApplicationScope` scope (provided in `:app`), `WhileSubscribed` with no stop timeout and no replay expiry: the
  callback is registered while any screen collects and unregistered as soon as none does, and a new collector never
  gets a stale value that would look like a reconnection. *Rejected:* a cold flow per collector, one system callback
  per screen (Android caps callbacks per app).
- **Reconnections, not states.** `reconnections()` drops the first value (the current state), so a request that
  just failed while online is not repeated; `retryWhenOnline` adds one retry when the user comes back to a screen
  already online, because a reconnection nobody observed was not seen. Both screens share it.
- **Fake with a `MutableStateFlow`.** Tests switch connectivity on and off synchronously.

## Rules
- Only ViewModels collect it, through `retryConnectivityErrors` (`:core:architecture:presentation`, over
  `retryWhenOnline`) inside `whileObserved(isReturning)` (so only while the screen is observed); composables never
  observe connectivity.
- Auto-retry only when the visible error's `DataError.isConnectivity` is true; never retry successful or
  non-network states.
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
 * [NetworkMonitor] backed by `ConnectivityManager`'s default-network callback, one for the whole
 * app: a `@Singleton` whose flow shares a single upstream ([validatedDefaultNetwork]) on the
 * [ApplicationScope] scope. Every screen collecting it adds a subscriber, not a system callback;
 * Android caps callbacks per app, so one per screen could reach the cap (the registration guard
 * below). *Rejected:* a cold flow per collector, one system callback per screen.
 *
 * `WhileSubscribed` with no stop timeout and no replay expiry: the callback is registered while
 * someone collects and unregistered as soon as nobody does, and a value older than the last
 * collector is never replayed, so a new collector's first value is the current state, never a
 * stale one that would look like a reconnection.
 */
@Singleton
internal class ConnectivityManagerNetworkMonitor @Inject constructor(
    @ApplicationContext context: Context,
    logger: Logger,
    @ApplicationScope scope: CoroutineScope
) : NetworkMonitor {

    override val isOnline: Flow<Boolean> = validatedDefaultNetwork(context, logger).shareIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 0, replayExpirationMillis = 0),
        replay = 1
    )
}

/**
 * Whether the default network is validated, as a cold flow: the seeded value, then every change.
 *
 * - Only a *validated* connection counts as online (a captive portal does not).
 * - State comes from the callback arguments ([DefaultNetworkCallback]).
 * - The callback is registered while the flow is collected and unregistered when it stops. If
 *   Android refuses it (too many callbacks, a denied permission on some builds), the failure is
 *   logged and the flow ends after the seeded value, as with no `ConnectivityManager`: automatic
 *   retry is a convenience, so it never crashes the app; Retry still works.
 */
internal fun validatedDefaultNetwork(context: Context, logger: Logger): Flow<Boolean> =
    callbackFlow {
        val manager = context.getSystemService<ConnectivityManager>()
        if (manager == null) {
            send(false)
            close()
            return@callbackFlow
        }
        val callback = DefaultNetworkCallback(manager) { validated -> trySend(validated) }
        // The seeded value first, then the callbacks: a callback fired while registering is never
        // overtaken by the older seed.
        send(callback.validated)
        if (!manager.registerOrWarn(callback, logger)) {
            close()
            return@callbackFlow
        }
        awaitClose { manager.unregisterNetworkCallback(callback) }
    }
        // conflate first, so trySend never fails on a full buffer; then drop repeated values.
        .conflate()
        .distinctUntilChanged()

/**
 * Registers [callback] for the default network; `false` (and a warning) if Android refuses it.
 */
private fun ConnectivityManager.registerOrWarn(
    callback: ConnectivityManager.NetworkCallback,
    logger: Logger
): Boolean = try {
    registerDefaultNetworkCallback(callback)
    true
} catch (e: RuntimeException) {
    logger.warn(TAG, REGISTRATION_FAILED, e)
    false
}

/**
 * Follows the default network and whether it is validated, reporting each change to [onChange].
 *
 * - State comes from the callback arguments. Android advises against querying
 *   `ConnectivityManager` inside callbacks: in `onLost` the lost network can still be reported as
 *   active.
 * - Only the current default network counts: when the default moves (Wi-Fi to mobile data)
 *   Android sends no `onLost` for the old one, so a per-network record would keep it online
 *   forever.
 */
private class DefaultNetworkCallback(
    manager: ConnectivityManager,
    private val onChange: (validated: Boolean) -> Unit
) : ConnectivityManager.NetworkCallback() {
    // Seeded once, before registering; the callbacks run one at a time on the system's thread.
    @Volatile private var current: Network? = manager.activeNetwork

    @Volatile var validated: Boolean =
        current?.let { manager.getNetworkCapabilities(it) }.isValidated()
        private set

    // onAvailable carries no capabilities; onCapabilitiesChanged always follows it.
    override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
        current = network
        validated = capabilities.isValidated()
        onChange(validated)
    }

    // A former default lost after the switch changes nothing: it no longer carries traffic.
    override fun onLost(network: Network) {
        if (network != current) return
        current = null
        validated = false
        onChange(false)
    }
}

private fun NetworkCapabilities?.isValidated(): Boolean =
    this?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true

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
Bound with `@Binds` in `NetworkMonitorModule` (`:core:network`); the `@ApplicationScope` `CoroutineScope` comes from
`ApplicationScopeModule` (`:app`: a `SupervisorJob` on `AppDispatchers.default`). `:core:network` declares `ACCESS_NETWORK_STATE` and `INTERNET` in its own manifest, merged into the app.

## How to test it
ViewModel tests use `TestNetworkMonitor`. The Android implementation is tested on Robolectric
(`ConnectivityManagerNetworkMonitorTest`): offline without a validated network, online/offline through the
callbacks, a captive portal becoming validated, a switch of default network followed by its loss (offline, and online
again with the next validated network), a former default lost (still online), no `ConnectivityManager` and a refused registration (on the
shared source, `validatedDefaultNetwork`, which ends after the seeded value), the callback unregistered when
collection stops, and two collectors sharing one system callback; `AppGraphTest` checks the monitor is one instance. `retryWhenOnline` is tested in `NetworkMonitorTest`: no retry on the
first observation, none on a return while offline until a reconnection, none when nothing waits for the network,
one on a return online. A mutation that accepts non-validated networks fails two of those tests.

## Common mistakes it prevents
- Leaking a registered `NetworkCallback`, or registering one per screen.
- Retry loops triggered by repeated "online" callbacks.
- Presentation depending on Android networking classes.
