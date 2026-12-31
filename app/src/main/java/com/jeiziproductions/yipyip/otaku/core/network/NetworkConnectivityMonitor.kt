package com.jeiziproductions.yipyip.otaku.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight, lifecycle-safe ConnectivityManager observer tracking real validated
 * internet availability without polling or treating unvalidated Wi-Fi as online.
 */
class NetworkConnectivityMonitor(context: Context) {

    private val cm = (context.applicationContext ?: context)
        .getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _isOnline = MutableStateFlow(checkCurrentlyValidated())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private var registered = false

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = checkCurrentlyValidated()
        }

        override fun onLost(network: Network) {
            _isOnline.value = checkCurrentlyValidated()
        }

        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            _isOnline.value = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }
    }

    fun start() {
        val manager = cm ?: return
        if (registered) return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching {
            manager.registerNetworkCallback(request, callback)
            registered = true
            _isOnline.value = checkCurrentlyValidated()
        }.onFailure { error ->
            Log.w(TAG, "Failed to register network callback: ${error.javaClass.simpleName}")
        }
    }

    fun stop() {
        val manager = cm ?: return
        if (!registered) return
        runCatching {
            manager.unregisterNetworkCallback(callback)
        }.onFailure { error ->
            Log.w(TAG, "Failed to unregister network callback: ${error.javaClass.simpleName}")
        }
        registered = false
    }

    private fun checkCurrentlyValidated(): Boolean {
        val manager = cm ?: return true
        return runCatching {
            val active = manager.activeNetwork ?: return@runCatching false
            val caps = manager.getNetworkCapabilities(active) ?: return@runCatching false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }.getOrDefault(true)
    }

    private companion object {
        const val TAG = "NetworkMonitor"
    }
}
