package com.am17.denoise.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class DenoiseShapeTokens(
    val cardRadius: Dp = 16.dp,
    val sheetRadius: Dp = 24.dp,
    val chipRadius: Dp = 8.dp,
    val buttonRadius: Dp = 12.dp
)

val DefaultDenoiseShapeTokens = DenoiseShapeTokens()

val DenoiseShapes = Shapes(
    small = RoundedCornerShape(DefaultDenoiseShapeTokens.chipRadius),
    medium = RoundedCornerShape(DefaultDenoiseShapeTokens.cardRadius),
    large = RoundedCornerShape(DefaultDenoiseShapeTokens.sheetRadius)
)
