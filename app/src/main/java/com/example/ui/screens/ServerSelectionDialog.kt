package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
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
import com.example.vpn.ServerProfile

@Composable
fun ServerSelectionDialog(
    servers: List<ServerProfile>,
    selectedServer: ServerProfile?,
    onSelect: (ServerProfile) -> Unit,
    onTestReachability: (ServerProfile) -> Unit,
    onAddCustom: (String, String, Int, String, String) -> Unit,
    onDelete: (ServerProfile) -> Unit,
    onDismiss: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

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
                            text = "Server Selection",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = DidMainText
                        )
                        Text(
                            text = "SoftEther & OpenVPN Endpoints",
                            fontSize = 12.sp,
                            color = DidSecondaryText
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = DidSecondaryText)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Server List
                LazyColumn(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(servers) { server ->
                        val isSelected = selectedServer?.id == server.id
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) Color(0xFF192542) else DidCardBackground
                            ),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) DidPrimaryBlue else DidCardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(server) }
                                .testTag("server_item_${server.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    // Flag icon
                                    Surface(
                                        color = DidPrimaryBlue.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = if (server.countryCode == "DE") "🇩🇪" else "🌐",
                                                fontSize = 18.sp
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column {
                                        Text(
                                            text = server.name,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DidMainText
                                        )
                                        Text(
                                            text = "${server.host}:${server.port} • ${server.protocol}",
                                            fontSize = 12.sp,
                                            color = DidSecondaryText
                                        )
                                        if (server.statusMessage.isNotEmpty()) {
                                            Text(
                                                text = server.statusMessage,
                                                fontSize = 11.sp,
                                                color = if (server.pingMs > 0) DidConnected else if (server.pingMs == -2) DidError else DidSecondaryBlue,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onTestReachability(server) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.NetworkCheck,
                                            contentDescription = "Test Ping",
                                            tint = DidSecondaryBlue,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    if (server.isCustom) {
                                        IconButton(
                                            onClick = { onDelete(server) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete",
                                                tint = DidError,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(DidConnected),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Add Custom Server Button
                OutlinedButton(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, DidPrimaryBlue),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = DidSecondaryBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Custom Server Endpoint", color = DidSecondaryBlue, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showAddDialog) {
        AddCustomServerDialog(
            onAdd = { name, host, port, proto, ovpn ->
                onAddCustom(name, host, port, proto, ovpn)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

@Composable
fun AddCustomServerDialog(
    onAdd: (String, String, Int, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var portText by remember { mutableStateOf("110") }
    var protocol by remember { mutableStateOf("TCP") }
    var ovpnText by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = DidNavyBackground,
            border = BorderStroke(1.dp, DidCardBorder),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Add Custom Server", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = DidMainText)
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Server Label") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = DidMainText,
                        unfocusedTextColor = DidMainText,
                        focusedBorderColor = DidPrimaryBlue,
                        unfocusedBorderColor = DidCardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("Host or IP Address") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = DidMainText,
                        unfocusedTextColor = DidMainText,
                        focusedBorderColor = DidPrimaryBlue,
                        unfocusedBorderColor = DidCardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = portText,
                        onValueChange = { portText = it },
                        label = { Text("Port") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = DidMainText,
                            unfocusedTextColor = DidMainText,
                            focusedBorderColor = DidPrimaryBlue,
                            unfocusedBorderColor = DidCardBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = protocol,
                        onValueChange = { protocol = it },
                        label = { Text("Proto") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = DidMainText,
                            unfocusedTextColor = DidMainText,
                            focusedBorderColor = DidPrimaryBlue,
                            unfocusedBorderColor = DidCardBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text("Cancel", color = DidSecondaryText)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val port = portText.toIntOrNull() ?: 110
                            val minimalOvpn = if (ovpnText.isNotEmpty()) ovpnText else
                                "dev tun\nproto ${protocol.lowercase()}\nremote $host $port\nclient\nnobind\npersist-key\npersist-tun\n"
                            onAdd(if (name.isNotEmpty()) name else host, host, port, protocol, minimalOvpn)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DidPrimaryBlue)
                    ) {
                        Text("Add Server", color = Color.White)
                    }
                }
            }
        }
    }
}
