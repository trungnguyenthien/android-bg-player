package com.example.bgplayer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val DrStrangeColorScheme = darkColorScheme(
    primary = Color(0xFFFF4D29), // Cam đỏ
    secondary = Color(0xFFFFB800), // Vàng
    tertiary = Color(0xFF2E86FF), // Blue
    background = Color(0xFF0A0B0F),
    surface = Color(0xFF14161F),
    surfaceVariant = Color(0xFF1E2130),
    onPrimary = Color.White,
    onSecondary = Color(0xFF14161F),
    onTertiary = Color.White,
    onBackground = Color(0xFFF2F3F7),
    onSurface = Color(0xFFF2F3F7)
)

@Composable
fun DrStrangeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DrStrangeColorScheme,
        content = content
    )
}
