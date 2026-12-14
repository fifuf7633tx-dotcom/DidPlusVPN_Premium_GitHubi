package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ads.StartAppManager
import com.example.ui.screens.MainDashboardScreen
import com.example.ui.theme.DidPlusVpnTheme
import com.example.vpn.VpnManager
import com.example.vpn.VpnNotificationHelper

class MainActivity : ComponentActivity() {

    private val vpnManager by lazy { VpnManager.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        handleIntent(intent)

        setContent {
            DidPlusVpnTheme {
                MainDashboardScreen(
                    vpnManager = vpnManager,
                    activity = this
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Show Start.io ad whenever entering the app
        StartAppManager.getInstance().showAppOpenAd(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent != null && VpnNotificationHelper.ACTION_DISCONNECT == intent.action) {
            vpnManager.disconnectVpn()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 100) {
            if (resultCode == RESULT_OK) {
                vpnManager.addLog("Android VpnService permission approved by user.")
                vpnManager.startVpn(this)
            } else {
                vpnManager.addLog("Android VpnService permission was not granted.")
            }
        }
    }
}
