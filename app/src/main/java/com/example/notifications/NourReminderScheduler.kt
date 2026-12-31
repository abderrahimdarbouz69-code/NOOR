package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.AdhanAlarmPreferences
import com.example.model.DailyPrayerSchedule
import com.example.model.PrayerType
import com.example.model.ReminderSettings
import java.util.Calendar

data class AlarmHealthReport(
    val notificationsGranted: Boolean,
    val exactAlarmsAllowed: Boolean,
    val batteryOptimizationExempt: Boolean
)

object NourReminderScheduler {

    const val CHANNEL_PRAYER = "nour_prayer_channel"
    const val CHANNEL_FAJR_PRE_ALARM = "nour_fajr_pre_alarm_channel"
    const val CHANNEL_ADHKAR = "nour_adhkar_channel"
    const val CHANNEL_FRIDAY = "nour_friday_channel"

    private const val RC_FAJR_PRE_ALARM = 299
    private const val RC_FRIDAY_REMINDER = 401

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return

            val prayerChannel = NotificationChannel(
                CHANNEL_PRAYER,
                context.getString(R.string.channel_prayer_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_prayer_desc)
            }

            val fajrPreChannel = NotificationChannel(
                CHANNEL_FAJR_PRE_ALARM,
                "منبّه ما قبل الفجر (مستقل)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "منبّه الاستيقاظ قبل صلاة الفجر بـ٣٠ دقيقة — مستقل تماماً عن كتم الأذان."
            }

            val adhkarChannel = NotificationChannel(
                CHANNEL_ADHKAR,
                context.getString(R.string.channel_adhkar_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_adhkar_desc)
            }

            val fridayChannel = NotificationChannel(
                CHANNEL_FRIDAY,
                "تذكير يوم الجمعة",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "تذكير بسورة الكهف والصلاة على النبي ﷺ وصلاة الجمعة."
            }

            manager.createNotificationChannel(prayerChannel)
            manager.createNotificationChannel(fajrPreChannel)
            manager.createNotificationChannel(adhkarChannel)
            manager.createNotificationChannel(fridayChannel)
        }
    }

    fun inspectAlarmHealth(context: Context): AlarmHealthReport {
        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true

        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val exactAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager?.canScheduleExactAlarms() ?: false
        } else true

        val pm = context.getSystemService(PowerManager::class.java)
        val batteryExempt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false
        } else true

        return AlarmHealthReport(
            notificationsGranted = notifGranted,
            exactAlarmsAllowed = exactAllowed,
            batteryOptimizationExempt = batteryExempt
        )
    }

    fun syncReminders(
        context: Context,
        settings: ReminderSettings,
        schedule: DailyPrayerSchedule?
    ) {
        val adapted = AdhanAlarmPreferences(
            fajrAdhanEnabled = settings.prayerAlertsEnabled,
            dhuhrAdhanEnabled = settings.prayerAlertsEnabled,
            asrAdhanEnabled = settings.prayerAlertsEnabled,
            maghribAdhanEnabled = settings.prayerAlertsEnabled,
            ishaAdhanEnabled = settings.prayerAlertsEnabled,
            postPrayerAdhkarEnabled = settings.postPrayerAdhkarEnabled,
            morningAdhkarEnabled = settings.morningAdhkarEnabled,
            eveningAdhkarEnabled = settings.eveningAdhkarEnabled,
            sleepAdhkarEnabled = settings.sleepAdhkarEnabled,
            morningHour = settings.morningHour.toInt(),
            morningMinute = settings.morningMinute.toInt(),
            eveningHour = settings.eveningHour.toInt(),
            eveningMinute = settings.eveningMinute.toInt(),
            sleepHour = settings.sleepHour.toInt(),
            sleepMinute = settings.sleepMinute.toInt()
        )
        syncAllFromPreferences(context, adapted, schedule)
    }

    fun syncAllFromPreferences(
        context: Context,
        prefs: AdhanAlarmPreferences,
        schedule: DailyPrayerSchedule?
    ) {
        ensureChannels(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return

        val prayerTypes = listOf(
            PrayerType.FAJR to 101,
            PrayerType.DHUHR to 102,
            PrayerType.ASR to 103,
            PrayerType.MAGHRIB to 104,
            PrayerType.ISHA to 105
        )

        prayerTypes.forEach { (type, requestCode) ->
            val slot = schedule?.slots?.firstOrNull { it.type == type }
            val enabled = prefs.isPrayerAdhanEnabled(type.key) && !prefs.adhanMasterMuted
            if (enabled && slot != null) {
                scheduleAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = requestCode,
                    hour = slot.hour,
                    minute = slot.minute,
                    channelId = CHANNEL_PRAYER,
                    title = "حان الآن وقت صلاة ${type.arabicName}",
                    body = "حيّ على الصلاة — ${schedule.cityName} (${slot.formattedTime})",
                    playAudio = true,
                    isPreFajrAlarm = false
                )
            } else {
                cancelAlarm(context, alarmManager, requestCode)
            }

            // Post-prayer Adhkar (independent of Adhan mute)
            val postCode = requestCode + 100
            if (prefs.postPrayerAdhkarEnabled && slot != null) {
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, slot.hour)
                    set(Calendar.MINUTE, slot.minute)
                    add(Calendar.MINUTE, 15)
                }
                scheduleAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = postCode,
                    hour = cal.get(Calendar.HOUR_OF_DAY),
                    minute = cal.get(Calendar.MINUTE),
                    channelId = CHANNEL_ADHKAR,
                    title = "أذكار ما بعد صلاة ${type.arabicName}",
                    body = "استغفر الله ثلاثاً، اللهم أنت السلام ومنك السلام — افتح الأذكار في نور.",
                    playAudio = false,
                    isPreFajrAlarm = false
                )
            } else {
                cancelAlarm(context, alarmManager, postCode)
            }
        }

        // Independent Fajr pre-alarm (DEFAULT ON, 30 min before Fajr, NEVER muted by adhanMasterMuted!)
        val fajrSlot = schedule?.slots?.firstOrNull { it.type == PrayerType.FAJR }
        if (prefs.fajrPreAlarmEnabled && fajrSlot != null) {
            val preCal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, fajrSlot.hour)
                set(Calendar.MINUTE, fajrSlot.minute)
                add(Calendar.MINUTE, -prefs.fajrPreAlarmMinutesBefore.coerceIn(5, 120))
            }
            scheduleAlarm(
                context = context,
                alarmManager = alarmManager,
                requestCode = RC_FAJR_PRE_ALARM,
                hour = preCal.get(Calendar.HOUR_OF_DAY),
                minute = preCal.get(Calendar.MINUTE),
                channelId = CHANNEL_FAJR_PRE_ALARM,
                title = "منبّه ما قبل الفجر (${prefs.fajrPreAlarmMinutesBefore} دقيقة)",
                body = "استيقظ لقيام الليل والاستعداد لصلاة الفجر (${fajrSlot.formattedTime}). هذا المنبّه مستقل عن كتم الأذان.",
                playAudio = true,
                isPreFajrAlarm = true
            )
        } else {
            cancelAlarm(context, alarmManager, RC_FAJR_PRE_ALARM)
        }

        // Daily Adhkar
        if (prefs.morningAdhkarEnabled) {
            scheduleAlarm(
                context, alarmManager, 301,
                prefs.morningHour, prefs.morningMinute,
                CHANNEL_ADHKAR,
                "موعد أذكار الصباح",
                "حصّن يومك بأذكار الصباح وآية الكرسي وسيد الاستغفار.",
                playAudio = false, isPreFajrAlarm = false
            )
        } else cancelAlarm(context, alarmManager, 301)

        if (prefs.eveningAdhkarEnabled) {
            scheduleAlarm(
                context, alarmManager, 302,
                prefs.eveningHour, prefs.eveningMinute,
                CHANNEL_ADHKAR,
                "موعد أذكار المساء",
                "أمسينا وأمسى الملك لله — حان وقت أذكار المساء.",
                playAudio = false, isPreFajrAlarm = false
            )
        } else cancelAlarm(context, alarmManager, 302)

        if (prefs.sleepAdhkarEnabled) {
            scheduleAlarm(
                context, alarmManager, 303,
                prefs.sleepHour, prefs.sleepMinute,
                CHANNEL_ADHKAR,
                "أذكار النوم",
                "باسمك ربي وضعت جنبي — لا تنسَ المعوذات وخواتيم البقرة قبل النوم.",
                playAudio = false, isPreFajrAlarm = false
            )
        } else cancelAlarm(context, alarmManager, 303)

        // Friday Reminder (weekly Friday morning 10:00)
        if (prefs.fridayReminderEnabled) {
            scheduleWeeklyFridayReminder(context, alarmManager)
        } else {
            cancelAlarm(context, alarmManager, RC_FRIDAY_REMINDER)
        }
    }

    fun sendImmediateSampleAlert(context: Context, playTestAdhan: Boolean = false, customMp3Uri: String = "") {
        ensureChannels(context)
        NourReminderReceiver.postNotification(
            context = context,
            channelId = CHANNEL_PRAYER,
            notificationId = 999,
            title = if (playTestAdhan) "اختبار الأذان — نور" else "تنبيهات نور مفعّلة بنجاح",
            body = "اضغط على «إيقاف الصوت» من الإشعار أو من إعدادات الأذان لإيقاف التشغيل.",
            showStopAudioAction = playTestAdhan
        )
        if (playTestAdhan) {
            AdhanAudioPlayer.play(context, customMp3Uri, useAlarmStream = true)
        }
    }

    private fun scheduleAlarm(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        hour: Int,
        minute: Int,
        channelId: String,
        title: String,
        body: String,
        playAudio: Boolean,
        isPreFajrAlarm: Boolean
    ) {
        val triggerCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val intent = Intent(context, NourReminderReceiver::class.java).apply {
            putExtra(NourReminderReceiver.EXTRA_CHANNEL_ID, channelId)
            putExtra(NourReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(NourReminderReceiver.EXTRA_TITLE, title)
            putExtra(NourReminderReceiver.EXTRA_BODY, body)
            putExtra(NourReminderReceiver.EXTRA_PLAY_AUDIO, playAudio)
            putExtra(NourReminderReceiver.EXTRA_IS_PRE_FAJR_ALARM, isPreFajrAlarm)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true

        try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerCal.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerCal.timeInMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                triggerCal.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
        }
    }

    private fun scheduleWeeklyFridayReminder(context: Context, alarmManager: AlarmManager) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, Calendar.FRIDAY)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.WEEK_OF_YEAR, 1)
            }
        }
        val intent = Intent(context, NourReminderReceiver::class.java).apply {
            putExtra(NourReminderReceiver.EXTRA_CHANNEL_ID, CHANNEL_FRIDAY)
            putExtra(NourReminderReceiver.EXTRA_NOTIFICATION_ID, RC_FRIDAY_REMINDER)
            putExtra(NourReminderReceiver.EXTRA_TITLE, "جمعة مباركة — لا تنسَ سورة الكهف")
            putExtra(NourReminderReceiver.EXTRA_BODY, "أكثر من الصلاة على النبي ﷺ واقرأ سورة الكهف وتهيّأ لصلاة الجمعة.")
            putExtra(NourReminderReceiver.EXTRA_PLAY_AUDIO, false)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            RC_FRIDAY_REMINDER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY * 7L,
            pendingIntent
        )
    }

    private fun cancelAlarm(context: Context, alarmManager: AlarmManager, requestCode: Int) {
        val intent = Intent(context, NourReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
