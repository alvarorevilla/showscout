package com.alvarorevilla.showscout.core.network.monitor

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.core.content.getSystemService
import com.alvarorevilla.showscout.core.common.coroutines.ApplicationScope
import com.alvarorevilla.showscout.core.common.log.Logger
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.shareIn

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
