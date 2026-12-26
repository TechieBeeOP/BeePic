package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Base neutral surfaces for Light, Dark, and pure AMOLED Black modes
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF3F4F6)
val LightSurfaceContainer = Color(0xFFF7F7F8)
val LightOnSurface = Color(0xFF141416)
val LightOnSurfaceMuted = Color(0xFF6B7280)
val LightOutline = Color(0xFFE5E7EB)

val DarkSurface = Color(0xFF0D0F0E)
val DarkSurfaceVariant = Color(0xFF1A1D1B)
val DarkSurfaceContainer = Color(0xFF141716)
val DarkOnSurface = Color(0xFFF3F4F6)
val DarkOnSurfaceMuted = Color(0xFF9CA3AF)
val DarkOutline = Color(0xFF272B29)

val AmoledSurface = Color(0xFF000000)
val AmoledSurfaceVariant = Color(0xFF111314)
val AmoledSurfaceContainer = Color(0xFF0A0B0C)
val AmoledOnSurface = Color(0xFFF8FAFC)
val AmoledOnSurfaceMuted = Color(0xFF94A3B8)
val AmoledOutline = Color(0xFF1E2224)

val DangerRed = Color(0xFFDC2626)
val SuccessGreen = Color(0xFF10B981)

// Returns high-contrast foreground color (white or dark ink) for any accent bar
fun contrastOnColor(bg: Color): Color {
    val luminance = 0.299 * bg.red + 0.587 * bg.green + 0.114 * bg.blue
    return if (luminance > 0.62) Color(0xFF111827) else Color.White
}
