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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
import com.example.ui.theme.DidWarning
import com.example.vpn.ServerProfile
import com.example.vpn.VpnConfigValidator

@Composable
fun ConfigValidationDialog(
    serverProfile: ServerProfile?,
    onDismiss: () -> Unit,
    onSaveCredentials: (String, String) -> Unit,
    onTestReachability: () -> Unit
) {
    val report = remember(serverProfile?.rawOvpnConfig) {
        VpnConfigValidator.validate(serverProfile?.rawOvpnConfig ?: "")
    }

    var username by remember { mutableStateOf(serverProfile?.username ?: "") }
    var password by remember { mutableStateOf(serverProfile?.password ?: "") }
    var showRawConfig by remember { mutableStateOf(false) }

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
                .padding(vertical = 20.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Security,
                            contentDescription = null,
                            tint = DidSecondaryBlue,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Profile & Security Audit",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = DidMainText
                            )
                            Text(
                                text = serverProfile?.name ?: "Current Profile",
                                fontSize = 12.sp,
                                color = DidSecondaryText
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = DidSecondaryText)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Overall Validation Banner
                val bannerColor = if (report.isValid) DidConnected else DidError
                Surface(
                    color = bannerColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (report.isValid) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = bannerColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (report.isValid) "Profile Syntax & Cryptography Valid" else "Profile Verification Failed",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = bannerColor
                            )
                            Text(
                                text = if (report.isValid)
                                    "Ready for tunnel handshake. Server verification active."
                                else
                                    "Critical directives or CA certificates are missing.",
                                fontSize = 11.sp,
                                color = DidSecondaryText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Detailed Checklist
                LazyColumn(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(report.items) { item ->
                        val itemColor = when (item.severity) {
                            VpnConfigValidator.Severity.OK -> DidConnected
                            VpnConfigValidator.Severity.WARNING -> DidWarning
                            VpnConfigValidator.Severity.ERROR -> DidError
                            VpnConfigValidator.Severity.INFO -> DidSecondaryBlue
                        }
                        val itemIcon = when (item.severity) {
                            VpnConfigValidator.Severity.OK -> Icons.Default.CheckCircle
                            VpnConfigValidator.Severity.WARNING -> Icons.Default.Warning
                            VpnConfigValidator.Severity.ERROR -> Icons.Default.Warning
                            VpnConfigValidator.Severity.INFO -> Icons.Default.Info
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = DidCardBackground),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, DidCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = itemIcon,
                                    contentDescription = null,
                                    tint = itemColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = item.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DidMainText
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = item.detail,
                                        fontSize = 11.sp,
                                        color = DidSecondaryText,
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }
                    }

                    // SoftEther User Authentication Box
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF131D33)),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DidPrimaryBlue.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "SoftEther User Authentication (auth-user-pass)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DidSecondaryBlue
                                )
                                Text(
                                    text = "If your SoftEther server virtual HUB uses password authentication instead of client certificates, save user credentials here.",
                                    fontSize = 11.sp,
                                    color = DidSecondaryText,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = it },
                                    label = { Text("SoftEther Username") },
                                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = DidSecondaryBlue) },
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
                                    value = password,
                                    onValueChange = { password = it },
                                    label = { Text("SoftEther Password") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = DidSecondaryBlue) },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = DidMainText,
                                        unfocusedTextColor = DidMainText,
                                        focusedBorderColor = DidPrimaryBlue,
                                        unfocusedBorderColor = DidCardBorder
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Button(
                                    onClick = { onSaveCredentials(username, password) },
                                    colors = ButtonDefaults.buttonColors(containerColor = DidPrimaryBlue),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Save SoftEther Credentials", fontSize = 12.sp, color = Color.White)
                                }
                            }
                        }
                    }

                    // Raw config viewer toggle
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DidCardBackground),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, DidCardBorder),
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Raw Configuration (.ovpn)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DidMainText
                                    )
                                    Text(
                                        text = if (showRawConfig) "Hide" else "Show Full Text",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DidSecondaryBlue,
                                        modifier = Modifier.clickable { showRawConfig = !showRawConfig }
                                    )
                                }

                                if (showRawConfig) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFF090E1A), RoundedCornerShape(6.dp))
                                            .padding(10.dp)
                                    ) {
                                        Text(
                                            text = serverProfile?.rawOvpnConfig ?: "",
                                            fontSize = 10.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = DidSecondaryText,
                                            lineHeight = 14.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onTestReachability,
                        border = BorderStroke(1.dp, DidSecondaryBlue),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.NetworkCheck, contentDescription = null, tint = DidSecondaryBlue, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test Ping", fontSize = 12.sp, color = DidSecondaryBlue)
                    }

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = DidPrimaryBlue),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Done", fontSize = 12.sp, color = Color.White)
                    }
                }
            }
        }
    }
}
