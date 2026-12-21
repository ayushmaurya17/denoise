package com.am17.denoise.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Semantic color roles for Denoise.
 * Keep screens bound to these roles (or MaterialTheme.colorScheme) so the palette
 * can evolve freely without touching screen logic.
 */
data class DenoiseColors(
    val bgPrimary: Color,
    val surfaceCard: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentNoise: Color,
    val accentProtected: Color,
    val accentSuccess: Color
)

val LightDenoiseColors = DenoiseColors(
    bgPrimary = Color(0xFFF7F7F5),
    surfaceCard = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF171717),
    textSecondary = Color(0xFF5F6368),
    accentNoise = Color(0xFFC25E00),
    accentProtected = Color(0xFF1E5AA8),
    accentSuccess = Color(0xFF1B7A4B)
)

val DarkDenoiseColors = DenoiseColors(
    bgPrimary = Color(0xFF111214),
    surfaceCard = Color(0xFF1C1E22),
    textPrimary = Color(0xFFEDEDEF),
    textSecondary = Color(0xFFA0A4AB),
    accentNoise = Color(0xFFFFB066),
    accentProtected = Color(0xFF8AB4F8),
    accentSuccess = Color(0xFF6DD58C)
)
