package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DidColorScheme = darkColorScheme(
    primary = DidPrimaryBlue,
    onPrimary = Color.White,
    secondary = DidSecondaryBlue,
    onSecondary = Color.White,
    background = DidNavyBackground,
    onBackground = DidMainText,
    surface = DidCardBackground,
    onSurface = DidMainText,
    surfaceVariant = DidCardBorder,
    onSurfaceVariant = DidSecondaryText,
    error = DidError,
    onError = Color.White
)

@Composable
fun DidPlusVpnTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DidColorScheme,
        typography = Typography,
        content = content
    )
}
