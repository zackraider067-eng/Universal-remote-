package com.universalir.remote.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val RemoteColorScheme = darkColorScheme(
    primary = Color(0xFF70B7FF),
    onPrimary = Color(0xFF06213A),
    secondary = Color(0xFF8EDBC5),
    background = Color(0xFF0B1220),
    surface = Color(0xFF141F30),
    surfaceVariant = Color(0xFF202E42),
    onBackground = Color(0xFFF2F6FC),
    onSurface = Color(0xFFF2F6FC)
)

@Composable
fun UniversalIRTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RemoteColorScheme,
        content = content
    )
}
