package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.QuranReadingRoom
import com.example.model.SurahSummary
import com.example.model.UiState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.VerifiedIslamicBadge
import com.example.ui.components.XButtonDefaults
import com.example.ui.components.xFilterChipBorder
import com.example.ui.components.xFilterChipColors
import com.example.ui.components.xTextFieldColors
import com.example.ui.theme.AmiriFontFamily

@Composable
fun QuranReadingRoomsPanel(
    currentUserId: String,
    allSurahs: List<SurahSummary>,
    roomsState: UiState<List<QuranReadingRoom>>,
    onCreateRoom: (title: String, surah: SurahSummary, schedule: String, onDone: () -> Unit) -> Unit,
    onJoinRoom: (QuranReadingRoom) -> Unit,
    onCompleteRoom: (String) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LiquidGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "غرف القراءة والتلاوة الجماعية",
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = AmiriFontFamily,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "انضم لحلقة تلاوة أو أنشئ غرفة لختم سورة مع مجتمع نور",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        shape = XButtonDefaults.shape,
                        colors = XButtonDefaults.primaryColors(),
                        border = XButtonDefaults.primaryBorder(),
                        modifier = Modifier.testTag("create_room_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("إنشاء")
                    }
                }
            }
        }

        when (roomsState) {
            UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("تعذّر تحميل غرف القراءة: ${roomsState.message}", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            is UiState.Success -> {
                if (roomsState.data.isEmpty()) {
                    item {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(42.dp))
                                Text("لا توجد غرف قراءة نشطة حالياً", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "ابدأ أول حلقة لتلاوة سورة الكهف أو الملك أو الفاتحة ودعُ إخوتك للقراءة معاً.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(roomsState.data, key = { it.id }) { room ->
                        LiquidGlassCard(
                            goldBorder = room.verifiedHost,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(room.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "بإشراف: ${room.hostName} • سورة ${room.targetSurahName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (room.verifiedHost) {
                                    VerifiedIslamicBadge(label = "موثق", isGold = true)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = androidx.compose.ui.graphics.Color.Transparent,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Text(
                                        text = "${room.scheduledLabel} • ${room.participantCount} مشارك",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (room.roomStatus == "active") {
                                        Button(
                                            onClick = { onJoinRoom(room) },
                                            shape = XButtonDefaults.shape,
                                            colors = XButtonDefaults.primaryColors(),
                                            border = XButtonDefaults.primaryBorder(),
                                            modifier = Modifier.testTag("join_room_${room.id}")
                                        ) {
                                            Text("انضم واقرأ")
                                        }
                                        if (room.hostId == currentUserId) {
                                            OutlinedButton(
                                                onClick = { onCompleteRoom(room.id) },
                                                shape = XButtonDefaults.shape,
                                                colors = XButtonDefaults.secondaryColors(),
                                                border = XButtonDefaults.secondaryBorder()
                                            ) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = "إنهاء", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    } else {
                                        Text("مكتملة", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("حلقة تدبر وتلاوة") }
        var schedule by remember { mutableStateOf("الآن — جلسة مفتوحة") }
        var selectedSurah by remember { mutableStateOf(allSurahs.firstOrNull { it.number == 18 } ?: allSurahs.first()) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(8.dp),
            title = { Text("إنشاء غرفة قراءة قرآن") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("عنوان الغرفة") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        colors = xTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = schedule,
                        onValueChange = { schedule = it },
                        label = { Text("الوقت / الموعد") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        colors = xTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("السورة المقترحة", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 18, 36, 67).forEach { num ->
                            val surah = allSurahs.firstOrNull { it.number == num }
                            if (surah != null) {
                                FilterChip(
                                    selected = selectedSurah.number == num,
                                    onClick = { selectedSurah = surah },
                                    shape = RoundedCornerShape(6.dp),
                                    colors = xFilterChipColors(),
                                    border = xFilterChipBorder(selected = selectedSurah.number == num),
                                    label = { Text(surah.arabicName) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateRoom(title, selectedSurah, schedule) { showCreateDialog = false }
                    },
                    shape = XButtonDefaults.shape,
                    colors = XButtonDefaults.primaryColors(),
                    border = XButtonDefaults.primaryBorder()
                ) {
                    Text("إنشاء الغرفة")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("إلغاء") }
            }
        )
    }
}
