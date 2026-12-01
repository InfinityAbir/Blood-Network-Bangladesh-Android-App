package com.bloodnetwork.bangladesh.ui.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Live "is the phone online?" state. Every screen depends on the server, so the app shows a
 * banner while offline instead of letting screens sit on spinners or show raw network errors.
 */
@Composable
fun rememberIsOnline(): State<Boolean> {
    val context = LocalContext.current.applicationContext
    val cm = remember { context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager }
    val state = remember { mutableStateOf(isOnlineNow(cm)) }

    DisposableEffect(cm) {
        // Follows the *default* network: lost = offline, and online only once Android has checked
        // the connection really reaches the internet (VALIDATED). Re-reading activeNetwork inside
        // onLost was racy - it could still return the network being lost, so the banner never showed.
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onLost(network: Network) { state.value = false }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                state.value = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }
        }
        runCatching { cm.registerDefaultNetworkCallback(callback) }
        onDispose { runCatching { cm.unregisterNetworkCallback(callback) } }
    }
    return state
}

private fun isOnlineNow(cm: ConnectivityManager): Boolean {
    val caps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) } ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}
