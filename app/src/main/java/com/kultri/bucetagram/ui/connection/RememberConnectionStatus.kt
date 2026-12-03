package com.kultri.bucetagram.ui.connection

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.kultri.bucetagram.model.ConnectionStatus

@Composable
fun rememberConnectionStatus(): ConnectionStatus {
    val context = LocalContext.current
    val connectivityManager = remember(context) {
        context.getSystemService(ConnectivityManager::class.java)
    }
    var status by remember(connectivityManager) {
        mutableStateOf(connectivityManager.currentStatus())
    }

    DisposableEffect(connectivityManager) {
        val mainHandler = Handler(Looper.getMainLooper())

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                status = connectivityManager.currentStatus()
            }

            override fun onLost(network: Network) {
                status = ConnectionStatus.Connecting
            }

            override fun onUnavailable() {
                status = ConnectionStatus.Connecting
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities,
            ) {
                status = networkCapabilities.toConnectionStatus()
            }
        }

        status = connectivityManager.currentStatus()
        connectivityManager.registerDefaultNetworkCallback(callback, mainHandler)

        onDispose {
            connectivityManager.unregisterNetworkCallback(callback)
        }
    }

    return status
}

private fun ConnectivityManager.currentStatus(): ConnectionStatus {
    val network = activeNetwork ?: return ConnectionStatus.Connecting
    val capabilities = getNetworkCapabilities(network) ?: return ConnectionStatus.Connecting
    return capabilities.toConnectionStatus()
}

private fun NetworkCapabilities.toConnectionStatus(): ConnectionStatus =
    if (hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
        ConnectionStatus.Ready
    } else {
        ConnectionStatus.Connecting
    }
