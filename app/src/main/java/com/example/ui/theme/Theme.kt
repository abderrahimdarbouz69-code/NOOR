package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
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
    surfaceVariant = XSubtleSurface,
    onSurfaceVariant = XGraySecondary,
    surfaceTint = Color.Transparent,
    surfaceDim = XBlack,
    surfaceBright = XSubtleSurface,
    surfaceContainerLowest = XBlack,
    surfaceContainerLow = XBlack,
    surfaceContainer = XBlack,
    surfaceContainerHigh = XBlack,
    surfaceContainerHighest = XSubtleSurface,
    outline = XBorderGray,
    outlineVariant = XBorderGray,
    inverseSurface = XWhite,
    inverseOnSurface = XBlack,
    inversePrimary = XBlack,
    scrim = Color(0xCC000000),
    error = XWhite,
    onError = XBlack,
    errorContainer = XBlack,
    onErrorContainer = XWhite
)

private val NourShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(8.dp)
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

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val barColor = XBlack.toArgb()
            @Suppress("DEPRECATION")
            window.statusBarColor = barColor
            @Suppress("DEPRECATION")
            window.navigationBarColor = barColor
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
    }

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
