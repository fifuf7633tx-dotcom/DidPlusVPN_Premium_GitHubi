package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ads.WebAdManager
import com.example.ui.theme.DidCardBackground
import com.example.ui.theme.DidCardBorder
import com.example.ui.theme.DidConnected
import com.example.ui.theme.DidMainText
import com.example.ui.theme.DidNavyBackground
import com.example.ui.theme.DidPrimaryBlue
import com.example.ui.theme.DidSecondaryBlue
import com.example.ui.theme.DidSecondaryText
import kotlinx.coroutines.delay

/**
 * Direct Link Ad Dialog:
 * - Loads CPM Link in full-screen WebView (https://www.profitableratecpmnetwork.com/wgcvy27fcr?key=8a593fa490993aa09b5abcdbceae7cd6)
 * - 10-second countdown timer
 * - Cross button ('✕' / কোরাস বাটন) appears after 10 seconds
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebAdDialog(
    adUrl: String = WebAdManager.DIRECT_LINK_URL,
    totalSeconds: Int = WebAdManager.DIRECT_LINK_COUNTDOWN_SECONDS,
    onDismiss: () -> Unit
) {
    var countdown by remember { mutableIntStateOf(totalSeconds) }
    var webPageLoading by remember { mutableStateOf(true) }
    var webViewRef: WebView? by remember { mutableStateOf(null) }
    val context = LocalContext.current

    // 10-second countdown timer
    LaunchedEffect(Unit) {
        while (countdown > 0) {
            delay(1000L)
            countdown--
        }
    }

    // Handle physical back press: only allowed after 10 seconds
    BackHandler(enabled = true) {
        if (countdown <= 0) {
            onDismiss()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                webViewRef?.stopLoading()
                webViewRef?.destroy()
                webViewRef = null
            } catch (ignored: Exception) {}
        }
    }

    Dialog(
        onDismissRequest = {
            if (countdown <= 0) {
                onDismiss()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = (countdown <= 0),
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = DidNavyBackground
        ) {
            Box(modifier = Modifier.fillMaxSize()) {

                // Full-screen WebView displaying the ad link
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 70.dp, bottom = if (countdown <= 0) 70.dp else 0.dp),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setBackgroundColor(android.graphics.Color.WHITE)

                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                databaseEnabled = true
                                loadWithOverviewMode = true
                                useWideViewPort = true
                                mediaPlaybackRequiresUserGesture = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                setSupportMultipleWindows(false)
                            }

                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    super.onPageStarted(view, url, favicon)
                                    webPageLoading = true
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    webPageLoading = false
                                }

                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                    val targetUrl = request?.url?.toString() ?: return false
                                    if (targetUrl.startsWith("intent:") || targetUrl.startsWith("market:")) {
                                        try {
                                            val intent = Intent.parseUri(targetUrl, Intent.URI_INTENT_SCHEME)
                                            ctx.startActivity(intent)
                                            return true
                                        } catch (e: Exception) {
                                            return true
                                        }
                                    }
                                    return false
                                }
                            }

                            loadUrl(adUrl)
                            webViewRef = this
                        }
                    },
                    update = { view ->
                        webViewRef = view
                    }
                )

                // Web Page Loading Spinner
                if (webPageLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 70.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = DidCardBackground.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, DidPrimaryBlue.copy(alpha = 0.5f)),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(
                                    color = DidSecondaryBlue,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "বিজ্ঞাপন লোড হচ্ছে...",
                                    color = DidMainText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Top Header Overlay Bar (Floating over ad)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    color = DidNavyBackground.copy(alpha = 0.95f),
                    shadowElevation = 8.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left: Sponsor Badge
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = DidPrimaryBlue.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, DidSecondaryBlue.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = DidSecondaryBlue,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "SPONSORED",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.5.sp
                                        )
                                    }
                                }
                            }

                            // Middle: Countdown Timer display
                            if (countdown > 0) {
                                Surface(
                                    color = DidCardBackground,
                                    shape = RoundedCornerShape(20.dp),
                                    border = BorderStroke(1.dp, DidPrimaryBlue.copy(alpha = 0.4f)),
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "ক্লোজ হবে: ",
                                            color = DidSecondaryText,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Normal
                                        )
                                        Text(
                                            text = "$countdown সেকেন্ড",
                                            color = DidConnected,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "বিজ্ঞাপন সম্পন্ন হয়েছে",
                                    color = DidConnected,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Right: Cross Button ('✕' / কোরাস বাটন)
                            // "কোরাস বাটন ১০ সেকেন্ড পরে আসবে টাইমার কাউন্ট হবে"
                            if (countdown > 0) {
                                // While timer is active, display the circular timer countdown badge (no cross button yet)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1E2840))
                                        .border(2.dp, DidSecondaryBlue.copy(alpha = 0.6f), CircleShape)
                                ) {
                                    Text(
                                        text = "$countdown",
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            } else {
                                // Exactly after 10 seconds, the CROSS BUTTON ('✕' / কোরাস বাটন) appears!
                                AnimatedVisibility(
                                    visible = (countdown <= 0),
                                    enter = fadeIn() + scaleIn()
                                ) {
                                    IconButton(
                                        onClick = onDismiss,
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(0xFFE53935), Color(0xFFFF5252))
                                                )
                                            )
                                            .border(2.dp, Color.White, CircleShape)
                                            .testTag("btn_close_link_ad_cross")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "কোরাস বাটন (Close Ad)",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Countdown Progress Bar line
                        val progressFraction = (totalSeconds - countdown).toFloat() / totalSeconds.toFloat()
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp),
                            color = if (countdown <= 0) DidConnected else DidSecondaryBlue,
                            trackColor = Color(0x332878FF)
                        )
                    }
                }

                // Bottom Floating Action Button (Only appears after 10 seconds)
                if (countdown <= 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, DidNavyBackground.copy(alpha = 0.95f))
                                )
                            )
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DidPrimaryBlue
                            ),
                            shape = RoundedCornerShape(14.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 420.dp)
                                .height(52.dp)
                                .testTag("btn_continue_after_ad")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "কোরাস বাটন — Skip & Continue (✕)",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
