package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.local.LocalNourSettings
import com.example.domain.NourPlatformRules
import com.example.domain.NourStrings
import com.example.model.SupportTicket
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsPrivacySection(
    localSettings: LocalNourSettings,
    downloadedAudioBytes: Long,
    myTickets: List<SupportTicket>,
    onChangeLanguage: (AppLanguage) -> Unit,
    onChangeFontScale: (Float) -> Unit,
    onChangeDataAndPrivacy: (autoplay: Boolean?, dataSaver: Boolean?, allowDms: Boolean?, visibility: String?) -> Unit,
    onClearAudioAndCache: () -> Long,
    onExportDataJson: () -> String,
    onConfirmDeleteAccount: () -> Unit,
    onOpenPolicyViewer: () -> Unit,
    onSubmitSupportTicket: (type: String, subject: String, message: String, onDone: (Boolean) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val lang = localSettings.language
    var cacheBytes by remember { mutableStateOf(computeDirBytes(context.cacheDir)) }
    var audioBytes by remember(downloadedAudioBytes) { mutableStateOf(downloadedAudioBytes) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Language, Font Size & Accessibility
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "${NourStrings.settingsLabel(lang)} • ${NourStrings.languageLabel(lang)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppLanguage.entries.forEach { option ->
                    FilterChip(
                        selected = lang == option,
                        onClick = { onChangeLanguage(option) },
                        shape = RoundedCornerShape(6.dp),
                        colors = xFilterChipColors(),
                        border = xFilterChipBorder(selected = lang == option),
                        label = { Text(option.nativeLabel) },
                        modifier = Modifier.weight(1f).testTag("settings_lang_${option.code}")
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "${NourStrings.fontSizeLabel(lang)}: ${(localSettings.fontScale * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium
            )
            Slider(
                value = localSettings.fontScale,
                onValueChange = onChangeFontScale,
                valueRange = 0.85f..1.35f,
                steps = 4,
                modifier = Modifier.testTag("settings_font_scale_slider")
            )
        }

        // 2. Privacy, Media & Data Saver
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "الخصوصية واستهلاك البيانات",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            SettingToggleRow(
                title = "تشغيل الفيديو التلقائي",
                subtitle = "إيقافه يوفر البطارية والبيانات",
                checked = localSettings.autoplayVideos,
                onCheckedChange = { onChangeDataAndPrivacy(it, null, null, null) }
            )
            SettingToggleRow(
                title = "وضع توفير البيانات",
                subtitle = "تقليل التحميلات التلقائية في الخلفية",
                checked = localSettings.dataSaverEnabled,
                onCheckedChange = { onChangeDataAndPrivacy(null, it, null, null) }
            )
            SettingToggleRow(
                title = "استقبال الرسائل الخاصة",
                subtitle = "يمكنك إغلاق الرسائل من الآخرين لحماية خصوصيتك",
                checked = localSettings.allowDirectMessages,
                onCheckedChange = { onChangeDataAndPrivacy(null, null, it, null) }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = localSettings.profileVisibility == "public",
                    onClick = { onChangeDataAndPrivacy(null, null, null, "public") },
                    shape = RoundedCornerShape(6.dp),
                    colors = xFilterChipColors(),
                    border = xFilterChipBorder(selected = localSettings.profileVisibility == "public"),
                    label = { Text("حساب عام") }
                )
                FilterChip(
                    selected = localSettings.profileVisibility == "private",
                    onClick = { onChangeDataAndPrivacy(null, null, null, "private") },
                    shape = RoundedCornerShape(6.dp),
                    colors = xFilterChipColors(),
                    border = xFilterChipBorder(selected = localSettings.profileVisibility == "private"),
                    label = { Text("حساب خاص") }
                )
            }
        }

        // 3. Real Storage / Cache Cleaner & JSON Data Export
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "التخزين والبيانات الشخصية",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "التلاوات المحمّلة دون اتصال: ${formatBytes(audioBytes)} • ذاكرة مؤقتة: ${formatBytes(cacheBytes)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val freedAudio = onClearAudioAndCache()
                        val freedCache = clearDir(context.cacheDir)
                        audioBytes = 0L
                        cacheBytes = computeDirBytes(context.cacheDir)
                        statusNotice = "تم تحرير ${formatBytes(freedAudio + freedCache)} من التخزين المحلي."
                    },
                    shape = XButtonDefaults.shape,
                    colors = XButtonDefaults.secondaryColors(),
                    border = XButtonDefaults.secondaryBorder(),
                    modifier = Modifier.weight(1f).testTag("clear_cache_button")
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("تنظيف التخزين")
                }
                OutlinedButton(
                    onClick = {
                        val json = onExportDataJson()
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "NOOR User Data Export")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "تصدير بيانات نور (JSON)"))
                    },
                    shape = XButtonDefaults.shape,
                    colors = XButtonDefaults.secondaryColors(),
                    border = XButtonDefaults.secondaryBorder(),
                    modifier = Modifier.weight(1f).testTag("export_data_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("تصدير JSON")
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onOpenPolicyViewer,
                shape = XButtonDefaults.shape,
                colors = XButtonDefaults.secondaryColors(),
                border = XButtonDefaults.secondaryBorder(),
                modifier = Modifier.fillMaxWidth().testTag("view_policy_button")
            ) {
                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(6.dp))
                val dateTxt = if (localSettings.acceptedPolicyTimestamp > 0L) {
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(localSettings.acceptedPolicyTimestamp))
                } else "—"
                Text("عرض السياسات (إصدار ${localSettings.acceptedPolicyVersion.ifBlank { "2.0.0" }} • $dateTxt)")
            }
            statusNotice?.let {
                Spacer(modifier = Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        // 4. Support, Complaints, Suggestions & Backend Health
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text(
                    text = "الدعم الفني والشكاوى والاقتراحات",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { showSupportDialog = true },
                shape = XButtonDefaults.shape,
                colors = XButtonDefaults.primaryColors(),
                border = XButtonDefaults.primaryBorder(),
                modifier = Modifier.fillMaxWidth().testTag("open_support_ticket_button")
            ) {
                Text("إرسال تذكرة دعم أو اقتراح")
            }
            if (myTickets.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                myTickets.take(3).forEach { ticket ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "${ticket.subject} • ${NourPlatformRules.arabicModerationStatus(ticket.status)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(ticket.message, style = MaterialTheme.typography.labelSmall, maxLines = 2)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "ميثاق الثقة والمصادر الموثوقة",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "• المصادر: مجمع الملك فهد، صحيح البخاري ومسلم، ابن كثير، الطبري والقرطبي.\n• مواقيت الصلاة والأذان تعمل تلقائياً دون إنترنت أو تتبّع GPS.\n• بلا إعلانات مزعجة، وبلا فتاوى ذكاء اصطناعي مختلقة.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 5. Account Deletion
        OutlinedButton(
            onClick = { showDeleteDialog = true },
            shape = XButtonDefaults.shape,
            colors = XButtonDefaults.secondaryColors(),
            border = XButtonDefaults.secondaryBorder(),
            modifier = Modifier.fillMaxWidth().testTag("delete_account_button")
        ) {
            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text("حذف بيانات حسابي")
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(8.dp),
            title = { Text("تأكيد حذف الحساب") },
            text = {
                Text("سيتم حذف ملفك الشخصي وبياناتك المحفوظة وتسجيل خروجك فوراً من هذا الجهاز. لا يمكن التراجع عن هذا الإجراء.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onConfirmDeleteAccount()
                    },
                    shape = XButtonDefaults.shape,
                    colors = XButtonDefaults.primaryColors(),
                    border = XButtonDefaults.primaryBorder()
                ) {
                    Text("نعم، احذف بياناتي")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (showSupportDialog) {
        var ticketType by remember { mutableStateOf("support") }
        var subject by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(8.dp),
            title = { Text("إرسال رسالة للدعم") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("support" to "دعم", "suggestion" to "اقتراح", "complaint" to "شكوى").forEach { (k, lbl) ->
                            FilterChip(
                                selected = ticketType == k,
                                onClick = { ticketType = k },
                                shape = RoundedCornerShape(6.dp),
                                colors = xFilterChipColors(),
                                border = xFilterChipBorder(selected = ticketType == k),
                                label = { Text(lbl) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("العنوان") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        colors = xTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("التفاصيل") },
                        minLines = 3,
                        shape = RoundedCornerShape(8.dp),
                        colors = xTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitSupportTicket(ticketType, subject, message) { ok ->
                            if (ok) showSupportDialog = false
                        }
                    },
                    shape = XButtonDefaults.shape,
                    colors = XButtonDefaults.primaryColors(),
                    border = XButtonDefaults.primaryBorder()
                ) {
                    Text("إرسال")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSupportDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun computeDirBytes(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
}

private fun clearDir(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    val before = computeDirBytes(dir)
    dir.listFiles()?.forEach { runCatching { it.deleteRecursively() } }
    return (before - computeDirBytes(dir)).coerceAtLeast(0L)
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}
