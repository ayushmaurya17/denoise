package com.am17.denoise.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

val LocalDenoiseColors = staticCompositionLocalOf { LightDenoiseColors }
val LocalDenoiseType = staticCompositionLocalOf { DefaultDenoiseTypeTokens }
val LocalDenoiseShapeTokens = staticCompositionLocalOf { DefaultDenoiseShapeTokens }

object DenoiseTheme {
    val colors: DenoiseColors
        @Composable
        @ReadOnlyComposable
        get() = LocalDenoiseColors.current

    val spacing: DenoiseSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalDenoiseSpacing.current

    val type: DenoiseTypeTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalDenoiseType.current

    val shapes: DenoiseShapeTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalDenoiseShapeTokens.current
}

@Composable
fun DenoiseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val semanticColors = if (darkTheme) DarkDenoiseColors else LightDenoiseColors

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> darkColorScheme(
            primary = semanticColors.accentProtected,
            background = semanticColors.bgPrimary,
            surface = semanticColors.surfaceCard,
            onBackground = semanticColors.textPrimary,
            onSurface = semanticColors.textPrimary,
            onSurfaceVariant = semanticColors.textSecondary
        )
        else -> lightColorScheme(
            primary = semanticColors.accentProtected,
            background = semanticColors.bgPrimary,
            surface = semanticColors.surfaceCard,
            onBackground = semanticColors.textPrimary,
            onSurface = semanticColors.textPrimary,
            onSurfaceVariant = semanticColors.textSecondary
        )
    }

    CompositionLocalProvider(
        LocalDenoiseColors provides semanticColors,
        LocalDenoiseSpacing provides DenoiseSpacing(),
        LocalDenoiseType provides DefaultDenoiseTypeTokens,
        LocalDenoiseShapeTokens provides DefaultDenoiseShapeTokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DenoiseTypography,
            shapes = DenoiseShapes,
            content = content
        )
    }
}
