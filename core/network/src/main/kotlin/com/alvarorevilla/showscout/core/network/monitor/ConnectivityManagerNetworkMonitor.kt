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
 * One system callback for the whole app, registered only while someone collects. See decision
 * "Shared network monitor".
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
    ).distinctUntilChanged() // a restarted upstream can repeat the replayed value
}

/**
 * Whether the default network is validated (a captive portal is not): the current value, then each
 * change. A network nobody can follow ends as online, so no screen promises a retry that never
 * comes. See decision "Network callback failure".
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
        // Seed before registering, so a callback fired while registering is never overtaken by it.
        send(callback.validated)
        if (!manager.registerOrWarn(callback, logger)) {
            send(true)
            close()
            return@callbackFlow
        }
        awaitClose { manager.unregisterNetworkCallback(callback) }
    }
        // conflate first, so trySend never fails on a full buffer.
        .conflate()
        .distinctUntilChanged()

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
 * Follows only the current default network, from the callback arguments alone. See decision
 * "Connectivity source".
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
