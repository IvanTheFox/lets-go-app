package com.app.lets_go_app.model

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

class MockedDatabaseResolver(
    context: Context,
    private val serviceType: String = "_http._tcp.",
    private val serviceName: String = "lets-go-app-server",
    private val timeoutMillis: Long = 10_000,
) {

    private val nsdManager =
        context.applicationContext.getSystemService(Context.NSD_SERVICE) as NsdManager

    private val _baseUrl = MutableStateFlow<String?>(null)
    val baseUrl: StateFlow<String?> = _baseUrl.asStateFlow()

    private val resolveListener = object : NsdManager.ResolveListener {
        override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) { }

        override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
            val host = serviceInfo.host.hostAddress ?: return
            // Idempotent: emitting the same value is a no-op for StateFlow collectors.
            _baseUrl.value = "http://$host:${serviceInfo.port}"
        }
    }

    private val discoveryListener = object : NsdManager.DiscoveryListener {
        override fun onDiscoveryStarted(regType: String) {}
        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
        override fun onDiscoveryStopped(serviceType: String) {}

        override fun onServiceFound(serviceInfo: NsdServiceInfo) {
            if (serviceInfo.serviceName == serviceName) {
                nsdManager.resolveService(serviceInfo, resolveListener)
            }
        }

        override fun onServiceLost(serviceInfo: NsdServiceInfo) {
            if (serviceInfo.serviceName == serviceName) {
                _baseUrl.value = null          // invalidate
                start()                        // keep listening for it to come back
            }
        }
    }

    fun start() {
        nsdManager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
    }

    /** Call when the app no longer needs the server (e.g. ViewModel.onCleared). */
    fun stop() {
        runCatching { nsdManager.stopServiceDiscovery(discoveryListener) }
    }

    suspend fun awaitBaseUrl(): String =
        withTimeoutOrNull(timeoutMillis.milliseconds) {
            _baseUrl.filterNotNull().first()
        } ?: throw IllegalStateException(
            "Server '$serviceName' ($serviceType) not found within ${timeoutMillis}ms"
        )
}