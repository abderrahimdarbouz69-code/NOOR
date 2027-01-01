package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalNourCosmeticTheme
import com.example.ui.theme.LocalNourDarkTheme
import com.example.ui.theme.XClassicBlue

/**
 * Adaptive NOOR background matching the active Light/Dark and cosmetic accent theme.
 * In `x_classic` mode, renders a completely flat classic X canvas (no gradients).
 */
@Composable
fun LiquidGlassBackdrop(
    cosmeticTheme: String = "emerald_sanctuary",
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalNourDarkTheme.current
    val baseBg = MaterialTheme.colorScheme.background

    if (cosmeticTheme == "x_classic") {
        Box(
            modifier = modifier.background(baseBg),
            content = content
        )
        return
    }

    val topGlow = when {
        !isDark -> MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
        cosmeticTheme == "royal_gold" -> Color(0xFF2B2007)
        cosmeticTheme == "night_sky" -> Color(0xFF0C203D)
        cosmeticTheme == "madinah_rose" -> Color(0xFF2D1119)
        else -> Color(0xFF0C3026)
    }

    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                colors = listOf(topGlow, baseBg, baseBg)
            )
        ),
        content = content
    )
}

/**
 * Frosted rounded card container adapting cleanly to Light/Dark themes and cosmetic accents.
 * In `x_classic` mode, uses flat transparent X cards with thin 1dp borders and subtle 8dp corners.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    goldBorder: Boolean = false,
    padding: Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalNourDarkTheme.current
    val isXClassic = LocalNourCosmeticTheme.current == "x_classic"
    val effectiveShape = if (isXClassic) RoundedCornerShape(8.dp) else shape
    val fillColor = when {
        isXClassic -> Color.Transparent
        isDark -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f)
        else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = when {
        isXClassic && goldBorder -> XClassicBlue.copy(alpha = 0.55f)
        isXClassic -> MaterialTheme.colorScheme.outline
        goldBorder -> MaterialTheme.colorScheme.secondary.copy(alpha = if (isDark) 0.55f else 0.70f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.65f else 0.85f)
    }
    val clickModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(effectiveShape)
            .background(fillColor)
            .border(width = 1.dp, color = borderColor, shape = effectiveShape)
            .then(clickModifier)
    ) {
        Column(
            modifier = Modifier.padding(padding),
            content = content
        )
    }
}

@Composable
fun VerifiedIslamicBadge(
    label: String = "موثق",
    isGold: Boolean = false,
    showLabel: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isXClassic = LocalNourCosmeticTheme.current == "x_classic"
    val content = when {
        isXClassic -> XClassicBlue
        isGold -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
    }

    if (!showLabel || label.isBlank()) {
        Icon(
            imageVector = Icons.Rounded.Verified,
            contentDescription = label.ifBlank { "موثق" },
            tint = content,
            modifier = modifier.size(18.dp)
        )
        return
    }

    val container = when {
        isXClassic -> Color.Transparent
        isGold -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val textContent = when {
        isXClassic -> XClassicBlue
        isGold -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    val borderCol = when {
        isXClassic -> XClassicBlue.copy(alpha = 0.65f)
        isGold -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(if (isXClassic) 6.dp else 8.dp),
        color = container,
        border = BorderStroke(width = 1.dp, color = borderCol)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = label,
                tint = textContent,
                modifier = Modifier.size(14.dp)
            )
            if (isXClassic) {
                Icon(
                    imageVector = Icons.Rounded.NightsStay,
                    contentDescription = "شارة إسلامية",
                    tint = XClassicBlue,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = textContent,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Shared button/chip/input theme helpers dynamically bound to the active MaterialTheme.colorScheme
 * so every screen responds instantly to Dark/Light mode and cosmetic theme changes.
 */
object XButtonDefaults {
    val shape: Shape = RoundedCornerShape(10.dp)

    @Composable
    fun primaryColors(): ButtonColors {
        val isXClassic = LocalNourCosmeticTheme.current == "x_classic"
        return ButtonDefaults.buttonColors(
            containerColor = if (isXClassic) XClassicBlue else MaterialTheme.colorScheme.primary,
            contentColor = if (isXClassic) Color.White else MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    fun primaryBorder(enabled: Boolean = true): BorderStroke? = null

    @Composable
    fun secondaryColors(): ButtonColors = ButtonDefaults.outlinedButtonColors(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.primary,
        disabledContainerColor = Color.Transparent,
        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    @Composable
    fun secondaryBorder(): BorderStroke = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)

    @Composable
    fun solidCtaColors(): ButtonColors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.secondary,
        contentColor = MaterialTheme.colorScheme.onSecondary,
        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
fun xFilterChipColors(): SelectableChipColors {
    val isXClassic = LocalNourCosmeticTheme.current == "x_classic"
    return FilterChipDefaults.filterChipColors(
        containerColor = if (isXClassic) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedContainerColor = if (isXClassic) Color.Transparent else MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = if (isXClassic) XClassicBlue else MaterialTheme.colorScheme.onPrimaryContainer,
        selectedLeadingIconColor = if (isXClassic) XClassicBlue else MaterialTheme.colorScheme.onPrimaryContainer
    )
}

@Composable
fun xFilterChipBorder(enabled: Boolean = true, selected: Boolean): BorderStroke =
    FilterChipDefaults.filterChipBorder(
        enabled = enabled,
        selected = selected,
        borderColor = MaterialTheme.colorScheme.outline,
        selectedBorderColor = MaterialTheme.colorScheme.primary,
        borderWidth = 1.dp,
        selectedBorderWidth = 1.dp
    )

@Composable
fun xTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    disabledBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = MaterialTheme.colorScheme.primary,
    focusedLeadingIconColor = MaterialTheme.colorScheme.primary,
    unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedTrailingIconColor = MaterialTheme.colorScheme.primary,
    unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
)
