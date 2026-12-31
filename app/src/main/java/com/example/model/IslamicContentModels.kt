package com.example.model

data class SurahSummary(
    val number: Int,
    val arabicName: String,
    val revelationTypeArabic: String,
    val ayahCount: Int
)

data class WordExplanation(
    val word: String,
    val normalizedWord: String,
    val meaning: String,
    val rootOrNote: String,
    val source: String
)

data class ScholarlyTafsir(
    val scholar: TafsirScholar,
    val text: String,
    val sourceBook: String
)

data class QuranAyah(
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val text: String,
    val words: List<String>,
    val tafsirs: Map<TafsirScholar, ScholarlyTafsir> = emptyMap()
) {
    val referenceKey: String get() = "$surahNumber:$ayahNumber"
}

enum class HadithCategory(val id: String, val arabicTitle: String, val apiCollectionSlug: String) {
    NAWAWI("nawawi", "الأربعون النووية", "ara-nawawi"),
    IMAN("iman", "الإيمان والعقيدة", "ara-bukhari"),
    AKHLAQ("akhlaq", "الأخلاق والآداب", "ara-muslim"),
    IBADAT("ibadat", "العبادات والأذكار", "ara-riyadassalihin");
}

data class HadithEntry(
    val id: String,
    val category: HadithCategory,
    val title: String,
    val arabicMatn: String,
    val narrator: String,
    val sourceReference: String,
    val grade: String,
    val sharhText: String,
    val sharhSource: String
)

enum class DhikrCategory(val id: String, val arabicTitle: String, val subtitle: String) {
    MORNING("morning", "أذكار الصباح", "من الفجر إلى طلوع الشمس وما بعدها"),
    EVENING("evening", "أذكار المساء", "من العصر إلى الغروب وما بعده"),
    SLEEP("sleep", "أذكار النوم", "يُقال عند الإيواء إلى الفراش"),
    POST_PRAYER("post_prayer", "أذكار بعد الصلاة", "تُقال عقب التسليم من الصلوات المفروضة")
}

data class DhikrItem(
    val id: String,
    val category: DhikrCategory,
    val arabicText: String,
    val targetCount: Int,
    val benefit: String,
    val reference: String
)

data class TajweedRule(
    val id: String,
    val title: String,
    val category: String,
    val explanation: String,
    val letters: String,
    val exampleAyah: String,
    val exampleReference: String,
    val tip: String
)

data class IslamicLesson(
    val id: String,
    val title: String,
    val category: String,
    val durationMinutes: Int,
    val summary: String,
    val keyPoints: List<String>,
    val referenceSource: String
)

enum class PrayerType(val key: String, val arabicName: String) {
    FAJR("fajr", "الفجر"),
    SUNRISE("sunrise", "الشروق"),
    DHUHR("dhuhr", "الظهر"),
    ASR("asr", "العصر"),
    MAGHRIB("maghrib", "المغرب"),
    ISHA("isha", "العشاء")
}

data class PrayerTimeSlot(
    val type: PrayerType,
    val hour: Int,
    val minute: Int,
    val formattedTime: String,
    val isNext: Boolean = false
)

data class DailyPrayerSchedule(
    val cityName: String,
    val dateLabel: String,
    val slots: List<PrayerTimeSlot>,
    val nextPrayer: PrayerTimeSlot?,
    val remainingLabel: String,
    val qiblaDegrees: Double,
    val sourceLabel: String
)

data class HijriDateInfo(
    val day: Int,
    val month: Int,
    val monthNameArabic: String,
    val year: Int,
    val weekdayArabic: String,
    val gregorianLabel: String,
    val occasionNote: String? = null
)

data class HijriCalendarDay(
    val hijriDay: Int,
    val gregorianDay: Int,
    val gregorianMonth: Int,
    val isToday: Boolean,
    val isCurrentHijriMonth: Boolean,
    val isWhiteDay: Boolean
)
