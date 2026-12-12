package com.example.drunker.device

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.stateIn

/** online = há Internet; metered = rede "paga ao MB" (dados móveis). */
data class NetStatus(val online: Boolean, val metered: Boolean)

/** Observa a ligação à Internet em tempo real (adaptar a app à conectividade). */
class ConnectivityObserver(context: Context, scope: CoroutineScope) {

    private val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    val status: StateFlow<NetStatus> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                trySend(caps.toStatus())
            }

            override fun onLost(network: Network) {
                trySend(NetStatus(online = false, metered = false))
            }
        }
        manager.registerDefaultNetworkCallback(callback)
        awaitClose { manager.unregisterNetworkCallback(callback) }
    }.stateIn(scope, SharingStarted.Eagerly, currentStatus())

    private fun currentStatus(): NetStatus {
        val caps = manager.getNetworkCapabilities(manager.activeNetwork)
            ?: return NetStatus(online = false, metered = false)
        return caps.toStatus()
    }

    private fun NetworkCapabilities.toStatus() = NetStatus(
        online = hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
        metered = !hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),
    )
}
