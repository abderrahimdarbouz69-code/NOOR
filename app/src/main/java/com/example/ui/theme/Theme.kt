package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.domain.LocalAppLanguage

private val XClassicDarkColorScheme = darkColorScheme(
    primary = XWhite,
    onPrimary = XBlack,
    primaryContainer = XBlack,
    onPrimaryContainer = XWhite,
    secondary = XWhite,
    onSecondary = XBlack,
    secondaryContainer = XBlack,
    onSecondaryContainer = XWhite,
    tertiary = XWhite,
    onTertiary = XBlack,
    tertiaryContainer = XBlack,
    onTertiaryContainer = XWhite,
    background = XBlack,
    onBackground = XWhite,
    surface = XBlack,
    onSurface = XWhite,
    surfaceVariant = XBlack,
    onSurfaceVariant = XGraySecondary,
    surfaceTint = Color.Transparent,
    surfaceDim = XBlack,
    surfaceBright = XBlack,
    surfaceContainerLowest = XBlack,
    surfaceContainerLow = XBlack,
    surfaceContainer = XBlack,
    surfaceContainerHigh = XBlack,
    surfaceContainerHighest = XBlack,
    outline = XBorderGray,
    outlineVariant = XBorderGray,
    inverseSurface = XWhite,
    inverseOnSurface = XBlack,
    inversePrimary = XBlack,
    scrim = XBlack.copy(alpha = 0.72f),
    error = XWhite,
    onError = XBlack,
    errorContainer = XBlack,
    onErrorContainer = XWhite
)

// Minimal rectangular shapes matching the classic X dark interface
val NourShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(10.dp)
)

@Composable
fun NourTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = true,
    language: AppLanguage = AppLanguage.AR,
    fontScaleMultiplier: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = (currentDensity.fontScale * fontScaleMultiplier).coerceIn(0.8f, 1.8f)
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppLanguage provides language,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = XClassicDarkColorScheme,
            typography = NourTypography,
            shapes = NourShapes,
            content = content
        )
    }
}
