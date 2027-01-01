package com.example.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.NourPreferencesStore
import com.example.domain.PrayerTimeCalculator

class NourReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                val store = NourPreferencesStore(context)
                val settings = store.current
                val (cityName, lat, lng) = if (!settings.hasExplicitLocation) {
                    val detected = PrayerTimeCalculator.detectDefaultCityFromTimeZone()
                    store.saveAutoDetectedLocation(detected.arabicName, detected.latitude, detected.longitude)
                    Triple(detected.arabicName, detected.latitude, detected.longitude)
                } else {
                    Triple(settings.cityName, settings.latitude, settings.longitude)
                }
                val schedule = PrayerTimeCalculator.calculateDailySchedule(
                    cityName = cityName,
                    latitude = lat,
                    longitude = lng,
                    adhanPrefs = settings.adhanPrefs
                )
                NourReminderScheduler.syncAllFromPreferences(context, settings.adhanPrefs, schedule)
                return
            }

            ACTION_STOP_ADHAN -> {
                AdhanAudioPlayer.stop()
                val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
                if (notificationId >= 0) {
                    NotificationManagerCompat.from(context).cancel(notificationId)
                }
                return
            }
        }

        val title = intent.getStringExtra(EXTRA_TITLE) ?: "تذكير من نور"
        val body = intent.getStringExtra(EXTRA_BODY) ?: "حان وقت الذكر والصلاة"
        val channelId = intent.getStringExtra(EXTRA_CHANNEL_ID) ?: NourReminderScheduler.CHANNEL_ADHKAR
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 1001)
        val shouldPlayAudio = intent.getBooleanExtra(EXTRA_PLAY_AUDIO, false)
        val isPreFajrAlarm = intent.getBooleanExtra(EXTRA_IS_PRE_FAJR_ALARM, false)

        NourReminderScheduler.ensureChannels(context)
        postNotification(
            context = context,
            channelId = channelId,
            notificationId = notificationId,
            title = title,
            body = body,
            showStopAudioAction = shouldPlayAudio
        )

        if (shouldPlayAudio) {
            val prefs = NourPreferencesStore(context).current.adhanPrefs
            // Independent Fajr pre-alarm ALWAYS plays even if Adhan master mute is ON
            if (isPreFajrAlarm || !prefs.adhanMasterMuted) {
                AdhanAudioPlayer.play(
                    context = context,
                    customMp3Uri = if (isPreFajrAlarm) "" else prefs.customAdhanMp3Uri,
                    useAlarmStream = isPreFajrAlarm
                )
            }
        }
    }

    companion object {
        const val ACTION_STOP_ADHAN = "com.example.nour.ACTION_STOP_ADHAN"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_CHANNEL_ID = "extra_channel_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_PLAY_AUDIO = "extra_play_audio"
        const val EXTRA_IS_PRE_FAJR_ALARM = "extra_is_pre_fajr_alarm"

        fun postNotification(
            context: Context,
            channelId: String,
            notificationId: Int,
            title: String,
            body: String,
            showStopAudioAction: Boolean = false
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_stat_noor)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)

            if (showStopAudioAction) {
                val stopIntent = Intent(context, NourReminderReceiver::class.java).apply {
                    action = ACTION_STOP_ADHAN
                    putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                }
                val stopPending = PendingIntent.getBroadcast(
                    context,
                    notificationId + 5000,
                    stopIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(0, "إيقاف الصوت", stopPending)
            }

            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }
}
