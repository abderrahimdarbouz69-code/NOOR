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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.XBlack
import com.example.ui.theme.XBorderGray
import com.example.ui.theme.XGraySecondary
import com.example.ui.theme.XSubtleSurface
import com.example.ui.theme.XWhite

/**
 * Pure black (#000000) flat canvas matching the Classic X dark interface.
 */
@Composable
fun LiquidGlassBackdrop(
    @Suppress("UNUSED_PARAMETER") cosmeticTheme: String = "x_black",
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.background(XBlack),
        content = content
    )
}

/**
 * Compact rectangular outlined container on pure black (#000000) with 1dp borders and no shadows.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
    goldBorder: Boolean = false,
    padding: Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderColor = if (goldBorder) XWhite else XBorderGray
    val clickModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.Transparent)
            .border(width = 1.dp, color = borderColor, shape = shape)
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
    label: String = "محتوى إسلامي موثق",
    @Suppress("UNUSED_PARAMETER") isGold: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = Color.Transparent,
        border = BorderStroke(width = 1.dp, color = XBorderGray)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = label,
                tint = XWhite,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = XWhite,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Reusable Classic X pure-black UI style tokens for buttons, chips, and text fields.
 */
object XButtonDefaults {
    val shape: Shape = RoundedCornerShape(8.dp)

    @Composable
    fun primaryColors(): ButtonColors = ButtonDefaults.buttonColors(
        containerColor = XBlack,
        contentColor = XWhite,
        disabledContainerColor = XBlack,
        disabledContentColor = XGraySecondary
    )

    fun primaryBorder(enabled: Boolean = true): BorderStroke =
        BorderStroke(1.dp, if (enabled) XWhite else XBorderGray)

    @Composable
    fun secondaryColors(): ButtonColors = ButtonDefaults.outlinedButtonColors(
        containerColor = XBlack,
        contentColor = XWhite,
        disabledContainerColor = XBlack,
        disabledContentColor = XGraySecondary
    )

    fun secondaryBorder(): BorderStroke = BorderStroke(1.dp, XBorderGray)

    @Composable
    fun solidCtaColors(): ButtonColors = ButtonDefaults.buttonColors(
        containerColor = XWhite,
        contentColor = XBlack,
        disabledContainerColor = XBorderGray,
        disabledContentColor = XGraySecondary
    )
}

@Composable
fun xFilterChipColors(): SelectableChipColors = FilterChipDefaults.filterChipColors(
    containerColor = XBlack,
    labelColor = XGraySecondary,
    iconColor = XGraySecondary,
    selectedContainerColor = XSubtleSurface,
    selectedLabelColor = XWhite,
    selectedLeadingIconColor = XWhite
)

@Composable
fun xFilterChipBorder(enabled: Boolean = true, selected: Boolean): BorderStroke =
    FilterChipDefaults.filterChipBorder(
        enabled = enabled,
        selected = selected,
        borderColor = XBorderGray,
        selectedBorderColor = XWhite,
        borderWidth = 1.dp,
        selectedBorderWidth = 1.dp
    )

@Composable
fun xTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = XBlack,
    unfocusedContainerColor = XBlack,
    disabledContainerColor = XBlack,
    focusedBorderColor = XWhite,
    unfocusedBorderColor = XBorderGray,
    disabledBorderColor = XBorderGray,
    focusedTextColor = XWhite,
    unfocusedTextColor = XWhite,
    focusedPlaceholderColor = XGraySecondary,
    unfocusedPlaceholderColor = XGraySecondary,
    focusedLabelColor = XWhite,
    unfocusedLabelColor = XGraySecondary,
    cursorColor = XWhite,
    focusedLeadingIconColor = XWhite,
    unfocusedLeadingIconColor = XGraySecondary,
    focusedTrailingIconColor = XWhite,
    unfocusedTrailingIconColor = XGraySecondary
)
