package com.app.lets_go_app.model.url_providers

import android.content.Context
import android.net.nsd.DiscoveryRequest
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.ext.SdkExtensions
import androidx.annotation.RequiresExtension
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

class MockoonUrlProvider(private val context: Context) : IUrlProvider {
    private val nsdManager = context.applicationContext.getSystemService(NsdManager::class.java)
    private val _url = MutableStateFlow<String?>(null)
    private var _serviceSelected = false

    @RequiresExtension(extension = Build.VERSION_CODES.TIRAMISU, version = 22)
    suspend fun showServicePicker() {
        _serviceSelected = false
        val nsd = nsdManager ?: return
        val discoveryRequest = DiscoveryRequest.Builder("_http._tcp")
            .setFlags(DiscoveryRequest.FLAG_SHOW_PICKER)
            .build()

        nsd.registerServiceInfoCallback(discoveryRequest, context.mainExecutor, object : NsdManager.ServiceInfoCallback {
            override fun onServiceUpdated(serviceInfo: NsdServiceInfo) {
                _serviceSelected = true
                _url.update { "${serviceInfo.host}:${serviceInfo.port}".replace("/", "") }
            }

            override fun onServiceLost() {
                _url.update { null }
            }

            override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) {
                _url.update { null }
            }

            override fun onServiceInfoCallbackUnregistered() {
                if (!_serviceSelected)
                    _url.update { null }
            }
        })
    }

    override suspend fun awaitUrl(): String? {
        if (_url.value == null && SdkExtensions.getExtensionVersion(Build.VERSION_CODES.TIRAMISU) >= 22) {
            showServicePicker()
        }

        val url = _url.first { it != null }
        return url
    }
}