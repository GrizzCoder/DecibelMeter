package com.example.decibelmeter.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// 深色精密仪器风格色板
val InstrumentBackground = Color(0xFF0B0F14)
val InstrumentSurface = Color(0xFF131A22)
val InstrumentSurfaceVariant = Color(0xFF1B2430)
val InstrumentOutline = Color(0xFF2B3748)

val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)

// 语义化状态色：安全绿 / 提醒黄 / 警告红
val SafeGreen = Color(0xFF22C55E)
val CautionAmber = Color(0xFFF59E0B)
val DangerRed = Color(0xFFEF4444)

private val DecibelDarkColorScheme = darkColorScheme(
    primary = SafeGreen,
    onPrimary = Color(0xFF052E16),
    secondary = CautionAmber,
    error = DangerRed,
    background = InstrumentBackground,
    onBackground = TextPrimary,
    surface = InstrumentSurface,
    onSurface = TextPrimary,
    surfaceVariant = InstrumentSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = InstrumentOutline
)

@Composable
fun DecibelMeterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DecibelDarkColorScheme,
        content = content
    )
}
