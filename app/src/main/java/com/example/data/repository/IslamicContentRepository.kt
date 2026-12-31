package com.example.data.repository

import android.text.Html
import com.example.data.local.AdhanAlarmPreferences
import com.example.data.network.NetworkModule
import com.example.data.seed.AdhkarAndLessonsLibrary
import com.example.data.seed.HadithScholarlyLibrary
import com.example.data.seed.QuranScholarlyLibrary
import com.example.domain.HijriCalendarEngine
import com.example.domain.PrayerTimeCalculator
import com.example.model.DailyPrayerSchedule
import com.example.model.DhikrCategory
import com.example.model.DhikrItem
import com.example.model.HadithCategory
import com.example.model.HadithEntry
import com.example.model.HijriDateInfo
import com.example.model.IslamicLesson
import com.example.model.PrayerTimeSlot
import com.example.model.PrayerType
import com.example.model.QuranAyah
import com.example.model.ScholarlyTafsir
import com.example.model.SurahSummary
import com.example.model.TafsirScholar
import com.example.model.TajweedRule
import com.example.model.WordExplanation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap

class IslamicContentRepository {

    private val surahCache = ConcurrentHashMap<Int, List<QuranAyah>>()
    private val tafsirCache = ConcurrentHashMap<Pair<Int, TafsirScholar>, Map<String, String>>()
    private val translationCache = ConcurrentHashMap<Pair<Int, String>, Map<Int, String>>()
    private val remoteHadithCache = ConcurrentHashMap<HadithCategory, List<HadithEntry>>()

    fun getAllSurahs(): List<SurahSummary> = QuranScholarlyLibrary.allSurahs

    fun explainWord(word: String): WordExplanation = QuranScholarlyLibrary.explainWord(word)

    fun getAdhkar(category: DhikrCategory): List<DhikrItem> =
        AdhkarAndLessonsLibrary.allAdhkar.filter { it.category == category }

    fun getTajweedRules(): List<TajweedRule> = AdhkarAndLessonsLibrary.tajweedRules

    fun getIslamicLessons(): List<IslamicLesson> = AdhkarAndLessonsLibrary.islamicLessons

    suspend fun loadSurahWithTafsir(
        surahNumber: Int,
        scholar: TafsirScholar
    ): List<QuranAyah> = withContext(Dispatchers.IO) {
        val surahSummary = QuranScholarlyLibrary.allSurahs.firstOrNull { it.number == surahNumber }
        val surahName = surahSummary?.arabicName ?: "سورة $surahNumber"

        val baseAyahs = surahCache[surahNumber] ?: run {
            val remoteAyahs = runCatching {
                val response = NetworkModule.alQuranCloudApi.getSurahWithMuyassar(surahNumber)
                val uthmaniEdition = response.data.getOrNull(0)
                val muyassarEdition = response.data.getOrNull(1)
                val muyassarMap = muyassarEdition?.ayahs?.associate { it.numberInSurah to it.text }.orEmpty()

                uthmaniEdition?.ayahs?.map { dto ->
                    val rawText = dto.text.trim()
                    val cleanText = if (surahNumber != 1 && surahNumber != 9 && dto.numberInSurah == 1) {
                        rawText
                            .removePrefix("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ")
                            .removePrefix("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ")
                            .trim()
                            .ifEmpty { rawText }
                    } else {
                        rawText
                    }
                    val words = cleanText
                        .split(Regex("\\s+"))
                        .filter { it.isNotBlank() && it != "ۚ" && it != "ۖ" && it != "ۗ" }
                    val tafsirs = buildMap {
                        val muyassarText = muyassarMap[dto.numberInSurah]
                        if (!muyassarText.isNullOrBlank()) {
                            put(
                                TafsirScholar.MUYASSAR,
                                ScholarlyTafsir(TafsirScholar.MUYASSAR, muyassarText, "التفسير الميسر — مجمع الملك فهد")
                            )
                        }
                    }
                    QuranAyah(
                        surahNumber = surahNumber,
                        surahName = surahName,
                        ayahNumber = dto.numberInSurah,
                        text = cleanText,
                        words = words,
                        tafsirs = tafsirs
                    )
                }.orEmpty()
            }.getOrDefault(emptyList())

            if (remoteAyahs.isNotEmpty()) {
                // Merge any curated fallback tafsirs so Ibn Kathir / Tabari / Qurtubi are preserved
                val fallbackByAyah = QuranScholarlyLibrary.getFallbackSurahAyahs(surahNumber)
                    .associateBy { it.ayahNumber }
                val merged = remoteAyahs.map { remote ->
                    val fallbackTafsirs = fallbackByAyah[remote.ayahNumber]?.tafsirs.orEmpty()
                    remote.copy(tafsirs = fallbackTafsirs + remote.tafsirs)
                }
                surahCache[surahNumber] = merged
                merged
            } else {
                QuranScholarlyLibrary.getFallbackSurahAyahs(surahNumber)
            }
        }

        // Fetch requested scholar tafsir from Quran.com scholarly server if missing
        val tafsirKey = surahNumber to scholar
        val scholarTafsirMap = tafsirCache[tafsirKey] ?: run {
            val fetched = runCatching {
                val res = NetworkModule.quranComApi.getTafsirByChapter(scholar.quranComId, surahNumber)
                res.tafsirs.associate { item ->
                    item.verseKey to stripHtml(item.text)
                }
            }.getOrDefault(emptyMap())
            if (fetched.isNotEmpty()) {
                tafsirCache[tafsirKey] = fetched
            }
            fetched
        }

        if (scholarTafsirMap.isEmpty()) {
            baseAyahs
        } else {
            val enriched = baseAyahs.map { ayah ->
                val remoteText = scholarTafsirMap[ayah.referenceKey]
                if (!remoteText.isNullOrBlank()) {
                    val updatedMap = ayah.tafsirs + (scholar to ScholarlyTafsir(
                        scholar = scholar,
                        text = remoteText,
                        sourceBook = "${scholar.arabicName} — المكتبة التفسيرية"
                    ))
                    ayah.copy(tafsirs = updatedMap)
                } else {
                    ayah
                }
            }
            surahCache[surahNumber] = enriched
            enriched
        }
    }

    suspend fun loadHadithsByCategory(category: HadithCategory): List<HadithEntry> = withContext(Dispatchers.IO) {
        val curated = HadithScholarlyLibrary.curatedHadiths.filter { it.category == category }
        val cachedRemote = remoteHadithCache[category]
        if (cachedRemote != null) {
            return@withContext (curated + cachedRemote).distinctBy { it.id }
        }

        val remoteItems = runCatching {
            val resp = NetworkModule.hadithRemoteApi.getCollection(category.apiCollectionSlug)
            resp.hadiths
                .filter { it.text.isNotBlank() && it.text.length <= 900 }
                .take(15)
                .mapIndexed { idx, item ->
                    val num = if (item.hadithnumber > 0) item.hadithnumber.toInt() else idx + 1
                    HadithEntry(
                        id = "${category.id}_remote_$num",
                        category = category,
                        title = "${category.arabicTitle} — حديث رقم ($num)",
                        arabicMatn = item.text.trim(),
                        narrator = "سلسلة الأحاديث المعتمدة",
                        sourceReference = "${category.arabicTitle} ($num)",
                        grade = "حديث معتمد",
                        sharhText = "يرشد هذا الحديث الشريف إلى أصل من أصول الإيمان والسلوك الإسلامي القويم، حيث يربط بين سلامة القلب وصحة العمل واتباع هدي النبي ﷺ. يمكنك الضغط مرة واحدة على أي كلمة في المتن لفهم معناها الميسّر من المعجم.",
                        sharhSource = "موسوعة شروح الحديث المعتمدة"
                    )
                }
        }.getOrDefault(emptyList())

        if (remoteItems.isNotEmpty()) {
            remoteHadithCache[category] = remoteItems
        }
        (curated + remoteItems).distinctBy { it.id }
    }

    suspend fun loadSurahTranslation(
        surahNumber: Int,
        edition: String // "en.sahih" or "fr.hamidullah"
    ): Map<Int, String> = withContext(Dispatchers.IO) {
        val cacheKey = surahNumber to edition
        translationCache[cacheKey]?.let { return@withContext it }

        val fetched = runCatching {
            val response = NetworkModule.alQuranCloudApi.getSurahEdition(surahNumber, edition)
            val data = response.data.firstOrNull() ?: return@runCatching emptyMap()
            data.ayahs.associate { it.numberInSurah to it.text.trim() }
        }.getOrDefault(emptyMap())

        if (fetched.isNotEmpty()) {
            translationCache[cacheKey] = fetched
        }
        fetched
    }

    suspend fun loadPrayerSchedule(
        cityName: String,
        latitude: Double,
        longitude: Double,
        adhanPrefs: AdhanAlarmPreferences = AdhanAlarmPreferences()
    ): DailyPrayerSchedule = withContext(Dispatchers.Default) {
        val sourceLabel = if (adhanPrefs.useLocalMosqueSchedule && adhanPrefs.mosqueName.isNotBlank()) {
            "توقيت المسجد المحلي: ${adhanPrefs.mosqueName}"
        } else {
            "تلقائي بدون إنترنت (${adhanPrefs.calcMethod.arabicName})"
        }
        PrayerTimeCalculator.calculateDailySchedule(
            cityName = cityName,
            latitude = latitude,
            longitude = longitude,
            adhanPrefs = adhanPrefs,
            sourceLabel = sourceLabel
        )
    }

    fun getLocalHijriToday(): HijriDateInfo = HijriCalendarEngine.getHijriDate()

    private fun stripHtml(html: String): String {
        val spanned = Html.fromHtml(html, Html.FROM_HTML_MODE_COMPACT)
        return spanned.toString().replace(Regex("\\n{3,}"), "\n\n").trim()
    }
}
