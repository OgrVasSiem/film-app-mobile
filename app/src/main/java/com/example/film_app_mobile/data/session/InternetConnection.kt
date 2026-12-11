package com.example.film_app_mobile.data.session

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

internal class InternetConnection @Inject constructor(@ApplicationContext context: Context) {
    private val manager = context.getSystemService(ConnectivityManager::class.java)

    private val validatedDefault =
        callbackFlow {
                fun publish(capabilities: NetworkCapabilities?) {
                    trySend(
                        capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ==
                            true
                    )
                }

                val callback =
                    object : ConnectivityManager.NetworkCallback() {
                        override fun onCapabilitiesChanged(
                            network: Network,
                            capabilities: NetworkCapabilities,
                        ) {
                            publish(capabilities)
                        }

                        override fun onLost(network: Network) {
                            publish(null)
                        }
                    }

                manager.registerDefaultNetworkCallback(callback)
                publish(manager.getNetworkCapabilities(manager.activeNetwork))
                awaitClose { manager.unregisterNetworkCallback(callback) }
            }
            .distinctUntilChanged()

    // A VPN can remain registered as the app's default network after Wi-Fi and data are lost.
    private val underlyingConnection = callbackFlow {
        val networks = mutableSetOf<Network>()
        val callback =
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    networks.add(network)
                    trySend(true)
                }

                override fun onLost(network: Network) {
                    networks.remove(network)
                    trySend(networks.isNotEmpty())
                }
            }
        networks.addAll(
            manager.allNetworks.filter { network ->
                val caps = manager.getNetworkCapabilities(network)
                caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            }
        )
        trySend(networks.isNotEmpty())
        manager.registerNetworkCallback(
            NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                .build(),
            callback,
        )
        awaitClose { manager.unregisterNetworkCallback(callback) }
    }

    val available =
        combine(validatedDefault, underlyingConnection) { validated, connected ->
                validated && connected
            }
            .distinctUntilChanged()
}
