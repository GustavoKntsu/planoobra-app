package com.example.planoobra.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.Closeable

/**
 * Abstração para observar o estado de conectividade com a internet.
 * Facilita testes unitários com implementações Fake sem depender do Android Framework.
 */
interface ConnectivityMonitor {
    val isOnline: StateFlow<Boolean>
    fun isCurrentlyOnline(): Boolean
}

/**
 * Monitor de conectividade baseado em [ConnectivityManager.NetworkCallback].
 * Rastreia redes ativas com capacidade de internet validada.
 */
class AndroidConnectivityMonitor(context: Context) : ConnectivityMonitor, Closeable {

    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val redesConectadas = mutableSetOf<Network>()
    private val _isOnline = MutableStateFlow(verificarConectividadeAtual())
    override val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            synchronized(redesConectadas) {
                redesConectadas.add(network)
                _isOnline.value = true
            }
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
            val valida = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            synchronized(redesConectadas) {
                if (valida) {
                    redesConectadas.add(network)
                } else {
                    redesConectadas.remove(network)
                }
                _isOnline.value = redesConectadas.isNotEmpty()
            }
        }

        override fun onLost(network: Network) {
            synchronized(redesConectadas) {
                redesConectadas.remove(network)
                _isOnline.value = redesConectadas.isNotEmpty() || verificarConectividadeAtual()
            }
        }

        override fun onUnavailable() {
            synchronized(redesConectadas) {
                redesConectadas.clear()
                _isOnline.value = false
            }
        }
    }

    init {
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching {
            connectivityManager.registerNetworkCallback(request, networkCallback)
        }
    }

    override fun isCurrentlyOnline(): Boolean = verificarConectividadeAtual()

    private fun verificarConectividadeAtual(): Boolean {
        val activeNetwork = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    override fun close() {
        runCatching {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        }
    }
}
