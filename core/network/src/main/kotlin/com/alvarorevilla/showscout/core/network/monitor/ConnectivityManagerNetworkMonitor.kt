package com.alvarorevilla.showscout.core.network.monitor

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.core.content.getSystemService
import com.alvarorevilla.showscout.core.common.log.Logger
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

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
