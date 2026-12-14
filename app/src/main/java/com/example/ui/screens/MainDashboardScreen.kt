package com.example.ui.screens

import android.app.Activity
import android.net.Uri
import android.widget.Toast
import com.example.ads.AdMobManager
import com.example.ads.StartAppManager
import com.example.ads.WebAdManager
import com.example.ui.components.WebAdView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.DidBgTop
import com.example.ui.theme.DidBgBottom
import com.example.ui.theme.DidGold
import com.example.ui.theme.DidGlass
import com.example.ui.theme.DidGlassBorder
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.DidCardBackground
import com.example.ui.theme.DidCardBorder
import com.example.ui.theme.DidConnected
import com.example.ui.theme.DidConnecting
import com.example.ui.theme.DidError
import com.example.ui.theme.DidMainText
import com.example.ui.theme.DidNavyBackground
import com.example.ui.theme.DidPrimaryBlue
import com.example.ui.theme.DidSecondaryBlue
import com.example.ui.theme.DidSecondaryText
import com.example.ui.theme.DidWarning
import com.example.vpn.ServerProfile
import com.example.vpn.VpnConfigValidator
import com.example.vpn.VpnManager
import com.example.vpn.VpnStatus
import com.example.vpn.VpnTrafficStats
import java.io.BufferedReader
import java.io.InputStreamReader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboardScreen(
    vpnManager: VpnManager,
    activity: Activity
) {
    val context = LocalContext.current
    var currentStatus by remember { mutableStateOf(vpnManager.currentStatus) }
    var statusDetails by remember { mutableStateOf(vpnManager.statusDetails) }
    var activeServer by remember { mutableStateOf(vpnManager.activeServer) }
    var serverList by remember { mutableStateOf(vpnManager.serverProfiles) }
    var trafficStats by remember { mutableStateOf(vpnManager.currentTrafficStats) }
    var logs by remember { mutableStateOf(vpnManager.diagnosticLogs) }

    // Dialog sheets
    var showServerDialog by remember { mutableStateOf(false) }
    var showValidatorDialog by remember { mutableStateOf(false) }
    var showLogsDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showWebAdDialog by remember { mutableStateOf(false) }
    var activeAdUrl by remember { mutableStateOf(WebAdManager.DIRECT_LINK_URL) }
    var activeAdCountdown by remember { mutableIntStateOf(WebAdManager.DIRECT_LINK_COUNTDOWN_SECONDS) }
    var pendingWebAdProceedAction by remember { mutableStateOf<Runnable?>(null) }
    var adRefreshKey by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        WebAdManager.getInstance().setDialogListener { url, seconds, onDismiss ->
            activeAdUrl = url
            activeAdCountdown = seconds
            pendingWebAdProceedAction = onDismiss
            showWebAdDialog = true
        }
        onDispose {
            WebAdManager.getInstance().setDialogListener(null)
        }
    }

    // File picker launcher for .ovpn profiles
    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val reader = BufferedReader(InputStreamReader(inputStream))
                val sb = StringBuilder()
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    sb.append(line).append("\n")
                }
                reader.close()
                val configText = sb.toString()
                val report = VpnConfigValidator.validate(configText)

                val hostName = if (report.remoteHost.isNotEmpty() && report.remoteHost != "Unknown") report.remoteHost else "Imported-Server"
                val portNum = if (report.remotePort > 0) report.remotePort else 1194
                val proto = if (report.protocol.isNotEmpty()) report.protocol else "TCP"

                vpnManager.addCustomServer(
                    "Imported ($hostName)",
                    "Custom",
                    "UN",
                    hostName,
                    portNum,
                    proto,
                    configText
                )
                Toast.makeText(context, "Imported profile with $proto port $portNum", Toast.LENGTH_SHORT).show()
                showValidatorDialog = true
            } catch (e: Exception) {
                Toast.makeText(context, "Error importing file: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    DisposableEffect(vpnManager) {
        val listener = object : VpnManager.VpnListener {
            override fun onStatusChanged(status: VpnStatus, message: String) {
                currentStatus = status
                statusDetails = message
            }

            override fun onTrafficStatsUpdated(stats: VpnTrafficStats) {
                trafficStats = stats
            }

            override fun onServerProfilesChanged(profiles: List<ServerProfile>, selected: ServerProfile?) {
                serverList = profiles
                activeServer = selected
            }

            override fun onLogsUpdated(updatedLogs: List<String>) {
                logs = updatedLogs
            }
        }
        vpnManager.addListener(listener)
        onDispose {
            vpnManager.removeListener(listener)
        }
    }

    // Animations: pulse while transitioning, rotating sweep ring
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ringRotation"
    )

    val accent by animateColorAsState(
        targetValue = statusAccent(currentStatus),
        animationSpec = tween(600),
        label = "accent"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(DidBgTop, DidNavyBackground, DidBgBottom)
                )
            )
            .drawBehind {
                // Soft ambient glow that follows the connection state
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width / 2f, size.height * 0.30f),
                        radius = size.width * 0.95f
                    ),
                    radius = size.width * 0.95f,
                    center = Offset(size.width / 2f, size.height * 0.30f)
                )
            }
    ) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = DidMainText,
                    actionIconContentColor = DidMainText
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_vpn_logo),
                            contentDescription = "Did+VPN Logo",
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .border(
                                    1.dp,
                                    Brush.linearGradient(listOf(DidSecondaryBlue, DidPrimaryBlue)),
                                    RoundedCornerShape(11.dp)
                                )
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Did+",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    color = DidSecondaryBlue
                                )
                                Text(
                                    text = "VPN",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "PREMIUM",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.2.sp,
                                    color = DidGold,
                                    modifier = Modifier
                                        .border(1.dp, DidGold.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "SoftEther & OpenVPN Client",
                                fontSize = 11.sp,
                                color = DidSecondaryText
                            )
                        }
                    }
                },
                actions = {
                    TopBarAction(
                        icon = Icons.Default.Security,
                        description = "Config Validation",
                        tint = DidSecondaryBlue,
                        tag = "action_validator",
                        onClick = { showValidatorDialog = true }
                    )
                    TopBarAction(
                        icon = Icons.Default.Description,
                        description = "Connection Logs",
                        tint = DidSecondaryText,
                        tag = "action_logs",
                        onClick = { showLogsDialog = true }
                    )
                    TopBarAction(
                        icon = Icons.Default.Settings,
                        description = "Settings",
                        tint = DidSecondaryText,
                        tag = "action_settings",
                        onClick = { showSettingsDialog = true }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Status Pill
            StatusIndicatorBadge(currentStatus = currentStatus, accent = accent)

            Spacer(modifier = Modifier.height(18.dp))

            // Main Circular Connect / Disconnect Button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(250.dp)
            ) {
                // Layer 1: ambient halo
                Box(
                    modifier = Modifier
                        .size(250.dp)
                        .scale(if (currentStatus.isTransitioning) pulseScale else 1f)
                        .background(
                            Brush.radialGradient(
                                listOf(accent.copy(alpha = 0.38f), accent.copy(alpha = 0.08f), Color.Transparent)
                            ),
                            CircleShape
                        )
                )

                // Layer 2: outer ring (rotating sweep while connecting, static otherwise)
                Canvas(
                    modifier = Modifier
                        .size(214.dp)
                        .rotate(if (currentStatus.isTransitioning) ringRotation else 0f)
                ) {
                    val stroke = 3.dp.toPx()
                    val brush = if (currentStatus.isTransitioning) {
                        Brush.sweepGradient(
                            listOf(Color.Transparent, accent.copy(alpha = 0.2f), accent, Color.Transparent),
                            center = center
                        )
                    } else {
                        Brush.sweepGradient(
                            listOf(accent.copy(alpha = 0.15f), accent.copy(alpha = 0.75f), accent.copy(alpha = 0.15f)),
                            center = center
                        )
                    }
                    drawCircle(
                        brush = brush,
                        radius = (size.minDimension - stroke) / 2f,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }

                // Layer 3: thin inner decorative ring
                Box(
                    modifier = Modifier
                        .size(184.dp)
                        .border(1.dp, accent.copy(alpha = 0.25f), CircleShape)
                )

                // Layer 4: interactive power button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(158.dp)
                        .shadow(24.dp, CircleShape, ambientColor = accent, spotColor = accent)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = if (currentStatus == VpnStatus.DISCONNECTED) 0.18f else 0.85f),
                                    DidCardBackground
                                ),
                                radius = 260f
                            )
                        )
                        .border(
                            2.dp,
                            Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.25f))),
                            CircleShape
                        )
                        .clickable {
                            if (currentStatus == VpnStatus.CONNECTED) {
                                vpnManager.disconnectVpn()
                            } else if (currentStatus == VpnStatus.CONNECTING || currentStatus == VpnStatus.RECONNECTING) {
                                vpnManager.disconnectVpn()
                            } else {
                                StartAppManager.getInstance().showAdOnStartClick(activity) {
                                    vpnManager.startVpn(activity)
                                }
                            }
                        }
                        .testTag("vpn_power_button")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (currentStatus.isTransitioning) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = currentStatus.displayName.uppercase(),
                                color = Color.White,
                                fontSize = 11.sp,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.PowerSettingsNew,
                                contentDescription = "Toggle VPN",
                                tint = if (currentStatus.isConnected) Color.White else accent,
                                modifier = Modifier.size(50.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (currentStatus.isConnected) "DISCONNECT" else "CONNECT",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.5.sp
                            )
                        }
                    }
                }
            }

            // Status message line
            Text(
                text = statusDetails,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = DidSecondaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Selected Server Card
            ActiveServerCard(
                activeServer = activeServer,
                accent = accent,
                onSelectServerClicked = { showServerDialog = true },
                onTestReachability = { server ->
                    vpnManager.testServerReachability(server, null)
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Real Traffic Metrics Grid (2x2)
            TrafficStatsGrid(stats = trafficStats, isConnected = currentStatus.isConnected)

            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons Row (Import .ovpn, Validate Config)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        openDocumentLauncher.launch(arrayOf("*/*", "application/x-openvpn-profile"))
                    },
                    border = BorderStroke(1.dp, DidPrimaryBlue.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DidSecondaryBlue),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("btn_import_ovpn")
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import .ovpn", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = { showValidatorDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = DidGlass),
                    border = BorderStroke(1.dp, DidGlassBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("btn_validate_config")
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = DidSecondaryBlue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Verify Config", fontSize = 12.sp, color = DidMainText, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Sponsored Ad Banner (Adsterra / Web Ad 160x600 format)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(DidGlass)
                    .border(1.dp, glassBorderBrush(), RoundedCornerShape(22.dp))
                    .padding(14.dp)
                    .testTag("card_sponsored_web_ad"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "SPONSORED",
                            color = DidGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            modifier = Modifier
                                .background(DidGold.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Did+VPN Partner Network",
                            color = DidSecondaryText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    IconButton(
                        onClick = { adRefreshKey++ },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh Ad",
                            tint = DidSecondaryText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF070B16))
                        .border(BorderStroke(1.dp, DidCardBorder), RoundedCornerShape(14.dp))
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    key(adRefreshKey) {
                        WebAdView(
                            widthDp = WebAdManager.AD_WIDTH,
                            heightDp = WebAdManager.AD_HEIGHT
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Open Direct Link Ad button (10-second timer)
                Button(
                    onClick = {
                        WebAdManager.getInstance().showDirectLinkAd(activity, null)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(listOf(DidPrimaryBlue, DidSecondaryBlue)))
                        .testTag("btn_open_direct_link_ad")
                ) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ওপেন লিংক অ্যাড (১০ সেকেন্ড টাইমার)",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
    }


    // Modal dialogs
    if (showServerDialog) {
        ServerSelectionDialog(
            servers = serverList,
            selectedServer = activeServer,
            onSelect = { server ->
                vpnManager.selectServer(server)
                showServerDialog = false
            },
            onTestReachability = { server ->
                vpnManager.testServerReachability(server, null)
            },
            onAddCustom = { name, host, port, proto, ovpn ->
                vpnManager.addCustomServer(name, "Custom", "UN", host, port, proto, ovpn)
            },
            onDelete = { server ->
                vpnManager.deleteServer(server)
            },
            onDismiss = { showServerDialog = false }
        )
    }

    if (showValidatorDialog) {
        ConfigValidationDialog(
            serverProfile = activeServer,
            onDismiss = { showValidatorDialog = false },
            onSaveCredentials = { user, pass ->
                activeServer?.username = user
                activeServer?.password = pass
                vpnManager.addLog("Configured SoftEther credentials for user: $user")
            },
            onTestReachability = {
                activeServer?.let { vpnManager.testServerReachability(it, null) }
            }
        )
    }

    if (showLogsDialog) {
        LogsDialog(
            logs = logs,
            onClear = {
                vpnManager.addLog("Logs reset by user.")
            },
            onDismiss = { showLogsDialog = false }
        )
    }

    if (showSettingsDialog) {
        SettingsDialog(
            autoReconnect = vpnManager.isAutoReconnect,
            notificationsEnabled = vpnManager.isNotificationsEnabled,
            onAutoReconnectChange = { vpnManager.isAutoReconnect = it },
            onNotificationsChange = { vpnManager.isNotificationsEnabled = it },
            onClearProfiles = { vpnManager.clearCustomProfiles() },
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showWebAdDialog) {
        WebAdDialog(
            adUrl = activeAdUrl,
            totalSeconds = activeAdCountdown,
            onDismiss = {
                showWebAdDialog = false
                val action = pendingWebAdProceedAction
                pendingWebAdProceedAction = null
                action?.run()
            }
        )
    }
}

// ───────────────────────── Premium design helpers ─────────────────────────

/** Accent colour that represents the current tunnel state. */
internal fun statusAccent(status: VpnStatus): Color = when (status) {
    VpnStatus.CONNECTED -> DidConnected
    VpnStatus.CONNECTING -> DidPrimaryBlue
    VpnStatus.RECONNECTING -> DidSecondaryBlue
    VpnStatus.DISCONNECTING, VpnStatus.PERMISSION_REQUIRED -> DidWarning
    else -> if (status.isError) DidError else DidPrimaryBlue
}

/** Subtle top-lit gradient border used by glass cards. */
private fun glassBorderBrush(): Brush = Brush.verticalGradient(
    listOf(DidGlassBorder.copy(alpha = 0.9f), DidGlassBorder.copy(alpha = 0.15f))
)

/** Converts an ISO-3166 alpha-2 code to a flag emoji (globe for unknown / custom). */
private fun flagEmoji(countryCode: String?): String {
    val cc = countryCode?.trim()?.uppercase()
    if (cc == null || cc.length != 2 || !cc.all { it in 'A'..'Z' } || cc == "UN" || cc == "XX") {
        return "🌐"
    }
    val first = 0x1F1E6 + (cc[0] - 'A')
    val second = 0x1F1E6 + (cc[1] - 'A')
    return String(Character.toChars(first)) + String(Character.toChars(second))
}

@Composable
private fun TopBarAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .padding(horizontal = 2.dp)
            .size(40.dp)
            .background(DidGlass, CircleShape)
            .border(1.dp, DidGlassBorder.copy(alpha = 0.6f), CircleShape)
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun StatusIndicatorBadge(currentStatus: VpnStatus, accent: Color = statusAccent(currentStatus)) {
    val dotAlpha by rememberInfiniteTransition(label = "dot").animateFloat(
        initialValue = 1f,
        targetValue = if (currentStatus.isTransitioning || currentStatus.isConnected) 0.35f else 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "dotAlpha"
    )

    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = dotAlpha))
            )
            Spacer(modifier = Modifier.width(9.dp))
            Text(
                text = currentStatus.displayName.uppercase(),
                color = accent,
                fontSize = 12.sp,
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
fun ActiveServerCard(
    activeServer: ServerProfile?,
    accent: Color,
    onSelectServerClicked: () -> Unit,
    onTestReachability: (ServerProfile) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(listOf(DidGlass, DidCardBackground.copy(alpha = 0.55f)))
            )
            .border(1.dp, glassBorderBrush(), RoundedCornerShape(22.dp))
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TARGET SERVER",
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = DidSecondaryBlue,
                letterSpacing = 1.5.sp
            )
            Text(
                text = activeServer?.protocol ?: "TCP",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = DidMainText,
                modifier = Modifier
                    .background(accent.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(DidPrimaryBlue.copy(alpha = 0.35f), DidSecondaryBlue.copy(alpha = 0.12f))
                            ),
                            RoundedCornerShape(14.dp)
                        )
                        .border(1.dp, DidPrimaryBlue.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                ) {
                    Text(text = flagEmoji(activeServer?.countryCode), fontSize = 22.sp)
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Text(
                        text = activeServer?.name ?: "No Server Selected",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = DidMainText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${activeServer?.host ?: "0.0.0.0"}:${activeServer?.port ?: 110}",
                        fontSize = 12.sp,
                        color = DidSecondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Change Server Button
            Button(
                onClick = onSelectServerClicked,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DidPrimaryBlue.copy(alpha = 0.18f)),
                border = BorderStroke(1.dp, DidPrimaryBlue.copy(alpha = 0.6f)),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.testTag("btn_change_server")
            ) {
                Text("Change", fontSize = 12.sp, color = DidSecondaryBlue, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Reachability Ping indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0A1022), RoundedCornerShape(12.dp))
                .border(1.dp, DidCardBorder.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                val pingColor = when {
                    activeServer?.pingMs != null && activeServer.pingMs > 0 -> DidConnected
                    activeServer?.pingMs == -2 -> DidError
                    else -> DidSecondaryText
                }
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(pingColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = activeServer?.statusMessage ?: "Ready",
                    fontSize = 12.sp,
                    color = DidMainText,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "Test Reachability",
                fontSize = 11.sp,
                color = DidSecondaryBlue,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        if (activeServer != null) {
                            onTestReachability(activeServer)
                        }
                    }
                    .padding(6.dp)
            )
        }
    }
}

@Composable
fun TrafficStatsGrid(stats: VpnTrafficStats, isConnected: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard(
                icon = Icons.Default.Timer,
                iconTint = DidSecondaryBlue,
                label = "DURATION",
                value = if (isConnected) stats.formattedDuration else "00:00:00",
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                icon = Icons.Default.Speed,
                iconTint = DidConnected,
                label = "DOWNLOAD RATE",
                value = if (isConnected) stats.formattedRxSpeed else "0 B/s",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard(
                icon = Icons.Default.CloudDownload,
                iconTint = DidConnected,
                label = "DATA RECEIVED",
                value = stats.formattedRx,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                icon = Icons.Default.CloudUpload,
                iconTint = DidPrimaryBlue,
                label = "DATA SENT",
                value = stats.formattedTx,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun MetricCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(DidGlass)
            .border(1.dp, glassBorderBrush(), RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .background(iconTint.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = DidSecondaryText,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = DidMainText,
            maxLines = 1
        )
    }
}
