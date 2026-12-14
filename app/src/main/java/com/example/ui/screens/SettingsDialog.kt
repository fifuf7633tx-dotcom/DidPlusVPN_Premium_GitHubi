package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.DidCardBackground
import com.example.ui.theme.DidCardBorder
import com.example.ui.theme.DidConnected
import com.example.ui.theme.DidError
import com.example.ui.theme.DidMainText
import com.example.ui.theme.DidNavyBackground
import com.example.ui.theme.DidPrimaryBlue
import com.example.ui.theme.DidSecondaryBlue
import com.example.ui.theme.DidSecondaryText

@Composable
fun SettingsDialog(
    autoReconnect: Boolean,
    notificationsEnabled: Boolean,
    onAutoReconnectChange: (Boolean) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onClearProfiles: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var showPrivacyPolicy by remember { mutableStateOf(false) }
    var showLicenses by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = DidNavyBackground,
            border = BorderStroke(1.dp, DidCardBorder),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 24.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Settings & Security",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = DidMainText
                        )
                        Text(
                            text = "Preferences & Compliance",
                            fontSize = 12.sp,
                            color = DidSecondaryText
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = DidSecondaryText)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Auto Reconnect Setting
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DidCardBackground),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DidCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, tint = DidSecondaryBlue)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("Auto-Reconnect", color = DidMainText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        Text("Automatically reconnect when network connection returns", color = DidSecondaryText, fontSize = 11.sp)
                                    }
                                }
                                Switch(
                                    checked = autoReconnect,
                                    onCheckedChange = onAutoReconnectChange,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = DidPrimaryBlue,
                                        uncheckedThumbColor = DidSecondaryText,
                                        uncheckedTrackColor = DidCardBorder
                                    )
                                )
                            }
                        }
                    }

                    // Persistent Notification Setting
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DidCardBackground),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DidCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Notifications, contentDescription = null, tint = DidSecondaryBlue)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("Tunnel Notification", color = DidMainText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        Text("Display active status and Disconnect action in notifications", color = DidSecondaryText, fontSize = 11.sp)
                                    }
                                }
                                Switch(
                                    checked = notificationsEnabled,
                                    onCheckedChange = onNotificationsChange,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = DidPrimaryBlue,
                                        uncheckedThumbColor = DidSecondaryText,
                                        uncheckedTrackColor = DidCardBorder
                                    )
                                )
                            }
                        }
                    }

                    // Clear Custom Profiles
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DidCardBackground),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DidCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = DidError)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("Reset Custom Profiles", color = DidMainText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        Text("Remove all imported .ovpn profiles, preserving default SoftEther server", color = DidSecondaryText, fontSize = 11.sp)
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        onClearProfiles()
                                        Toast.makeText(context, "Custom profiles cleared", Toast.LENGTH_SHORT).show()
                                    },
                                    border = BorderStroke(1.dp, DidError.copy(alpha = 0.5f))
                                ) {
                                    Text("Reset", color = DidError, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    // Privacy Policy
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DidCardBackground),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DidCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Policy, contentDescription = null, tint = DidSecondaryBlue)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Privacy & Data Routing Policy", color = DidMainText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "• Zero-Log Core: Did+VPN does not log or collect browsing activity, visited URLs, DNS queries, or user traffic payload.\n" +
                                           "• Direct Tunneling: Network packets are forwarded directly across the native TUN interface to your designated SoftEther VPN server (65.109.137.25).\n" +
                                           "• No Third-Party Analytics: No telemetry or ad tracking SDKs are bundled.\n" +
                                           "• Credentials Protection: SoftEther credentials and TLS private keys remain device-local and are never transmitted to external servers.",
                                    color = DidSecondaryText,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }

                    // Open Source Licenses
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DidCardBackground),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DidCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Info, contentDescription = null, tint = DidConnected)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Open Source Licenses & Architecture", color = DidMainText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "• OpenVPN 3 Core (libovpn3): Apache License 2.0\n" +
                                           "• VPNProtocols Engine: Apache License 2.0\n" +
                                           "• Android Open Source Project (VpnService): Apache License 2.0\n" +
                                           "• SoftEther VPN Server Compatibility: GPLv2 / Apache compatible\n" +
                                           "• Jetpack Compose & Kotlin: Apache License 2.0",
                                    color = DidSecondaryText,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }

                    // App Version Footer
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Did+VPN for Android", color = DidMainText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("Version 1.0.0 • Build API 26-36", color = DidSecondaryText, fontSize = 11.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = DidPrimaryBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("Close", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
