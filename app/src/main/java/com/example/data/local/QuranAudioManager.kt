package com.example.data.local

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class QuranReciter(
    val id: String,
    val arabicName: String,
    val latinName: String
)

data class QuranAudioState(
    val reciter: QuranReciter = QuranAudioManager.RECITERS.first(),
    val surahNumber: Int = 1,
    val surahName: String = "الفاتحة",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val speed: Float = 1.0f,
    val isOfflineAvailable: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedSurahsBytes: Long = 0L,
    val errorMessage: String? = null
)

class QuranAudioManager(
    context: Context,
    private val preferencesStore: NourPreferencesStore
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val audioDir = File(appContext.filesDir, "quran_audio").apply { mkdirs() }

    private val downloadClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private var player: MediaPlayer? = null
    private var progressJob: Job? = null
    private var downloadJob: Job? = null
    private var loadedSourceKey: String? = null

    private val _state = MutableStateFlow(
        run {
            val saved = preferencesStore.current
            val reciter = RECITERS.firstOrNull { it.id == saved.lastReciterId } ?: RECITERS.first()
            val file = localFileFor(reciter.id, saved.lastAudioSurah)
            QuranAudioState(
                reciter = reciter,
                surahNumber = saved.lastAudioSurah,
                positionMs = saved.lastAudioPositionMs,
                speed = saved.audioPlaybackSpeed,
                isOfflineAvailable = file.exists() && file.length() > 1024L,
                downloadedSurahsBytes = computeTotalAudioBytes()
            )
        }
    )
    val state: StateFlow<QuranAudioState> = _state.asStateFlow()

    fun selectReciter(reciter: QuranReciter, currentSurah: Int, surahName: String) {
        val wasPlaying = _state.value.isPlaying
        stopInternal(savePos = false)
        val file = localFileFor(reciter.id, currentSurah)
        _state.update {
            it.copy(
                reciter = reciter,
                surahNumber = currentSurah,
                surahName = surahName,
                positionMs = 0,
                durationMs = 0,
                isOfflineAvailable = file.exists() && file.length() > 1024L,
                errorMessage = null
            )
        }
        preferencesStore.saveAudioState(reciter.id, currentSurah, 0, _state.value.speed)
        if (wasPlaying) {
            playOrPause(currentSurah, surahName)
        }
    }

    fun syncSurahContext(surahNumber: Int, surahName: String) {
        val current = _state.value
        val file = localFileFor(current.reciter.id, surahNumber)
        val offline = file.exists() && file.length() > 1024L
        if (current.surahNumber != surahNumber) {
            val savedPos = if (preferencesStore.current.lastAudioSurah == surahNumber &&
                preferencesStore.current.lastReciterId == current.reciter.id
            ) preferencesStore.current.lastAudioPositionMs else 0
            _state.update {
                it.copy(
                    surahNumber = surahNumber,
                    surahName = surahName,
                    isOfflineAvailable = offline,
                    positionMs = if (it.isPlaying) it.positionMs else savedPos,
                    downloadedSurahsBytes = computeTotalAudioBytes()
                )
            }
        } else {
            _state.update {
                it.copy(
                    surahName = surahName,
                    isOfflineAvailable = offline,
                    downloadedSurahsBytes = computeTotalAudioBytes()
                )
            }
        }
    }

    fun setSpeed(speed: Float) {
        val safeSpeed = speed.coerceIn(0.75f, 1.5f)
        _state.update { it.copy(speed = safeSpeed) }
        preferencesStore.saveAudioState(
            _state.value.reciter.id,
            _state.value.surahNumber,
            _state.value.positionMs,
            safeSpeed
        )
        player?.let { mp ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && mp.isPlaying) {
                runCatching {
                    mp.playbackParams = PlaybackParams().setSpeed(safeSpeed)
                }
            }
        }
    }

    fun seekTo(positionMs: Int) {
        val clamped = positionMs.coerceIn(0, _state.value.durationMs.coerceAtLeast(positionMs))
        _state.update { it.copy(positionMs = clamped) }
        player?.let { mp ->
            runCatching { mp.seekTo(clamped) }
        }
        preferencesStore.saveAudioState(
            _state.value.reciter.id,
            _state.value.surahNumber,
            clamped,
            _state.value.speed
        )
    }

    fun playOrPause(surahNumber: Int, surahName: String) {
        val cur = _state.value
        val targetKey = "${cur.reciter.id}_$surahNumber"
        val existing = player

        if (existing != null && loadedSourceKey == targetKey) {
            if (existing.isPlaying) {
                existing.pause()
                val pos = runCatching { existing.currentPosition }.getOrDefault(cur.positionMs)
                _state.update { it.copy(isPlaying = false, positionMs = pos) }
                progressJob?.cancel()
                preferencesStore.saveAudioState(cur.reciter.id, surahNumber, pos, cur.speed)
            } else {
                existing.start()
                applySpeed(existing, cur.speed)
                _state.update { it.copy(isPlaying = true, errorMessage = null) }
                startProgressLoop()
            }
            return
        }

        // Load new source (prefer real downloaded offline MP3 if available)
        stopInternal(savePos = true)
        val localFile = localFileFor(cur.reciter.id, surahNumber)
        val useLocal = localFile.exists() && localFile.length() > 1024L
        val sourceUri = if (useLocal) {
            localFile.absolutePath
        } else {
            streamUrlFor(cur.reciter.id, surahNumber)
        }
        val resumeMs = if (preferencesStore.current.lastAudioSurah == surahNumber &&
            preferencesStore.current.lastReciterId == cur.reciter.id
        ) preferencesStore.current.lastAudioPositionMs else 0

        _state.update {
            it.copy(
                surahNumber = surahNumber,
                surahName = surahName,
                isBuffering = true,
                isPlaying = false,
                isOfflineAvailable = useLocal,
                errorMessage = null
            )
        }

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(sourceUri)
                setOnPreparedListener { ready ->
                    val dur = runCatching { ready.duration }.getOrDefault(0)
                    if (resumeMs in 1000 until (dur - 2000)) {
                        runCatching { ready.seekTo(resumeMs) }
                    }
                    ready.start()
                    applySpeed(ready, _state.value.speed)
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = true,
                            durationMs = dur,
                            positionMs = resumeMs.coerceAtMost(dur),
                            errorMessage = null
                        )
                    }
                    startProgressLoop()
                }
                setOnCompletionListener {
                    progressJob?.cancel()
                    _state.update { it.copy(isPlaying = false, positionMs = 0) }
                    preferencesStore.saveAudioState(_state.value.reciter.id, surahNumber, 0, _state.value.speed)
                }
                setOnErrorListener { _, _, _ ->
                    progressJob?.cancel()
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = false,
                            errorMessage = "تعذّر تشغيل التلاوة. تحقق من الاتصال بالإنترنت أو قم بتنزيل السورة للاستماع دون اتصال."
                        )
                    }
                    true
                }
                prepareAsync()
            }
            player = mp
            loadedSourceKey = targetKey
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = "تعذّر تهيئة مشغّل التلاوة: ${e.localizedMessage ?: "خطأ غير متوقع"}"
                )
            }
        }
    }

    fun downloadSurahOffline(surahNumber: Int, surahName: String) {
        if (_state.value.isDownloading) return
        val reciterId = _state.value.reciter.id
        val destFile = localFileFor(reciterId, surahNumber)
        val tmpFile = File(audioDir, "${reciterId}_$surahNumber.part")

        downloadJob?.cancel()
        downloadJob = scope.launch {
            _state.update {
                it.copy(
                    surahNumber = surahNumber,
                    surahName = surahName,
                    isDownloading = true,
                    downloadProgress = 0f,
                    errorMessage = null
                )
            }

            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val url = streamUrlFor(reciterId, surahNumber)
                    val request = Request.Builder().url(url).build()
                    downloadClient.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            throw IllegalStateException("HTTP ${response.code}")
                        }
                        val body = response.body ?: throw IllegalStateException("Empty body")
                        val total = body.contentLength()
                        var copied = 0L
                        body.byteStream().use { input ->
                            FileOutputStream(tmpFile).use { output ->
                                val buffer = ByteArray(16 * 1024)
                                var read: Int
                                while (input.read(buffer).also { read = it } != -1) {
                                    output.write(buffer, 0, read)
                                    copied += read
                                    if (total > 0L) {
                                        val prog = (copied.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                        _state.update { s -> s.copy(downloadProgress = prog) }
                                    }
                                }
                            }
                        }
                        if (destFile.exists()) destFile.delete()
                        if (!tmpFile.renameTo(destFile)) {
                            tmpFile.copyTo(destFile, overwrite = true)
                            tmpFile.delete()
                        }
                    }
                }
            }

            result.fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            isDownloading = false,
                            downloadProgress = 1f,
                            isOfflineAvailable = true,
                            downloadedSurahsBytes = computeTotalAudioBytes(),
                            errorMessage = null
                        )
                    }
                },
                onFailure = { e ->
                    runCatching { tmpFile.delete() }
                    _state.update {
                        it.copy(
                            isDownloading = false,
                            downloadProgress = 0f,
                            errorMessage = "فشل تنزيل التلاوة: ${e.localizedMessage ?: "تحقق من الشبكة"}"
                        )
                    }
                }
            )
        }
    }

    fun deleteSurahOffline(surahNumber: Int) {
        val reciterId = _state.value.reciter.id
        if (loadedSourceKey == "${reciterId}_$surahNumber" && _state.value.isPlaying) {
            stopInternal(savePos = false)
        }
        runCatching { localFileFor(reciterId, surahNumber).delete() }
        _state.update {
            it.copy(
                isOfflineAvailable = false,
                downloadedSurahsBytes = computeTotalAudioBytes()
            )
        }
    }

    fun clearAllDownloads(): Long {
        stopInternal(savePos = false)
        val freed = computeTotalAudioBytes()
        audioDir.listFiles()?.forEach { runCatching { it.delete() } }
        _state.update {
            it.copy(
                isOfflineAvailable = false,
                downloadedSurahsBytes = 0L
            )
        }
        return freed
    }

    fun computeTotalAudioBytes(): Long =
        audioDir.listFiles()?.sumOf { it.length() } ?: 0L

    fun release() {
        downloadJob?.cancel()
        stopInternal(savePos = true)
    }

    private fun stopInternal(savePos: Boolean) {
        progressJob?.cancel()
        player?.let { mp ->
            if (savePos) {
                val pos = runCatching { mp.currentPosition }.getOrDefault(0)
                preferencesStore.saveAudioState(
                    _state.value.reciter.id,
                    _state.value.surahNumber,
                    pos,
                    _state.value.speed
                )
            }
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
        player = null
        loadedSourceKey = null
        _state.update { it.copy(isPlaying = false, isBuffering = false) }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            var tick = 0
            while (isActive) {
                val mp = player ?: break
                if (runCatching { mp.isPlaying }.getOrDefault(false)) {
                    val pos = runCatching { mp.currentPosition }.getOrDefault(0)
                    val dur = runCatching { mp.duration }.getOrDefault(0)
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }
                    tick++
                    if (tick % 5 == 0) {
                        preferencesStore.saveAudioState(
                            _state.value.reciter.id,
                            _state.value.surahNumber,
                            pos,
                            _state.value.speed
                        )
                    }
                }
                delay(1000L)
            }
        }
    }

    private fun applySpeed(mp: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching { mp.playbackParams = PlaybackParams().setSpeed(speed.coerceIn(0.75f, 1.5f)) }
        }
    }

    private fun localFileFor(reciterId: String, surahNumber: Int): File =
        File(audioDir, "${reciterId}_${surahNumber.coerceIn(1, 114)}.mp3")

    private fun streamUrlFor(reciterId: String, surahNumber: Int): String =
        "https://cdn.islamic.network/quran/audio-surah/128/$reciterId/${surahNumber.coerceIn(1, 114)}.mp3"

    companion object {
        val RECITERS = listOf(
            QuranReciter("ar.alafasy", "مشاري العفاسي", "Alafasy"),
            QuranReciter("ar.husary", "محمود خليل الحصري", "Al-Husary"),
            QuranReciter("ar.minshawi", "محمد صديق المنشاوي", "Al-Minshawi"),
            QuranReciter("ar.abdulbasitmurattal", "عبد الباسط عبد الصمد", "Abdul Basit")
        )
    }
}
