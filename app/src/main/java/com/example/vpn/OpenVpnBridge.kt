package com.example.vpn

import android.app.Application
import android.content.Context
import com.tim.basevpn.vpn.api.VpnClientApiHandle
import com.tim.basevpn.vpn.api.VpnClients
import com.tim.basevpn.vpn.api.VpnConfig
import com.tim.basevpn.vpn.api.VpnServiceWarmup
import com.tim.basevpn.vpn.api.initializeVpnLibrary
import com.tim.openvpn.OpenVpnProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Kotlin-to-Java bridge for the OpenVPN 3 native engine.
 * Wraps Coroutines Flow and suspend functions into thread-safe Java callback listeners.
 */
class OpenVpnBridge(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var clientHandle: VpnClientApiHandle? = null

    interface StateListener {
        fun onStateChanged(statusName: String, sinceMs: Long)
        fun onError(errorMessage: String)
    }

    interface ActionCallback {
        fun onResult(success: Boolean, error: String?)
    }

    companion object {
        @JvmStatic
        fun initialize(application: Application) {
            try {
                application.initializeVpnLibrary(descriptor = OpenVpnProtocol.descriptor)
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }

    fun initClient(listener: StateListener) {
        try {
            // Warm up VPN background service so IPC LocalSocket is ready
            VpnServiceWarmup.start(context, OpenVpnProtocol.descriptor)

            val handle = VpnClients.createAppScoped(context, OpenVpnProtocol.descriptor)
            clientHandle = handle
            scope.launch {
                try {
                    handle.api.observeState().collectLatest { vpnState ->
                        listener.onStateChanged(vpnState.status.name, vpnState.sinceMs)
                    }
                } catch (e: Throwable) {
                    listener.onError(e.message ?: "State observation failed")
                }
            }
        } catch (e: Throwable) {
            listener.onError(e.message ?: "Engine initialization failed")
        }
    }

    fun connect(rawConfig: String, callback: ActionCallback) {
        scope.launch {
            try {
                val api = clientHandle?.api
                if (api == null) {
                    callback.onResult(false, "OpenVPN client handle is not active")
                    return@launch
                }
                api.connect(VpnConfig(rawConfig), "UserConnect")
                callback.onResult(true, null)
            } catch (e: Throwable) {
                callback.onResult(false, e.message ?: "Tunnel start error")
            }
        }
    }

    fun disconnect(callback: ActionCallback) {
        scope.launch {
            try {
                val api = clientHandle?.api
                if (api != null) {
                    api.disconnect("UserDisconnect")
                }
                callback.onResult(true, null)
            } catch (e: Throwable) {
                callback.onResult(false, e.message ?: "Tunnel disconnect error")
            }
        }
    }

    fun close() {
        try {
            clientHandle?.close()
            clientHandle = null
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }
}
