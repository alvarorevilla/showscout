package com.alvarorevilla.showscout.core.network.monitor

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.core.content.getSystemService
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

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
