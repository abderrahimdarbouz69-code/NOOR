package com.example.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Real Android MediaPlayer wrapper for Adhan MP3 playback and independent Fajr wake-up alarm.
 * Supports user-selected local MP3 files (zero storage permission via OpenDocument URI)
 * with graceful fallback to the device's system alarm/notification tone.
 */
object AdhanAudioPlayer {

    private var player: MediaPlayer? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    fun play(context: Context, customMp3Uri: String, useAlarmStream: Boolean = true) {
        stop()
        val appCtx = context.applicationContext
        val uri: Uri? = when {
            customMp3Uri.isNotBlank() -> runCatching { Uri.parse(customMp3Uri) }.getOrNull()
            else -> null
        }

        val candidates = listOfNotNull(
            uri,
            RingtoneManager.getDefaultUri(
                if (useAlarmStream) RingtoneManager.TYPE_ALARM else RingtoneManager.TYPE_NOTIFICATION
            ),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        )

        val audioUsage = if (useAlarmStream) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION

        for (candidate in candidates) {
            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(audioUsage)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(appCtx, candidate)
                    setOnCompletionListener { stop() }
                    setOnErrorListener { _, _, _ ->
                        stop()
                        true
                    }
                    prepare()
                    start()
                }
                player = mp
                _isPlaying.value = true
                return
            } catch (_: Exception) {
                // Try next fallback URI safely
            }
        }
    }

    fun stop() {
        try {
            player?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        } catch (_: Exception) {
        } finally {
            player = null
            _isPlaying.value = false
        }
    }
}
