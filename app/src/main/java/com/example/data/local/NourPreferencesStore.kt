package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppLanguage(val code: String, val nativeLabel: String, val isRtl: Boolean) {
    AR("ar", "العربية", true),
    FR("fr", "Français", false),
    EN("en", "English", false);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: AR
    }
}

enum class QuranReaderTheme(val id: String, val arabicLabel: String) {
    DARK_EMERALD("dark_emerald", "داكن زمردي"),
    AMOLED_NIGHT("amoled_night", "ليلي داكن"),
    WARM_SEPIA("warm_sepia", "ورق دافئ"),
    LIGHT_CRISP("light_crisp", "نهاري ناصع");

    companion object {
        fun fromId(id: String?): QuranReaderTheme =
            entries.firstOrNull { it.id == id } ?: AMOLED_NIGHT
    }
}

enum class QuranDisplayMode(val id: String, val arabicLabel: String) {
    GROUPED_MUSHAF("grouped", "مصحف متصل"),
    VERSE_BY_VERSE("verse_by_verse", "آية بآية"),
    MUSHAF_PAGES("mushaf_pages", "صفحات المصحف");

    companion object {
        fun fromId(id: String?): QuranDisplayMode =
            entries.firstOrNull { it.id == id } ?: GROUPED_MUSHAF
    }
}

enum class PrayerCalcMethod(
    val id: String,
    val arabicName: String,
    val frenchName: String,
    val englishName: String,
    val aladhanMethodId: Int,
    val fajrAngle: Double,
    val ishaAngle: Double
) {
    UMM_AL_QURA("umm_al_qura", "أم القرى (مكة)", "Oumm al-Qura", "Umm al-Qura (Makkah)", 4, 18.5, 17.5),
    MWL("mwl", "رابطة العالم الإسلامي", "Ligue Islamique Mondiale", "Muslim World League", 3, 18.0, 17.0),
    EGYPT("egypt", "الهيئة المصرية", "Autorité Égyptienne", "Egyptian General Authority", 5, 19.5, 17.5),
    ISNA("isna", "ISNA أمريكا الشمالية", "ISNA Amérique du Nord", "ISNA North America", 2, 15.0, 15.0),
    KARACHI("karachi", "جامعة كراتشي", "Université de Karachi", "Univ. of Islamic Sciences, Karachi", 1, 18.0, 18.0);

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.AR -> arabicName
        AppLanguage.FR -> frenchName
        AppLanguage.EN -> englishName
    }

    companion object {
        fun fromId(id: String?): PrayerCalcMethod =
            entries.firstOrNull { it.id == id } ?: UMM_AL_QURA
    }
}

data class AdhanAlarmPreferences(
    val adhanMasterMuted: Boolean = false,
    val fajrAdhanEnabled: Boolean = true,
    val dhuhrAdhanEnabled: Boolean = true,
    val asrAdhanEnabled: Boolean = true,
    val maghribAdhanEnabled: Boolean = true,
    val ishaAdhanEnabled: Boolean = true,
    // Independent 30-min-before-Fajr alarm — enabled by default and completely independent from Adhan mute
    val fajrPreAlarmEnabled: Boolean = true,
    val fajrPreAlarmMinutesBefore: Int = 30,
    val fridayReminderEnabled: Boolean = true,
    val postPrayerAdhkarEnabled: Boolean = true,
    val morningAdhkarEnabled: Boolean = true,
    val eveningAdhkarEnabled: Boolean = true,
    val sleepAdhkarEnabled: Boolean = true,
    val morningHour: Int = 6,
    val morningMinute: Int = 0,
    val eveningHour: Int = 17,
    val eveningMinute: Int = 0,
    val sleepHour: Int = 22,
    val sleepMinute: Int = 30,
    val customAdhanMp3Uri: String = "",
    val customAdhanMp3Name: String = "",
    val calcMethod: PrayerCalcMethod = PrayerCalcMethod.UMM_AL_QURA,
    val fajrOffsetMin: Int = 0,
    val dhuhrOffsetMin: Int = 0,
    val asrOffsetMin: Int = 0,
    val maghribOffsetMin: Int = 0,
    val ishaOffsetMin: Int = 0,
    val useLocalMosqueSchedule: Boolean = false,
    val mosqueName: String = ""
) {
    fun isPrayerAdhanEnabled(key: String): Boolean = when (key) {
        "fajr" -> fajrAdhanEnabled
        "dhuhr" -> dhuhrAdhanEnabled
        "asr" -> asrAdhanEnabled
        "maghrib" -> maghribAdhanEnabled
        "isha" -> ishaAdhanEnabled
        else -> false
    }

    fun offsetForPrayer(key: String): Int = when (key) {
        "fajr" -> fajrOffsetMin
        "dhuhr" -> dhuhrOffsetMin
        "asr" -> asrOffsetMin
        "maghrib" -> maghribOffsetMin
        "isha" -> ishaOffsetMin
        else -> 0
    }
}

data class LocalNourSettings(
    val acceptedPolicyVersion: String = "",
    val acceptedPolicyTimestamp: Long = 0L,
    val language: AppLanguage = AppLanguage.AR,
    val fontScale: Float = 1.0f,
    val darkModeEnabled: Boolean = true,
    val cosmeticTheme: String = NourPreferencesStore.DEFAULT_COSMETIC_THEME,
    val cityName: String = "مكة المكرمة",
    val latitude: Double = 21.4225,
    val longitude: Double = 39.8262,
    val hasExplicitLocation: Boolean = false,
    val lastSurahNumber: Int = 1,
    val lastAyahNumber: Int = 1,
    val dailyQuranGoalVerses: Int = 20,
    val lastReciterId: String = "ar.alafasy",
    val audioPlaybackSpeed: Float = 1.0f,
    val lastAudioSurah: Int = 1,
    val lastAudioPositionMs: Int = 0,
    val autoplayVideos: Boolean = false,
    val dataSaverEnabled: Boolean = false,
    val allowDirectMessages: Boolean = true,
    val profileVisibility: String = "public",
    val postDraftText: String = "",
    val quranFontSizeSp: Float = 26f,
    val quranLineHeightMult: Float = 1.95f,
    val quranReaderTheme: QuranReaderTheme = QuranReaderTheme.AMOLED_NIGHT,
    val quranDisplayMode: QuranDisplayMode = QuranDisplayMode.GROUPED_MUSHAF,
    val recentSearches: List<String> = emptyList(),
    val adhanPrefs: AdhanAlarmPreferences = AdhanAlarmPreferences()
)

class NourPreferencesStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settingsFlow = MutableStateFlow(readAll())
    val settingsFlow: StateFlow<LocalNourSettings> = _settingsFlow.asStateFlow()

    val current: LocalNourSettings
        get() = _settingsFlow.value

    fun hasAcceptedCurrentPolicy(): Boolean =
        current.acceptedPolicyVersion == CURRENT_POLICY_VERSION && current.acceptedPolicyTimestamp > 0L

    fun acceptCurrentPolicy(): Long {
        val ts = System.currentTimeMillis()
        prefs.edit()
            .putString(KEY_POLICY_VERSION, CURRENT_POLICY_VERSION)
            .putLong(KEY_POLICY_TIMESTAMP, ts)
            .apply()
        refresh()
        return ts
    }

    fun setLanguage(lang: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, lang.code).apply()
        refresh()
    }

    fun setFontScale(scale: Float) {
        prefs.edit().putFloat(KEY_FONT_SCALE, scale.coerceIn(0.85f, 1.35f)).apply()
        refresh()
    }

    fun setDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
        refresh()
    }

    fun hasExplicitCosmeticTheme(): Boolean = prefs.contains(KEY_COSMETIC_THEME)

    fun setCosmeticTheme(themeId: String) {
        val safeTheme = if (themeId in ALLOWED_COSMETIC_THEMES) themeId else DEFAULT_COSMETIC_THEME
        prefs.edit().putString(KEY_COSMETIC_THEME, safeTheme).apply()
        refresh()
    }

    fun saveQuranDisplayMode(mode: QuranDisplayMode) {
        prefs.edit().putString(KEY_QURAN_DISPLAY_MODE, mode.id).apply()
        refresh()
    }

    fun saveLocation(cityName: String, latitude: Double, longitude: Double, explicit: Boolean = true) {
        prefs.edit()
            .putString(KEY_CITY_NAME, cityName.ifBlank { "مكة المكرمة" })
            .putString(KEY_LAT, latitude.toString())
            .putString(KEY_LNG, longitude.toString())
            .putBoolean(KEY_HAS_EXPLICIT_LOCATION, explicit)
            .apply()
        refresh()
    }

    fun saveAutoDetectedLocation(cityName: String, latitude: Double, longitude: Double) {
        saveLocation(cityName, latitude, longitude, explicit = false)
    }

    fun saveLastRead(surahNumber: Int, ayahNumber: Int) {
        prefs.edit()
            .putInt(KEY_LAST_SURAH, surahNumber.coerceIn(1, 114))
            .putInt(KEY_LAST_AYAH, ayahNumber.coerceIn(1, 286))
            .apply()
        refresh()
    }

    fun setDailyQuranGoal(verses: Int) {
        prefs.edit().putInt(KEY_DAILY_GOAL, verses.coerceIn(5, 300)).apply()
        refresh()
    }

    fun saveAudioState(reciterId: String, surah: Int, positionMs: Int, speed: Float) {
        prefs.edit()
            .putString(KEY_RECITER_ID, reciterId)
            .putInt(KEY_AUDIO_SURAH, surah.coerceIn(1, 114))
            .putInt(KEY_AUDIO_POS_MS, positionMs.coerceAtLeast(0))
            .putFloat(KEY_AUDIO_SPEED, speed.coerceIn(0.5f, 2.0f))
            .apply()
        refresh()
    }

    fun setDataAndPrivacy(
        autoplayVideos: Boolean? = null,
        dataSaverEnabled: Boolean? = null,
        allowDirectMessages: Boolean? = null,
        profileVisibility: String? = null
    ) {
        prefs.edit().apply {
            if (autoplayVideos != null) putBoolean(KEY_AUTOPLAY, autoplayVideos)
            if (dataSaverEnabled != null) putBoolean(KEY_DATA_SAVER, dataSaverEnabled)
            if (allowDirectMessages != null) putBoolean(KEY_ALLOW_DMS, allowDirectMessages)
            if (profileVisibility != null) putString(KEY_PROFILE_VIS, profileVisibility)
        }.apply()
        refresh()
    }

    fun savePostDraft(text: String) {
        prefs.edit().putString(KEY_POST_DRAFT, text.take(2000)).apply()
        refresh()
    }

    fun saveQuranReaderStyle(
        fontSizeSp: Float? = null,
        lineHeightMult: Float? = null,
        theme: QuranReaderTheme? = null
    ) {
        prefs.edit().apply {
            if (fontSizeSp != null) putFloat(KEY_QURAN_FONT_SP, fontSizeSp.coerceIn(18f, 40f))
            if (lineHeightMult != null) putFloat(KEY_QURAN_LINE_MULT, lineHeightMult.coerceIn(1.4f, 2.5f))
            if (theme != null) putString(KEY_QURAN_THEME, theme.id)
        }.apply()
        refresh()
    }

    fun addRecentSearch(query: String) {
        val clean = query.trim().take(80)
        if (clean.isEmpty()) return
        val next = (listOf(clean) + current.recentSearches.filterNot { it.equals(clean, ignoreCase = true) })
            .take(10)
        prefs.edit().putString(KEY_RECENT_SEARCHES, next.joinToString("\n")).apply()
        refresh()
    }

    fun removeRecentSearch(query: String) {
        val next = current.recentSearches.filterNot { it == query }
        prefs.edit().putString(KEY_RECENT_SEARCHES, next.joinToString("\n")).apply()
        refresh()
    }

    fun clearRecentSearches() {
        prefs.edit().remove(KEY_RECENT_SEARCHES).apply()
        refresh()
    }

    fun saveAdhanPreferences(adhan: AdhanAlarmPreferences) {
        prefs.edit()
            .putBoolean(KEY_ADHAN_MUTE, adhan.adhanMasterMuted)
            .putBoolean(KEY_ADHAN_FAJR, adhan.fajrAdhanEnabled)
            .putBoolean(KEY_ADHAN_DHUHR, adhan.dhuhrAdhanEnabled)
            .putBoolean(KEY_ADHAN_ASR, adhan.asrAdhanEnabled)
            .putBoolean(KEY_ADHAN_MAGHRIB, adhan.maghribAdhanEnabled)
            .putBoolean(KEY_ADHAN_ISHA, adhan.ishaAdhanEnabled)
            .putBoolean(KEY_FAJR_PRE_ALARM, adhan.fajrPreAlarmEnabled)
            .putInt(KEY_FAJR_PRE_MIN, adhan.fajrPreAlarmMinutesBefore.coerceIn(5, 120))
            .putBoolean(KEY_FRIDAY_REMINDER, adhan.fridayReminderEnabled)
            .putBoolean(KEY_POST_PRAYER, adhan.postPrayerAdhkarEnabled)
            .putBoolean(KEY_MORNING_ADHKAR, adhan.morningAdhkarEnabled)
            .putBoolean(KEY_EVENING_ADHKAR, adhan.eveningAdhkarEnabled)
            .putBoolean(KEY_SLEEP_ADHKAR, adhan.sleepAdhkarEnabled)
            .putInt(KEY_MORNING_H, adhan.morningHour.coerceIn(0, 23))
            .putInt(KEY_MORNING_M, adhan.morningMinute.coerceIn(0, 59))
            .putInt(KEY_EVENING_H, adhan.eveningHour.coerceIn(0, 23))
            .putInt(KEY_EVENING_M, adhan.eveningMinute.coerceIn(0, 59))
            .putInt(KEY_SLEEP_H, adhan.sleepHour.coerceIn(0, 23))
            .putInt(KEY_SLEEP_M, adhan.sleepMinute.coerceIn(0, 59))
            .putString(KEY_ADHAN_MP3_URI, adhan.customAdhanMp3Uri)
            .putString(KEY_ADHAN_MP3_NAME, adhan.customAdhanMp3Name)
            .putString(KEY_CALC_METHOD, adhan.calcMethod.id)
            .putInt(KEY_OFF_FAJR, adhan.fajrOffsetMin.coerceIn(-60, 60))
            .putInt(KEY_OFF_DHUHR, adhan.dhuhrOffsetMin.coerceIn(-60, 60))
            .putInt(KEY_OFF_ASR, adhan.asrOffsetMin.coerceIn(-60, 60))
            .putInt(KEY_OFF_MAGHRIB, adhan.maghribOffsetMin.coerceIn(-60, 60))
            .putInt(KEY_OFF_ISHA, adhan.ishaOffsetMin.coerceIn(-60, 60))
            .putBoolean(KEY_MOSQUE_OVERRIDE, adhan.useLocalMosqueSchedule)
            .putString(KEY_MOSQUE_NAME, adhan.mosqueName.take(80))
            .apply()
        refresh()
    }

    private fun refresh() {
        _settingsFlow.value = readAll()
    }

    private fun readAll(): LocalNourSettings {
        val lat = prefs.getString(KEY_LAT, "21.4225")?.toDoubleOrNull() ?: 21.4225
        val lng = prefs.getString(KEY_LNG, "39.8262")?.toDoubleOrNull() ?: 39.8262
        return LocalNourSettings(
            acceptedPolicyVersion = prefs.getString(KEY_POLICY_VERSION, "") ?: "",
            acceptedPolicyTimestamp = prefs.getLong(KEY_POLICY_TIMESTAMP, 0L),
            language = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.AR.code)),
            fontScale = prefs.getFloat(KEY_FONT_SCALE, 1.0f).coerceIn(0.85f, 1.35f),
            darkModeEnabled = prefs.getBoolean(KEY_DARK_MODE, true),
            cosmeticTheme = prefs.getString(KEY_COSMETIC_THEME, DEFAULT_COSMETIC_THEME)
                ?.takeIf { it in ALLOWED_COSMETIC_THEMES } ?: DEFAULT_COSMETIC_THEME,
            cityName = prefs.getString(KEY_CITY_NAME, "مكة المكرمة") ?: "مكة المكرمة",
            latitude = lat,
            longitude = lng,
            hasExplicitLocation = prefs.getBoolean(KEY_HAS_EXPLICIT_LOCATION, false),
            lastSurahNumber = prefs.getInt(KEY_LAST_SURAH, 1).coerceIn(1, 114),
            lastAyahNumber = prefs.getInt(KEY_LAST_AYAH, 1).coerceIn(1, 286),
            dailyQuranGoalVerses = prefs.getInt(KEY_DAILY_GOAL, 20).coerceIn(5, 300),
            lastReciterId = prefs.getString(KEY_RECITER_ID, "ar.alafasy") ?: "ar.alafasy",
            audioPlaybackSpeed = prefs.getFloat(KEY_AUDIO_SPEED, 1.0f).coerceIn(0.5f, 2.0f),
            lastAudioSurah = prefs.getInt(KEY_AUDIO_SURAH, 1).coerceIn(1, 114),
            lastAudioPositionMs = prefs.getInt(KEY_AUDIO_POS_MS, 0).coerceAtLeast(0),
            autoplayVideos = prefs.getBoolean(KEY_AUTOPLAY, false),
            dataSaverEnabled = prefs.getBoolean(KEY_DATA_SAVER, false),
            allowDirectMessages = prefs.getBoolean(KEY_ALLOW_DMS, true),
            profileVisibility = prefs.getString(KEY_PROFILE_VIS, "public") ?: "public",
            postDraftText = prefs.getString(KEY_POST_DRAFT, "") ?: "",
            quranFontSizeSp = prefs.getFloat(KEY_QURAN_FONT_SP, 26f).coerceIn(18f, 40f),
            quranLineHeightMult = prefs.getFloat(KEY_QURAN_LINE_MULT, 1.95f).coerceIn(1.4f, 2.5f),
            quranReaderTheme = QuranReaderTheme.fromId(prefs.getString(KEY_QURAN_THEME, QuranReaderTheme.DARK_EMERALD.id)),
            quranDisplayMode = QuranDisplayMode.fromId(prefs.getString(KEY_QURAN_DISPLAY_MODE, QuranDisplayMode.GROUPED_MUSHAF.id)),
            recentSearches = prefs.getString(KEY_RECENT_SEARCHES, "")
                ?.split("\n")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                .orEmpty(),
            adhanPrefs = AdhanAlarmPreferences(
                adhanMasterMuted = prefs.getBoolean(KEY_ADHAN_MUTE, false),
                fajrAdhanEnabled = prefs.getBoolean(KEY_ADHAN_FAJR, true),
                dhuhrAdhanEnabled = prefs.getBoolean(KEY_ADHAN_DHUHR, true),
                asrAdhanEnabled = prefs.getBoolean(KEY_ADHAN_ASR, true),
                maghribAdhanEnabled = prefs.getBoolean(KEY_ADHAN_MAGHRIB, true),
                ishaAdhanEnabled = prefs.getBoolean(KEY_ADHAN_ISHA, true),
                fajrPreAlarmEnabled = prefs.getBoolean(KEY_FAJR_PRE_ALARM, true), // Enabled by default
                fajrPreAlarmMinutesBefore = prefs.getInt(KEY_FAJR_PRE_MIN, 30).coerceIn(5, 120),
                fridayReminderEnabled = prefs.getBoolean(KEY_FRIDAY_REMINDER, true),
                postPrayerAdhkarEnabled = prefs.getBoolean(KEY_POST_PRAYER, true),
                morningAdhkarEnabled = prefs.getBoolean(KEY_MORNING_ADHKAR, true),
                eveningAdhkarEnabled = prefs.getBoolean(KEY_EVENING_ADHKAR, true),
                sleepAdhkarEnabled = prefs.getBoolean(KEY_SLEEP_ADHKAR, true),
                morningHour = prefs.getInt(KEY_MORNING_H, 6),
                morningMinute = prefs.getInt(KEY_MORNING_M, 0),
                eveningHour = prefs.getInt(KEY_EVENING_H, 17),
                eveningMinute = prefs.getInt(KEY_EVENING_M, 0),
                sleepHour = prefs.getInt(KEY_SLEEP_H, 22),
                sleepMinute = prefs.getInt(KEY_SLEEP_M, 30),
                customAdhanMp3Uri = prefs.getString(KEY_ADHAN_MP3_URI, "") ?: "",
                customAdhanMp3Name = prefs.getString(KEY_ADHAN_MP3_NAME, "") ?: "",
                calcMethod = PrayerCalcMethod.fromId(prefs.getString(KEY_CALC_METHOD, PrayerCalcMethod.UMM_AL_QURA.id)),
                fajrOffsetMin = prefs.getInt(KEY_OFF_FAJR, 0),
                dhuhrOffsetMin = prefs.getInt(KEY_OFF_DHUHR, 0),
                asrOffsetMin = prefs.getInt(KEY_OFF_ASR, 0),
                maghribOffsetMin = prefs.getInt(KEY_OFF_MAGHRIB, 0),
                ishaOffsetMin = prefs.getInt(KEY_OFF_ISHA, 0),
                useLocalMosqueSchedule = prefs.getBoolean(KEY_MOSQUE_OVERRIDE, false),
                mosqueName = prefs.getString(KEY_MOSQUE_NAME, "") ?: ""
            )
        )
    }

    companion object {
        const val CURRENT_POLICY_VERSION = "2.0.0"
        private const val PREFS_NAME = "nour_platform_prefs_v2"

        private const val KEY_POLICY_VERSION = "accepted_policy_version"
        private const val KEY_POLICY_TIMESTAMP = "accepted_policy_timestamp"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_FONT_SCALE = "font_scale"
        const val DEFAULT_COSMETIC_THEME = "emerald_sanctuary"
        val ALLOWED_COSMETIC_THEMES = setOf(
            "emerald_sanctuary",
            "royal_gold",
            "night_sky",
            "madinah_rose",
            "x_classic"
        )

        private const val KEY_DARK_MODE = "dark_mode_enabled"
        private const val KEY_COSMETIC_THEME = "cosmetic_theme"
        private const val KEY_CITY_NAME = "city_name"
        private const val KEY_LAT = "lat_str"
        private const val KEY_LNG = "lng_str"
        private const val KEY_HAS_EXPLICIT_LOCATION = "has_explicit_location"
        private const val KEY_LAST_SURAH = "last_surah"
        private const val KEY_LAST_AYAH = "last_ayah"
        private const val KEY_DAILY_GOAL = "daily_quran_goal"
        private const val KEY_RECITER_ID = "audio_reciter_id"
        private const val KEY_AUDIO_SURAH = "audio_surah"
        private const val KEY_AUDIO_POS_MS = "audio_pos_ms"
        private const val KEY_AUDIO_SPEED = "audio_speed"
        private const val KEY_AUTOPLAY = "autoplay_videos"
        private const val KEY_DATA_SAVER = "data_saver"
        private const val KEY_ALLOW_DMS = "allow_dms"
        private const val KEY_PROFILE_VIS = "profile_visibility"
        private const val KEY_POST_DRAFT = "post_draft_text"
        private const val KEY_QURAN_FONT_SP = "quran_font_sp"
        private const val KEY_QURAN_LINE_MULT = "quran_line_mult"
        private const val KEY_QURAN_THEME = "quran_reader_theme"
        private const val KEY_QURAN_DISPLAY_MODE = "quran_display_mode"
        private const val KEY_RECENT_SEARCHES = "recent_searches_v1"

        private const val KEY_ADHAN_MUTE = "adhan_master_muted"
        private const val KEY_ADHAN_FAJR = "adhan_fajr"
        private const val KEY_ADHAN_DHUHR = "adhan_dhuhr"
        private const val KEY_ADHAN_ASR = "adhan_asr"
        private const val KEY_ADHAN_MAGHRIB = "adhan_maghrib"
        private const val KEY_ADHAN_ISHA = "adhan_isha"
        private const val KEY_FAJR_PRE_ALARM = "fajr_pre_alarm_enabled"
        private const val KEY_FAJR_PRE_MIN = "fajr_pre_alarm_min_before"
        private const val KEY_FRIDAY_REMINDER = "friday_reminder"
        private const val KEY_POST_PRAYER = "post_prayer_adhkar"
        private const val KEY_MORNING_ADHKAR = "morning_adhkar"
        private const val KEY_EVENING_ADHKAR = "evening_adhkar"
        private const val KEY_SLEEP_ADHKAR = "sleep_adhkar"
        private const val KEY_MORNING_H = "morning_h"
        private const val KEY_MORNING_M = "morning_m"
        private const val KEY_EVENING_H = "evening_h"
        private const val KEY_EVENING_M = "evening_m"
        private const val KEY_SLEEP_H = "sleep_h"
        private const val KEY_SLEEP_M = "sleep_m"
        private const val KEY_ADHAN_MP3_URI = "custom_adhan_mp3_uri"
        private const val KEY_ADHAN_MP3_NAME = "custom_adhan_mp3_name"
        private const val KEY_CALC_METHOD = "calc_method"
        private const val KEY_OFF_FAJR = "offset_fajr"
        private const val KEY_OFF_DHUHR = "offset_dhuhr"
        private const val KEY_OFF_ASR = "offset_asr"
        private const val KEY_OFF_MAGHRIB = "offset_maghrib"
        private const val KEY_OFF_ISHA = "offset_isha"
        private const val KEY_MOSQUE_OVERRIDE = "mosque_override"
        private const val KEY_MOSQUE_NAME = "mosque_name"
    }
}
