package com.example.film_app_mobile.data.session

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

internal class InternetConnection @Inject constructor(@ApplicationContext context: Context) {
    private val manager = context.getSystemService(ConnectivityManager::class.java)

    val available =
        callbackFlow {
                fun publish(capabilities: NetworkCapabilities?) {
                    trySend(
                        supportsAppTraffic(
                            internet = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true,
                            validated = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true,
                            vpn = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true,
                        )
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
}

internal fun supportsAppTraffic(internet: Boolean, validated: Boolean, vpn: Boolean): Boolean =
    internet && (validated || vpn)
