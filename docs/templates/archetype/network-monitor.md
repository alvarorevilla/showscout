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
  callback is registered while any screen collects and unregistered as soon as none does. A collector arriving while
  sharing stops can get the replayed value and then the restarted upstream's seed, so `distinctUntilChanged` follows
  the sharing: `isOnline` never repeats a value. *Rejected:* a cold flow per collector, one system callback per
  screen (Android caps callbacks per app); trusting the sharing window alone.
- **Reconnections, not states, in one subscription.** `retryWhenOnline` collects `isOnline` once with `withIndex`:
  index 0 is the current state, so a request that just failed while online is not repeated, except one retry when
  the user comes back to a screen already online (a reconnection nobody observed was not seen); every later `true`
  is a reconnection. Both screens share it. *Rejected:* `first()` and then a second subscription for the
  reconnections (the second could land while sharing stopped and read a fresh seed as a reconnection).
- **One retry per reconnection, scoped to what it can fix.** The visible content is a three-state stream
  (`ContentStatus`: `WaitingForNetwork`, `Loading`, `Settled`), combined with `isOnline`: a reconnection retries at
  once if a connectivity error is on screen; if a load is in flight, only that exact load's outcome may use the retry
  (a connectivity error retries once, anything else drops it). `Loading` carries the identity of its load (search:
  the query; detail: a constant), so another load started before the outcome, such as a new search typed or a
  cleared field, drops the retry too. A return to the screen online retries only
  an error already on screen and keeps nothing for later; going offline drops the retry. A retry that fails the same
  way while online waits for the next reconnection, so it never loops. *Rejected:* reading the visible error only at
  each reconnection (the late error was never retried, though the screen said it would try again); a `Boolean`
  "waits for the network" with the retry kept until any error used it (an error minutes later, while online, was
  repeated); a `Loading` without identity (a new search typed before the answer used the retry, though it started
  after the reconnection while online); retrying every connectivity error that lands online (a loop while the
  connection looks online but is not).
- **Fake with a `MutableStateFlow`.** Tests switch connectivity on and off synchronously.

## Rules
- Only ViewModels collect it, through `retryConnectivityErrors` (`:core:architecture:presentation`, over
  `retryWhenOnline`) inside `whileObserved(isReturning)` (so only while the screen is observed); composables never
  observe connectivity.
- Auto-retry only when the visible error's `DataError.isConnectivity` is true; never retry successful or
  non-network states. At most one automatic retry per reconnection.
- Never block a request because the monitor says "offline": the request itself is the source of truth (the monitor
  can be wrong on captive portals); the monitor only *triggers* retries.

## Template
```kotlin
// :core:common · NetworkMonitor.kt
/**
 * Device connectivity as a stream. ViewModels use it to retry automatically after a network
 * failure. Same shape as Now in Android's `NetworkMonitor`; pure Kotlin so presentation can depend
 * on it without Android networking classes. Android implementation: `:core:network`.
 */
public interface NetworkMonitor {
    /**
     * `true` while the device has a validated internet connection: the current state first, then
     * only changes (never the same value twice in a row).
     */
    public val isOnline: Flow<Boolean>
}

/**
 * Automatic retry while a screen is observed: one [retry] per reconnection at most, for content a
 * reconnection can fix.
 * - A reconnection (a change to online after the first value) retries at once if the [content]
 *   is [ContentStatus.WaitingForNetwork]. If a load is in flight then ([ContentStatus.Loading]),
 *   the retry belongs to that exact load's outcome: the first content after it that is not that
 *   load uses it if it waits for the network, else drops it, so another load started before the
 *   outcome (a new search typed, a cleared field) drops it too.
 * - A return to the screen ([isReturning]) while online is caught up once, but only for content
 *   that already waits for the network: a reconnection nobody observed may have been missed. It
 *   never keeps a retry for later content.
 * - Going offline drops any retry: the coming reconnection brings a new one.
 *
 * Not on the first observation: the first value is the current state, not a reconnection, and an
 * error that happened while online must not be repeated just because the screen appeared or a
 * reconnection happened earlier. At most one retry per reconnection: a retry that fails the same
 * way while online waits for the next reconnection, so a network error under a connection that
 * looks online never loops. A Retry tapped just before a reconnection, while its error still shows
 * (the skeleton waits 150 ms), can start a second request: `LatestAttemptRunner.replace()` cancels
 * the first in the same call, so only one answer is delivered, and no retry is kept for later
 * since the content was an error, not a load, at the reconnection.
 *
 * One subscription: index 0 is the current state, every later index a change, also when two
 * values reach `combine` at once and only the last is seen. *Rejected:* reading the current state
 * with `first()` and then subscribing again for the reconnections (on a shared monitor the second
 * subscription could land while sharing was stopping, and a restarted upstream's seed looked like
 * a reconnection: a second retry); reading the visible content only at each reconnection (an error
 * of a request in flight across it, landing just after, was never retried, though the screen
 * promised to try again); a retry kept from a reconnection or a return until any error used it (an
 * error minutes later, while online, was repeated).
 *
 * @param content what the visible content means for the retry, current value first.
 */
public suspend fun NetworkMonitor.retryWhenOnline(
    isReturning: Boolean,
    content: Flow<ContentStatus>,
    retry: () -> Unit
) {
    var seenIndex = NOT_SEEN
    // The load in flight at the last reconnection, whose outcome may use its retry; null if none.
    var retryForLoad: ContentStatus.Loading? = null
    combine(isOnline.withIndex(), content) { connection, status -> connection to status }
        .collect { (connection, status) ->
            val (index, online) = connection
            if (index != seenIndex) {
                seenIndex = index
                // A new connection value: any retry kept for a load ends here (offline drops it).
                retryForLoad = null
                if (online && (index > 0 || isReturning)) {
                    if (status == ContentStatus.WaitingForNetwork) retry()
                    // Only a reconnection keeps a retry for the load in flight, never a return.
                    if (index > 0) retryForLoad = status as? ContentStatus.Loading
                }
            } else if (retryForLoad != null && status != retryForLoad) {
                // Its outcome, or another load: either way the kept retry ends here.
                retryForLoad = null
                if (status == ContentStatus.WaitingForNetwork) retry()
            }
        }
}

/** No value of `isOnline` seen yet. */
private const val NOT_SEEN = -1

// :core:common · ContentStatus.kt
/**
 * What a screen's visible content means for the automatic retry ([retryWhenOnline]). Three states,
 * because a reconnection must tell an error to retry now from a load whose outcome is still to
 * come: only that outcome may use the reconnection's retry. *Rejected:* a `Boolean` "waits for the
 * network", which could not see a load in flight, so the retry was kept until any later error used
 * it, also one that happened minutes later while online.
 */
public sealed interface ContentStatus {
    /** A connectivity error is on screen: a reconnection can fix it. */
    public data object WaitingForNetwork : ContentStatus

    /**
     * A load is in flight: its outcome is still to come.
     *
     * @property load which load, compared with `equals` (so it needs a stable one): a
     *   reconnection's retry follows the load in flight then and ends when another one starts (a
     *   new search typed before the answer). Search uses the query, so a reload of the same text
     *   keeps it. *Rejected:* a load without identity, whose retry was used by whichever
     *   load ended next, also one started after the reconnection while online.
     */
    public data class Loading(val load: Any) : ContentStatus

    /** Anything else: results, another error, a hint. Nothing a reconnection can fix. */
    public data object Settled : ContentStatus
}

// :core:network · ConnectivityManagerNetworkMonitor.kt
private const val TAG = "ConnectivityManagerNetworkMonitor"
private const val REGISTRATION_FAILED = "Default-network callback refused; automatic retry is off"

/**
 * [NetworkMonitor] backed by `ConnectivityManager`'s default-network callback, one for the whole
 * app: a `@Singleton` whose flow shares a single upstream ([validatedDefaultNetwork]) on the
 * [ApplicationScope] scope. Every screen collecting it adds a subscriber, not a system callback;
 * Android caps callbacks per app, so one per screen could reach the cap (the registration guard
 * below). *Rejected:* a cold flow per collector, one system callback per screen.
 *
 * `WhileSubscribed` with no stop timeout and no replay expiry: the callback is registered while
 * someone collects and unregistered as soon as nobody does. That does not rule out a repeat: a
 * collector arriving while sharing is stopping (the stop runs on the scope's dispatcher, later)
 * gets the replayed value, and then the seed of the restarted upstream; `shareIn` does not compare
 * values across restarts. `distinctUntilChanged` after sharing, per collector, drops that repeat,
 * which [NetworkMonitor.isOnline] promises never to send (a repeated `true` read as a reconnection
 * retries twice). *Rejected:* relying on the sharing window alone, which does not exclude that
 * repeat; `stateIn` (needs an initial value the monitor does not have before the
 * callback is registered).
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
    ).distinctUntilChanged()
}

/**
 * Whether the default network is validated, as a cold flow: the seeded value, then every change.
 *
 * - Only a *validated* connection counts as online (a captive portal does not).
 * - State comes from the callback arguments ([DefaultNetworkCallback]).
 * - The callback is registered while the flow is collected and unregistered when it stops. If
 *   Android refuses it (too many callbacks, a denied permission on some OEM builds), the failure is
 *   logged and the flow ends with `true`, as with no `ConnectivityManager`: a network nobody can
 *   follow is reported online (unknown), so no screen shows the offline icon or promises an
 *   automatic retry that cannot come; Retry still works, and the app never crashes. The monitor
 *   shares this flow, so its last value is replayed for good: the end must be a value, not the
 *   completion, which a shared flow never shows. After a refusal the seed can be `false`; the
 *   following `true` then reads as one reconnection, at most one harmless retry. *Rejected:*
 *   ending after the seed (a shared flow replays that `false` forever, so every network error
 *   would promise a retry); each screen reading the completion (a shared flow never completes).
 */
internal fun validatedDefaultNetwork(context: Context, logger: Logger): Flow<Boolean> =
    callbackFlow {
        val manager = context.getSystemService<ConnectivityManager>()
        if (manager == null) {
            send(true)
            close()
            return@callbackFlow
        }
        val callback = DefaultNetworkCallback(manager) { validated -> trySend(validated) }
        // The seeded value first, then the callbacks: a callback fired while registering is never
        // overtaken by the older seed.
        send(callback.validated)
        if (!manager.registerOrWarn(callback, logger)) {
            send(true)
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

// :core:testing · TestNetworkMonitor.kt
/**
 * Connectivity controlled by the test. Backed by a `StateFlow`, so it starts with [online],
 * emits only changes and never repeats a value, like the real monitor.
 */
public class TestNetworkMonitor(online: Boolean = true) : NetworkMonitor {
    private val state = MutableStateFlow(online)

    override val isOnline: Flow<Boolean> = state

    /** Simulates the device going online or offline. */
    public fun setOnline(online: Boolean) {
        state.value = online
    }

    /**
     * The device goes offline and comes back: one reconnection. The offline value is delivered
     * first ([runCurrent] on [scope]), so collectors see a return to online, not a repeated value.
     * A member, not a `TestScope` extension: only a test monitor can reconnect.
     */
    @OptIn(ExperimentalCoroutinesApi::class) // runCurrent
    public fun reconnect(scope: TestScope) {
        setOnline(false)
        scope.runCurrent()
        setOnline(true)
    }
}
```
Bound with `@Binds` in `NetworkMonitorModule` (`:core:network`); the `@ApplicationScope` `CoroutineScope` comes from
`ApplicationScopeModule` (`:app`: a `SupervisorJob` on `AppDispatchers.default`). `:core:network` declares `ACCESS_NETWORK_STATE` and `INTERNET` in its own manifest, merged into the app.

## How to test it
ViewModel tests use `TestNetworkMonitor`. The Android implementation is tested on Robolectric
(`ConnectivityManagerNetworkMonitorTest`): offline without a validated network, online/offline through the
callbacks, a captive portal becoming validated, a switch of default network followed by its loss (offline, and online
again with the next validated network), a former default lost (still online), no `ConnectivityManager` and a refused registration (on the
shared source, `validatedDefaultNetwork`, which then ends online), the callback unregistered when
collection stops, and two collectors sharing one system callback; `AppGraphTest` checks the monitor is one instance. `retryWhenOnline` is tested in `NetworkMonitorTest`: no retry on the
first observation, one per return to online, none on a return while offline until a reconnection, none when nothing
waits for the network, one on a return online with an error on screen; a load in flight across a reconnection retried
once if its outcome waits for the network, none for a later error once it settled otherwise or another load
started, none for a later error after a return; going offline drops the retry; `ConnectivityManagerNetworkMonitorTest` re-subscribes on a queued
dispatcher while sharing stops: no repeated value, one retry. A mutation that accepts non-validated networks fails two of those tests.

## Common mistakes it prevents
- Leaking a registered `NetworkCallback`, or registering one per screen.
- Retry loops triggered by repeated "online" callbacks.
- Presentation depending on Android networking classes.
