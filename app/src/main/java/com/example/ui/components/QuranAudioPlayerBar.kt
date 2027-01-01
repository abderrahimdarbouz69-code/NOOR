package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.QuranAudioManager
import com.example.data.local.QuranAudioState
import com.example.data.local.QuranReciter

@Composable
fun QuranAudioPlayerBar(
    audioState: QuranAudioState,
    surahNumber: Int,
    surahName: String,
    onPlayOrPause: () -> Unit,
    onSeek: (Int) -> Unit,
    onSelectReciter: (QuranReciter) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onDownloadOffline: () -> Unit,
    onDeleteOffline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("quran_audio_player_card"),
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = CardDefaults.cardColors(
            containerColor = androidx.compose.ui.graphics.Color.Transparent
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        IconButton(
                            onClick = onPlayOrPause,
                            modifier = Modifier.testTag("quran_audio_play_button")
                        ) {
                            when {
                                audioState.isBuffering -> CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                audioState.isPlaying -> Icon(
                                    imageVector = Icons.Rounded.Pause,
                                    contentDescription = "إيقاف التلاوة مؤقتاً",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                else -> Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "تشغيل التلاوة",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Headphones,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "سورة $surahName • ${audioState.reciter.arabicName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = "${formatDurationMs(audioState.positionMs)} / ${formatDurationMs(audioState.durationMs)}" +
                                if (audioState.isOfflineAvailable && audioState.surahNumber == surahNumber) " • متاح دون اتصال" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Offline download / delete button
                if (audioState.isDownloading && audioState.surahNumber == surahNumber) {
                    CircularProgressIndicator(
                        progress = { audioState.downloadProgress },
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.5.dp
                    )
                } else if (audioState.isOfflineAvailable && audioState.surahNumber == surahNumber) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.OfflinePin,
                            contentDescription = "محمّلة دون اتصال",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        IconButton(
                            onClick = onDeleteOffline,
                            modifier = Modifier.testTag("quran_audio_delete_offline")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "حذف النسخة المحلية للسورة",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                } else {
                    IconButton(
                        onClick = onDownloadOffline,
                        modifier = Modifier.testTag("quran_audio_download_offline")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "تنزيل السورة للاستماع دون اتصال",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (audioState.isDownloading && audioState.surahNumber == surahNumber) {
                LinearProgressIndicator(
                    progress = { audioState.downloadProgress },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (audioState.durationMs > 0 && audioState.surahNumber == surahNumber) {
                Slider(
                    value = audioState.positionMs.toFloat().coerceIn(0f, audioState.durationMs.toFloat()),
                    onValueChange = { onSeek(it.toInt()) },
                    valueRange = 0f..audioState.durationMs.toFloat(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quran_audio_slider")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuranAudioManager.RECITERS.forEach { reciter ->
                    FilterChip(
                        selected = audioState.reciter.id == reciter.id,
                        onClick = { onSelectReciter(reciter) },
                        shape = RoundedCornerShape(6.dp),
                        colors = xFilterChipColors(),
                        border = xFilterChipBorder(selected = audioState.reciter.id == reciter.id),
                        label = { Text(reciter.arabicName, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("reciter_chip_${reciter.id}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "السرعة:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                speeds.forEach { speed ->
                    FilterChip(
                        selected = audioState.speed == speed,
                        onClick = { onSelectSpeed(speed) },
                        shape = RoundedCornerShape(6.dp),
                        colors = xFilterChipColors(),
                        border = xFilterChipBorder(selected = audioState.speed == speed),
                        label = { Text("${speed}x", style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            audioState.errorMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private fun formatDurationMs(ms: Int): String {
    if (ms <= 0) return "0:00"
    val totalSec = ms / 1000
    val min = totalSec / 60
    val sec = totalSec % 60
    return "$min:${sec.toString().padStart(2, '0')}"
}
