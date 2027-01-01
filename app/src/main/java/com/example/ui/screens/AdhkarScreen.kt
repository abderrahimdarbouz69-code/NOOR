package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DailyWorshipLog
import com.example.model.DhikrCategory
import com.example.model.DhikrItem
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.AmiriFontFamily

@Composable
fun AdhkarScreen(
    getAdhkarForCategory: (DhikrCategory) -> List<DhikrItem>,
    todayLog: DailyWorshipLog?,
    onToggleDhikrCompleted: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf(DhikrCategory.MORNING) }
    val itemsList = remember(selectedCategory) { getAdhkarForCategory(selectedCategory) }
    val completedIds = todayLog?.completedAdhkarIds.orEmpty().toSet()

    // Local tap counts per dhikr for interactive Tasbih counting
    val counters = remember { mutableStateMapOf<String, Int>() }

    val completedInCategory = itemsList.count { it.id in completedIds }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = selectedCategory.arabicTitle,
                            style = MaterialTheme.typography.headlineLarge,
                            fontFamily = AmiriFontFamily,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = selectedCategory.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = androidx.compose.ui.graphics.Color.Transparent,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = "$completedInCategory / ${itemsList.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = {
                        if (itemsList.isEmpty()) 0f
                        else completedInCategory.toFloat() / itemsList.size.toFloat()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outline
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DhikrCategory.entries.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            shape = RoundedCornerShape(6.dp),
                            colors = com.example.ui.components.xFilterChipColors(),
                            border = com.example.ui.components.xFilterChipBorder(selected = selectedCategory == category),
                            label = { Text(category.arabicTitle) },
                            modifier = Modifier.testTag("adhkar_cat_${category.id}")
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                var tasbeehCount by remember { mutableIntStateOf(0) }
                var tasbeehTarget by remember { mutableIntStateOf(33) }
                val haptic = LocalHapticFeedback.current

                LiquidGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("المسبحة الرقمية", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(33, 99, 100).forEach { target ->
                                FilterChip(
                                    selected = tasbeehTarget == target,
                                    onClick = { tasbeehTarget = target },
                                    shape = RoundedCornerShape(6.dp),
                                    colors = com.example.ui.components.xFilterChipColors(),
                                    border = com.example.ui.components.xFilterChipBorder(selected = tasbeehTarget == target),
                                    label = { Text("$target") }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                tasbeehCount += 1
                            },
                            shape = com.example.ui.components.XButtonDefaults.shape,
                            colors = com.example.ui.components.XButtonDefaults.primaryColors(),
                            border = com.example.ui.components.XButtonDefaults.primaryBorder(),
                            modifier = Modifier.weight(1f).testTag("digital_tasbeeh_tap")
                        ) {
                            Text("سبّح الآن ($tasbeehCount / $tasbeehTarget)", fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { tasbeehCount = 0 }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "تصفير المسبحة")
                        }
                    }
                }
            }

            items(itemsList, key = { it.id }) { item ->
                val isDone = item.id in completedIds
                val currentCount = if (isDone) item.targetCount else (counters[item.id] ?: 0)

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dhikr_card_${item.id}"),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    colors = CardDefaults.cardColors(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = item.arabicText,
                            fontFamily = AmiriFontFamily,
                            fontSize = 21.sp,
                            lineHeight = 36.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = item.benefit,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = item.reference,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    if (isDone) {
                                        counters[item.id] = 0
                                        onToggleDhikrCompleted(item.id)
                                    } else {
                                        val next = currentCount + 1
                                        counters[item.id] = next
                                        if (next >= item.targetCount) {
                                            onToggleDhikrCompleted(item.id)
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.background,
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (isDone) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = "تم الإنجاز (${item.targetCount}/${item.targetCount})",
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Text(
                                        text = "تسبيح ($currentCount / ${item.targetCount})",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    counters[item.id] = 0
                                    if (isDone) onToggleDhikrCompleted(item.id)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "إعادة العداد"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
