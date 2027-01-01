package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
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

val LocalNourDarkTheme = staticCompositionLocalOf { true }
val LocalNourCosmeticTheme = staticCompositionLocalOf { "emerald_sanctuary" }

private fun buildDarkColorScheme(cosmeticTheme: String): ColorScheme = when (cosmeticTheme) {
    "x_classic" -> darkColorScheme(
        primary = XClassicBlue,
        onPrimary = Color.White,
        primaryContainer = XClassicBlueContainerDark,
        onPrimaryContainer = XClassicBlue,
        secondary = XClassicBlue,
        onSecondary = Color.White,
        secondaryContainer = XClassicBlueContainerDark,
        onSecondaryContainer = XClassicBlue,
        tertiary = XClassicBlue,
        onTertiary = Color.White,
        tertiaryContainer = XClassicBlueContainerDark,
        onTertiaryContainer = XClassicBlue,
        background = XClassicBlack,
        onBackground = XClassicWhite,
        surface = XClassicBlack,
        onSurface = XClassicWhite,
        surfaceVariant = XClassicSurfaceSubtle,
        onSurfaceVariant = XClassicGraySecondary,
        surfaceTint = Color.Transparent,
        surfaceDim = XClassicBlack,
        surfaceBright = XClassicSurfaceSubtle,
        surfaceContainerLowest = XClassicBlack,
        surfaceContainerLow = XClassicBlack,
        surfaceContainer = XClassicBlack,
        surfaceContainerHigh = XClassicSurfaceSubtle,
        surfaceContainerHighest = XClassicSurfaceSubtle,
        outline = XClassicBorderGray,
        outlineVariant = XClassicBorderGray,
        error = Color(0xFFF4212E),
        onError = Color.White,
        errorContainer = Color(0xFF3A0C10),
        onErrorContainer = Color(0xFFFFB4B8)
    )

    "royal_gold" -> darkColorScheme(
        primary = CosmeticGoldAccent,
        onPrimary = Color(0xFF281F04),
        primaryContainer = Color(0xFF3E300B),
        onPrimaryContainer = Color(0xFFFBE9AE),
        secondary = Color(0xFFE6C868),
        onSecondary = Color(0xFF261C03),
        secondaryContainer = Color(0xFF33280B),
        onSecondaryContainer = Color(0xFFF7E7B8),
        tertiary = LiquidEmeraldPrimary,
        onTertiary = LiquidEmeraldOnPrimary,
        tertiaryContainer = LiquidEmeraldContainer,
        onTertiaryContainer = LiquidEmeraldOnContainer,
        background = Color(0xFF0E0B05),
        onBackground = Color(0xFFF7F2E7),
        surface = Color(0xFF151008),
        onSurface = Color(0xFFF7F2E7),
        surfaceVariant = Color(0xFF221A0D),
        onSurfaceVariant = Color(0xFFC5B99E),
        surfaceContainerLowest = Color(0xFF0A0804),
        surfaceContainerLow = Color(0xFF141008),
        surfaceContainer = Color(0xFF1C160B),
        surfaceContainerHigh = Color(0xFF251D0F),
        surfaceContainerHighest = Color(0xFF2F2513),
        outline = Color(0xFF5C4B28),
        outlineVariant = Color(0xFF3A2F18),
        error = ErrorRed,
        onError = OnErrorWhite,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark
    )

    "night_sky" -> darkColorScheme(
        primary = CosmeticNightSkyAccent,
        onPrimary = Color(0xFF061B38),
        primaryContainer = Color(0xFF122C54),
        onPrimaryContainer = Color(0xFFDBEAFE),
        secondary = LiquidGoldSecondary,
        onSecondary = LiquidGoldOnSecondary,
        secondaryContainer = Color(0xFF2C2612),
        onSecondaryContainer = LiquidGoldOnContainer,
        tertiary = Color(0xFF38BDF8),
        onTertiary = Color(0xFF042233),
        tertiaryContainer = Color(0xFF0C3B54),
        onTertiaryContainer = Color(0xFFE0F2FE),
        background = Color(0xFF050B16),
        onBackground = Color(0xFFEBF2FC),
        surface = Color(0xFF0A1424),
        onSurface = Color(0xFFEBF2FC),
        surfaceVariant = Color(0xFF122038),
        onSurfaceVariant = Color(0xFFA6B8D4),
        surfaceContainerLowest = Color(0xFF040812),
        surfaceContainerLow = Color(0xFF0A1322),
        surfaceContainer = Color(0xFF0F1B30),
        surfaceContainerHigh = Color(0xFF152540),
        surfaceContainerHighest = Color(0xFF1C2F50),
        outline = Color(0xFF2D4468),
        outlineVariant = Color(0xFF1B2B45),
        error = ErrorRed,
        onError = OnErrorWhite,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark
    )

    "madinah_rose" -> darkColorScheme(
        primary = CosmeticRoseAccent,
        onPrimary = Color(0xFF380C17),
        primaryContainer = Color(0xFF4F1D29),
        onPrimaryContainer = Color(0xFFFFDCE2),
        secondary = LiquidGoldSecondary,
        onSecondary = LiquidGoldOnSecondary,
        secondaryContainer = Color(0xFF3A2D15),
        onSecondaryContainer = LiquidGoldOnContainer,
        tertiary = LiquidSageTertiary,
        onTertiary = LiquidSageOnTertiary,
        tertiaryContainer = LiquidSageContainer,
        onTertiaryContainer = LiquidSageOnContainer,
        background = Color(0xFF12080B),
        onBackground = Color(0xFFF9EEF1),
        surface = Color(0xFF1A0E12),
        onSurface = Color(0xFFF9EEF1),
        surfaceVariant = Color(0xFF2B181E),
        onSurfaceVariant = Color(0xFFCBB0B8),
        surfaceContainerLowest = Color(0xFF0D0508),
        surfaceContainerLow = Color(0xFF180C10),
        surfaceContainer = Color(0xFF221318),
        surfaceContainerHigh = Color(0xFF2D1920),
        surfaceContainerHighest = Color(0xFF382028),
        outline = Color(0xFF5D3A45),
        outlineVariant = Color(0xFF3B242C),
        error = ErrorRed,
        onError = OnErrorWhite,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark
    )

    else -> darkColorScheme( // emerald_sanctuary
        primary = LiquidEmeraldPrimary,
        onPrimary = LiquidEmeraldOnPrimary,
        primaryContainer = LiquidEmeraldContainer,
        onPrimaryContainer = LiquidEmeraldOnContainer,
        secondary = LiquidGoldSecondary,
        onSecondary = LiquidGoldOnSecondary,
        secondaryContainer = LiquidGoldContainer,
        onSecondaryContainer = LiquidGoldOnContainer,
        tertiary = LiquidSageTertiary,
        onTertiary = LiquidSageOnTertiary,
        tertiaryContainer = LiquidSageContainer,
        onTertiaryContainer = LiquidSageOnContainer,
        background = ObsidianDeep,
        onBackground = LiquidWhiteText,
        surface = ObsidianSurface,
        onSurface = LiquidWhiteText,
        surfaceVariant = ObsidianSurfaceElevated,
        onSurfaceVariant = LiquidMutedText,
        surfaceContainerLowest = Color(0xFF030B09),
        surfaceContainerLow = ObsidianSurface,
        surfaceContainer = Color(0xFF0B221B),
        surfaceContainerHigh = ObsidianSurfaceElevated,
        surfaceContainerHighest = Color(0xFF15382E),
        outline = LiquidOutline,
        outlineVariant = LiquidOutlineVariant,
        error = ErrorRed,
        onError = OnErrorWhite,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark
    )
}

private fun buildLightColorScheme(cosmeticTheme: String): ColorScheme = when (cosmeticTheme) {
    "x_classic" -> lightColorScheme(
        primary = XClassicBlue,
        onPrimary = Color.White,
        primaryContainer = XClassicBlueContainerLight,
        onPrimaryContainer = XClassicBlue,
        secondary = XClassicBlue,
        onSecondary = Color.White,
        secondaryContainer = XClassicBlueContainerLight,
        onSecondaryContainer = XClassicBlue,
        tertiary = XClassicBlue,
        onTertiary = Color.White,
        tertiaryContainer = XClassicBlueContainerLight,
        onTertiaryContainer = XClassicBlue,
        background = Color.White,
        onBackground = XClassicLightText,
        surface = Color.White,
        onSurface = XClassicLightText,
        surfaceVariant = Color(0xFFF7F9F9),
        onSurfaceVariant = XClassicLightSecondary,
        surfaceTint = Color.Transparent,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color.White,
        surfaceContainer = Color.White,
        surfaceContainerHigh = Color(0xFFF7F9F9),
        surfaceContainerHighest = Color(0xFFEFF3F4),
        outline = XClassicLightBorder,
        outlineVariant = XClassicLightBorder,
        error = Color(0xFFF4212E),
        onError = Color.White,
        errorContainer = Color(0xFFFEE4E6),
        onErrorContainer = Color(0xFF69000D)
    )

    "royal_gold" -> lightColorScheme(
        primary = CosmeticGoldAccentLight,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFF6E6BA),
        onPrimaryContainer = Color(0xFF332303),
        secondary = EmeraldPrimary,
        onSecondary = Color.White,
        secondaryContainer = EmeraldContainer,
        onSecondaryContainer = EmeraldOnContainer,
        tertiary = Color(0xFF7C5E14),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFF3E2AF),
        onTertiaryContainer = Color(0xFF2B1E02),
        background = Color(0xFFFAF6EC),
        onBackground = Color(0xFF1E1910),
        surface = Color(0xFFFFFCF5),
        onSurface = Color(0xFF1E1910),
        surfaceVariant = Color(0xFFF0E8D4),
        onSurfaceVariant = Color(0xFF5C503A),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFFBF7EC),
        surfaceContainer = Color(0xFFF4EFE0),
        surfaceContainerHigh = Color(0xFFEDE6D3),
        surfaceContainerHighest = Color(0xFFE6DEC8),
        outline = Color(0xFFCBBFA2),
        outlineVariant = Color(0xFFE1D8C2),
        error = ErrorRedLight,
        onError = Color.White,
        errorContainer = ErrorContainerLight,
        onErrorContainer = OnErrorContainerLight
    )

    "night_sky" -> lightColorScheme(
        primary = CosmeticNightSkyAccentLight,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDBEAFE),
        onPrimaryContainer = Color(0xFF0A245C),
        secondary = GoldSecondary,
        onSecondary = Color.White,
        secondaryContainer = GoldContainer,
        onSecondaryContainer = GoldOnContainer,
        tertiary = Color(0xFF0284C7),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFE0F2FE),
        onTertiaryContainer = Color(0xFF082F49),
        background = Color(0xFFF3F7FC),
        onBackground = Color(0xFF0F1B2D),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF0F1B2D),
        surfaceVariant = Color(0xFFE4ECF7),
        onSurfaceVariant = Color(0xFF42546E),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF6F9FE),
        surfaceContainer = Color(0xFFEDF3FA),
        surfaceContainerHigh = Color(0xFFE3ECF6),
        surfaceContainerHighest = Color(0xFFD9E4F2),
        outline = Color(0xFFB5C4DA),
        outlineVariant = Color(0xFFD4DFEE),
        error = ErrorRedLight,
        onError = Color.White,
        errorContainer = ErrorContainerLight,
        onErrorContainer = OnErrorContainerLight
    )

    "madinah_rose" -> lightColorScheme(
        primary = CosmeticRoseAccentLight,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFCE0E6),
        onPrimaryContainer = Color(0xFF420E1B),
        secondary = GoldSecondary,
        onSecondary = Color.White,
        secondaryContainer = GoldContainer,
        onSecondaryContainer = GoldOnContainer,
        tertiary = SageTertiary,
        onTertiary = Color.White,
        tertiaryContainer = SageContainer,
        onTertiaryContainer = SageOnContainer,
        background = Color(0xFFFAF3F4),
        onBackground = Color(0xFF241418),
        surface = Color(0xFFFFFBFC),
        onSurface = Color(0xFF241418),
        surfaceVariant = Color(0xFFF0E2E5),
        onSurfaceVariant = Color(0xFF634850),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFFCF5F6),
        surfaceContainer = Color(0xFFF5ECEE),
        surfaceContainerHigh = Color(0xFFEDE2E5),
        surfaceContainerHighest = Color(0xFFE5D7DB),
        outline = Color(0xFFCFB7BE),
        outlineVariant = Color(0xFFE5D5DA),
        error = ErrorRedLight,
        onError = Color.White,
        errorContainer = ErrorContainerLight,
        onErrorContainer = OnErrorContainerLight
    )

    else -> lightColorScheme( // emerald_sanctuary
        primary = EmeraldPrimary,
        onPrimary = EmeraldOnPrimary,
        primaryContainer = EmeraldContainer,
        onPrimaryContainer = EmeraldOnContainer,
        secondary = GoldSecondary,
        onSecondary = GoldOnSecondary,
        secondaryContainer = GoldContainer,
        onSecondaryContainer = GoldOnContainer,
        tertiary = SageTertiary,
        onTertiary = SageOnTertiary,
        tertiaryContainer = SageContainer,
        onTertiaryContainer = SageOnContainer,
        background = ParchmentBackground,
        onBackground = ParchmentOnBackground,
        surface = ParchmentSurface,
        onSurface = ParchmentOnSurface,
        surfaceVariant = ParchmentSurfaceVariant,
        onSurfaceVariant = ParchmentOnSurfaceVariant,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF9F5EC),
        surfaceContainer = Color(0xFFF1ECE0),
        surfaceContainerHigh = Color(0xFFEBE4D4),
        surfaceContainerHighest = Color(0xFFE4DCC9),
        outline = ParchmentOutline,
        outlineVariant = ParchmentOutlineVariant,
        error = ErrorRedLight,
        onError = Color.White,
        errorContainer = ErrorContainerLight,
        onErrorContainer = OnErrorContainerLight
    )
}

private val NourShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun NourTheme(
    darkTheme: Boolean = true,
    cosmeticTheme: String = "emerald_sanctuary",
    language: AppLanguage = AppLanguage.AR,
    fontScaleMultiplier: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) buildDarkColorScheme(cosmeticTheme) else buildLightColorScheme(cosmeticTheme)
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
            val barColor = colorScheme.background.toArgb()
            @Suppress("DEPRECATION")
            window.statusBarColor = barColor
            @Suppress("DEPRECATION")
            window.navigationBarColor = barColor
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppLanguage provides language,
        LocalDensity provides scaledDensity,
        LocalNourDarkTheme provides darkTheme,
        LocalNourCosmeticTheme provides cosmeticTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NourTypography,
            shapes = NourShapes,
            content = content
        )
    }
}
