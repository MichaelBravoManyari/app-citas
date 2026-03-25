package com.example.citas.data.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.citas.domain.error.LocationError
import com.example.citas.domain.error.LocationException
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Utility that synchronously checks whether the device has an active
 * internet connection.
 *
 * Used by data sources to provide an immediate "no connection" error
 * *before* making a network call, avoiding unnecessary timeouts and giving
 * the user a clearer failure reason.
 *
 * @singleton so the single instance is shared across all data sources
 *            without re-acquiring the system service on every call.
 */
@Singleton
class NetworkMonitor @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val connectivityManager =
        context.getSystemService(ConnectivityManager::class.java)

    /**
     * Returns `true` when the device has a validated internet connection,
     * `false` otherwise (airplane mode, no SIM, captive portal, etc.).
     */
    val isConnected: Boolean
        get() {
            val network = connectivityManager.activeNetwork ?: return false
            val capabilities =
                connectivityManager.getNetworkCapabilities(network) ?: return false
            return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }
}


/**
 * Throws [LocationException] with [LocationError.NoInternetConnection]
 * immediately if the device is offline, before any SDK call is made.
 */
fun NetworkMonitor.checkNetwork() {
    if (!isConnected) throw LocationException(LocationError.NoInternetConnection)
}