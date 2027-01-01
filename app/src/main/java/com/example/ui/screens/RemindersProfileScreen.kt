package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AdhanAlarmPreferences
import com.example.model.PrayerType
import com.example.model.ReminderSettings
import com.example.model.TafsirScholar
import com.example.model.UserProfile
import com.example.notifications.AdhanAudioPlayer
import com.example.notifications.NourReminderScheduler
import com.example.ui.auth.signOut
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.XButtonDefaults
import com.example.ui.components.xFilterChipBorder
import com.example.ui.components.xFilterChipColors
import com.example.ui.theme.AmiriFontFamily
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.util.Locale

@Composable
fun RemindersProfileScreen(
    profile: UserProfile?,
    reminderSettings: ReminderSettings?,
    adhanPrefs: AdhanAlarmPreferences,
    selectedScholar: TafsirScholar,
    onSelectScholar: (TafsirScholar) -> Unit,
    onSaveReminders: (ReminderSettings) -> Unit,
    onSaveAdhanPreferences: (AdhanAlarmPreferences) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val isPlayingAudio by AdhanAudioPlayer.isPlaying.collectAsStateWithLifecycle()

    var workingAdhan by remember(adhanPrefs) { mutableStateOf(adhanPrefs) }
    var permissionNotice by remember { mutableStateOf<String?>(null) }

    val health = remember(permissionNotice) { NourReminderScheduler.inspectAlarmHealth(context) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionNotice = if (granted) {
            "تم منح إذن الإشعارات بنجاح."
        } else {
            "تم رفض إذن الإشعارات — يرجى السماح بها من إعدادات أندرويد لتصلك التنبيهات والأذان."
        }
    }

    val mp3PickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}
            var name = "ملف أذان MP3 محلي"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) name = cursor.getString(idx) ?: name
                }
            }
            workingAdhan = workingAdhan.copy(
                customAdhanMp3Uri = uri.toString(),
                customAdhanMp3Name = name
            )
            onSaveAdhanPreferences(workingAdhan)
            permissionNotice = "تم ربط ملف الأذان: $name"
        }
    }

    val currentUser = Firebase.auth.currentUser
    val initialRem = reminderSettings ?: ReminderSettings()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "الأذان، منبّه الفجر والتنبيهات",
                style = MaterialTheme.typography.headlineLarge,
                fontFamily = AmiriFontFamily,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        // 1. Independent Fajr Pre-Alarm (30 min before Fajr, DEFAULT ON, NEVER affected by Adhan mute!)
        item {
            LiquidGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text(
                        text = "منبّه ما قبل الفجر المستقل",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                ReminderSwitchRow(
                    title = "التنبيه قبل الفجر بـ ${workingAdhan.fajrPreAlarmMinutesBefore} دقيقة",
                    subtitle = "مفعّل افتراضياً ومستقل تماماً عن كتم الأذان — لا يتعطل بسبب إعدادات أخرى.",
                    checked = workingAdhan.fajrPreAlarmEnabled,
                    onCheckedChange = {
                        workingAdhan = workingAdhan.copy(fajrPreAlarmEnabled = it)
                        onSaveAdhanPreferences(workingAdhan)
                    }
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 30, 45, 60).forEach { mins ->
                        FilterChip(
                            selected = workingAdhan.fajrPreAlarmMinutesBefore == mins,
                            onClick = {
                                workingAdhan = workingAdhan.copy(fajrPreAlarmMinutesBefore = mins)
                                onSaveAdhanPreferences(workingAdhan)
                            },
                            shape = RoundedCornerShape(6.dp),
                            colors = xFilterChipColors(),
                            border = xFilterChipBorder(selected = workingAdhan.fajrPreAlarmMinutesBefore == mins),
                            label = { Text("$mins د") }
                        )
                    }
                }
            }
        }

        // 2. Per-Prayer Adhan Controls + Master Mute + Local MP3 Picker + Test/Stop
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        if (workingAdhan.adhanMasterMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "إعدادات الأذان للصلوات الخمس",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                ReminderSwitchRow(
                    title = "كتم صوت الأذان العام",
                    subtitle = "يكتم الأذان فقط ولا يؤثر على منبّه ما قبل الفجر المستقل.",
                    checked = workingAdhan.adhanMasterMuted,
                    onCheckedChange = {
                        workingAdhan = workingAdhan.copy(adhanMasterMuted = it)
                        onSaveAdhanPreferences(workingAdhan)
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                val prayers = listOf(
                    PrayerType.FAJR to workingAdhan.fajrAdhanEnabled,
                    PrayerType.DHUHR to workingAdhan.dhuhrAdhanEnabled,
                    PrayerType.ASR to workingAdhan.asrAdhanEnabled,
                    PrayerType.MAGHRIB to workingAdhan.maghribAdhanEnabled,
                    PrayerType.ISHA to workingAdhan.ishaAdhanEnabled
                )
                prayers.forEach { (type, isOn) ->
                    ReminderSwitchRow(
                        title = "أذان ${type.arabicName}",
                        subtitle = if (isOn && !workingAdhan.adhanMasterMuted) "مفعّل" else "مكتوم/متوقف",
                        checked = isOn,
                        onCheckedChange = { checked ->
                            workingAdhan = when (type) {
                                PrayerType.FAJR -> workingAdhan.copy(fajrAdhanEnabled = checked)
                                PrayerType.DHUHR -> workingAdhan.copy(dhuhrAdhanEnabled = checked)
                                PrayerType.ASR -> workingAdhan.copy(asrAdhanEnabled = checked)
                                PrayerType.MAGHRIB -> workingAdhan.copy(maghribAdhanEnabled = checked)
                                PrayerType.ISHA -> workingAdhan.copy(ishaAdhanEnabled = checked)
                                else -> workingAdhan
                            }
                            onSaveAdhanPreferences(workingAdhan)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { mp3PickerLauncher.launch(arrayOf("audio/mpeg", "audio/*")) },
                    shape = XButtonDefaults.shape,
                    colors = XButtonDefaults.secondaryColors(),
                    border = XButtonDefaults.secondaryBorder(),
                    modifier = Modifier.fillMaxWidth().testTag("pick_adhan_mp3_button")
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        workingAdhan.customAdhanMp3Name.ifBlank { "اختيار ملف أذان MP3 من الجهاز (اختياري)" },
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            NourReminderScheduler.sendImmediateSampleAlert(
                                context = context,
                                playTestAdhan = true,
                                customMp3Uri = workingAdhan.customAdhanMp3Uri
                            )
                            permissionNotice = "تم تشغيل اختبار الأذان وإرسال إشعار مع زر إيقاف."
                        },
                        shape = com.example.ui.components.XButtonDefaults.shape,
                        colors = com.example.ui.components.XButtonDefaults.primaryColors(),
                        border = com.example.ui.components.XButtonDefaults.primaryBorder(),
                        modifier = Modifier.weight(1f).testTag("test_adhan_button")
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("اختبار الأذان")
                    }
                    OutlinedButton(
                        onClick = {
                            AdhanAudioPlayer.stop()
                            permissionNotice = "تم إيقاف صوت الأذان."
                        },
                        enabled = isPlayingAudio,
                        shape = com.example.ui.components.XButtonDefaults.shape,
                        colors = com.example.ui.components.XButtonDefaults.secondaryColors(),
                        border = com.example.ui.components.XButtonDefaults.secondaryBorder(),
                        modifier = Modifier.testTag("stop_adhan_button")
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = "إيقاف", modifier = Modifier.size(18.dp))
                        Text("إيقاف")
                    }
                }
            }
        }

        // 3. Daily Adhkar & Friday Reminder
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "الأذكار وتذكير الجمعة",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                ReminderSwitchRow("تذكير يوم الجمعة وسورة الكهف", "كل يوم جمعة الساعة 10:00 ص", workingAdhan.fridayReminderEnabled) {
                    workingAdhan = workingAdhan.copy(fridayReminderEnabled = it)
                }
                ReminderSwitchRow("أذكار ما بعد الصلاة", "بعد دخول وقت الصلاة بـ١٥ دقيقة", workingAdhan.postPrayerAdhkarEnabled) {
                    workingAdhan = workingAdhan.copy(postPrayerAdhkarEnabled = it)
                }
                ReminderSwitchRow("أذكار الصباح", String.format(Locale.US, "%02d:%02d ص", workingAdhan.morningHour, workingAdhan.morningMinute), workingAdhan.morningAdhkarEnabled) {
                    workingAdhan = workingAdhan.copy(morningAdhkarEnabled = it)
                }
                ReminderSwitchRow("أذكار المساء", String.format(Locale.US, "%02d:%02d م", (workingAdhan.eveningHour % 12).let { if (it == 0) 12 else it }, workingAdhan.eveningMinute), workingAdhan.eveningAdhkarEnabled) {
                    workingAdhan = workingAdhan.copy(eveningAdhkarEnabled = it)
                }
                ReminderSwitchRow("أذكار النوم", String.format(Locale.US, "%02d:%02d م", (workingAdhan.sleepHour % 12).let { if (it == 0) 12 else it }, workingAdhan.sleepMinute), workingAdhan.sleepAdhkarEnabled) {
                    workingAdhan = workingAdhan.copy(sleepAdhkarEnabled = it)
                }

                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        onSaveAdhanPreferences(workingAdhan)
                        onSaveReminders(
                            initialRem.copy(
                                prayerAlertsEnabled = !workingAdhan.adhanMasterMuted,
                                morningAdhkarEnabled = workingAdhan.morningAdhkarEnabled,
                                eveningAdhkarEnabled = workingAdhan.eveningAdhkarEnabled,
                                sleepAdhkarEnabled = workingAdhan.sleepAdhkarEnabled,
                                postPrayerAdhkarEnabled = workingAdhan.postPrayerAdhkarEnabled
                            )
                        )
                        permissionNotice = "تم حفظ وجدولة الأذان ومنبّه الفجر والأذكار."
                    },
                    shape = com.example.ui.components.XButtonDefaults.shape,
                    colors = com.example.ui.components.XButtonDefaults.primaryColors(),
                    border = com.example.ui.components.XButtonDefaults.primaryBorder(),
                    modifier = Modifier.fillMaxWidth().testTag("save_reminders_button")
                ) {
                    Text("حفظ وجدولة كل التنبيهات")
                }
            }
        }

        // 4. Android Permissions & Battery Restrictions Health Disclosure
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        if (health.notificationsGranted && health.exactAlarmsAllowed && health.batteryOptimizationExempt) {
                            Icons.Rounded.CheckCircle
                        } else Icons.Rounded.BatteryAlert,
                        contentDescription = null,
                        tint = if (health.notificationsGranted && health.exactAlarmsAllowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "حالة أذونات النظام والبطارية",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "• الإشعارات: ${if (health.notificationsGranted) "مسموح" else "مرفوض"}\n" +
                        "• المنبّه الدقيق (Exact Alarm): ${if (health.exactAlarmsAllowed) "مسموح" else "مقيّد — سيعمل بأقرب وقت متاح"}\n" +
                        "• تحسين البطارية: ${if (health.batteryOptimizationExempt) "مُستثنى (أفضل موثوقية)" else "مفعّل (قد يؤخر الأذان بالخلفية)"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "ملاحظة أمانة: تتحكم شركات أجهزة أندرويد بقيود الخلفية والبطارية، لذلك لا يدّعي أي تطبيق ضماناً مطلقاً عند تقييد النظام.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !health.exactAlarmsAllowed) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                    )
                                }
                            },
                            shape = XButtonDefaults.shape,
                            colors = XButtonDefaults.secondaryColors(),
                            border = XButtonDefaults.secondaryBorder()
                        ) { Text("السماح بالمنبه الدقيق") }
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                )
                            }
                        },
                        shape = XButtonDefaults.shape,
                        colors = XButtonDefaults.secondaryColors(),
                        border = XButtonDefaults.secondaryBorder()
                    ) { Text("إعدادات التطبيق") }
                }
            }
        }

        // 5. Preferred Tafsir & Account
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile?.displayName ?: currentUser?.displayName ?: "مستخدم نور", style = MaterialTheme.typography.titleMedium)
                        Text(currentUser?.email ?: "حساب Google مرتبط", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("التفسير المعتمد المفضّل:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TafsirScholar.entries.take(2).forEach { scholar ->
                        FilterChip(
                            selected = selectedScholar == scholar,
                            onClick = { onSelectScholar(scholar) },
                            shape = RoundedCornerShape(6.dp),
                            colors = xFilterChipColors(),
                            border = xFilterChipBorder(selected = selectedScholar == scholar),
                            label = { Text(scholar.arabicName) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TafsirScholar.entries.drop(2).forEach { scholar ->
                        FilterChip(
                            selected = selectedScholar == scholar,
                            onClick = { onSelectScholar(scholar) },
                            shape = RoundedCornerShape(6.dp),
                            colors = xFilterChipColors(),
                            border = xFilterChipBorder(selected = selectedScholar == scholar),
                            label = { Text(scholar.arabicName) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (permissionNotice != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(permissionNotice.orEmpty(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { signOut(credentialManager = credentialManager, scope = scope) },
                    shape = XButtonDefaults.shape,
                    colors = XButtonDefaults.secondaryColors(),
                    border = XButtonDefaults.secondaryBorder(),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تسجيل الخروج")
                }
            }
        }
    }
}

@Composable
private fun ReminderSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
