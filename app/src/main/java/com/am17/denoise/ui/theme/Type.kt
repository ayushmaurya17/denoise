package com.am17.denoise.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

data class DenoiseTypeTokens(
    val displayStat: TextStyle,
    val headlineSection: TextStyle,
    val bodyPrimary: TextStyle,
    val labelChip: TextStyle,
    val monoMeta: TextStyle
)

val DefaultDenoiseTypeTokens = DenoiseTypeTokens(
    displayStat = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 38.sp
    ),
    headlineSection = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    bodyPrimary = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    labelChip = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    monoMeta = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

val DenoiseTypography = Typography(
    displaySmall = DefaultDenoiseTypeTokens.displayStat,
    titleMedium = DefaultDenoiseTypeTokens.headlineSection,
    bodyMedium = DefaultDenoiseTypeTokens.bodyPrimary,
    labelSmall = DefaultDenoiseTypeTokens.labelChip
)
