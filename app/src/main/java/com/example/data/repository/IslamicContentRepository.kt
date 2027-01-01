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

class IslamicContentRepository(
    private val offlineCache: com.example.data.local.OfflineIslamicCache? = null,
    private val bundledLibrary: com.example.data.local.BundledOfflineLibrary? = null,
    private val isOnlineCheck: () -> Boolean = { true }
) {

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

    fun getCachedSurahCount(): Int {
        val diskCount = offlineCache?.getCachedSurahCount() ?: 0
        return if (bundledLibrary?.hasBundledQuran() == true) maxOf(114, diskCount) else diskCount
    }
    fun getCachedHadithCount(): Int {
        val diskCount = offlineCache?.getCachedHadithCount() ?: 0
        return if (bundledLibrary != null) maxOf(HadithCategory.entries.size, diskCount) else diskCount
    }
    fun getOfflineCacheSizeBytes(): Long = offlineCache?.getCacheSizeBytes() ?: 0L
    fun clearOfflineContentCache(): Long {
        surahCache.clear()
        tafsirCache.clear()
        translationCache.clear()
        remoteHadithCache.clear()
        return offlineCache?.clearAll() ?: 0L
    }

    suspend fun downloadFullQuranAndHadithOffline(
        onProgress: (completed: Int, total: Int, label: String) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isOnlineCheck()) return@withContext false
        val total = 114 + HadithCategory.entries.size
        var done = 0
        for (surah in QuranScholarlyLibrary.allSurahs) {
            if (offlineCache?.hasSurah(surah.number) != true) {
                loadSurahWithTafsir(surah.number, TafsirScholar.IBN_KATHIR)
            }
            done++
            onProgress(done, total, "سورة ${surah.arabicName}")
        }
        for (category in HadithCategory.entries) {
            if (offlineCache?.hasHadithCategory(category) != true) {
                loadHadithsByCategory(category)
            }
            done++
            onProgress(done, total, category.arabicTitle)
        }
        true
    }

    suspend fun loadSurahWithTafsir(
        surahNumber: Int,
        scholar: TafsirScholar
    ): List<QuranAyah> = withContext(Dispatchers.IO) {
        val surahSummary = QuranScholarlyLibrary.allSurahs.firstOrNull { it.number == surahNumber }
        val surahName = surahSummary?.arabicName ?: "سورة $surahNumber"

        val baseAyahs = surahCache[surahNumber]
            ?: offlineCache?.loadSurah(surahNumber)?.also { surahCache[surahNumber] = it }
            ?: bundledLibrary?.loadSurah(surahNumber)?.also { surahCache[surahNumber] = it }
            ?: run {
                val remoteAyahs = if (isOnlineCheck()) {
                    fetchSurahWithFailover(surahNumber, surahName)
                } else {
                    emptyList()
                }

                if (remoteAyahs.isNotEmpty()) {
                    val fallbackByAyah = QuranScholarlyLibrary.getFallbackSurahAyahs(surahNumber)
                        .associateBy { it.ayahNumber }
                    val merged = remoteAyahs.map { remote ->
                        val fallbackTafsirs = fallbackByAyah[remote.ayahNumber]?.tafsirs.orEmpty()
                        remote.copy(tafsirs = fallbackTafsirs + remote.tafsirs)
                    }
                    surahCache[surahNumber] = merged
                    offlineCache?.saveSurah(surahNumber, merged)
                    merged
                } else {
                    QuranScholarlyLibrary.getFallbackSurahAyahs(surahNumber)
                }
            }

        // Load requested scholar tafsir from RAM -> Disk -> Network (only when online)
        val tafsirKey = surahNumber to scholar
        val scholarTafsirMap = tafsirCache[tafsirKey]
            ?: offlineCache?.loadTafsirMap(surahNumber, scholar)?.also { disk ->
                tafsirCache[tafsirKey] = disk
            }
            ?: if (scholar == TafsirScholar.MUYASSAR && baseAyahs.all { it.tafsirs.containsKey(TafsirScholar.MUYASSAR) }) {
                emptyMap() // Already embedded from full offline Muyassar bundle!
            } else if (isOnlineCheck()) {
                val fetched = runCatching {
                    val res = NetworkModule.quranComApi.getTafsirByChapter(scholar.quranComId, surahNumber)
                    res.tafsirs.associate { item ->
                        item.verseKey to stripHtml(item.text)
                    }
                }.getOrDefault(emptyMap())
                if (fetched.isNotEmpty()) {
                    tafsirCache[tafsirKey] = fetched
                    offlineCache?.saveTafsirMap(surahNumber, scholar, fetched)
                }
                fetched
            } else {
                emptyMap()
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
            if (enriched.isNotEmpty()) {
                offlineCache?.saveSurah(surahNumber, enriched)
            }
            enriched
        }
    }

    private suspend fun fetchSurahWithFailover(surahNumber: Int, surahName: String): List<QuranAyah> {
        // Primary: AlQuran.cloud (Uthmani + Muyassar)
        val primary = runCatching {
            val response = NetworkModule.alQuranCloudApi.getSurahWithMuyassar(surahNumber)
            val uthmaniEdition = response.data.getOrNull(0)
            val muyassarEdition = response.data.getOrNull(1)
            val muyassarMap = muyassarEdition?.ayahs?.associate { it.numberInSurah to it.text }.orEmpty()

            uthmaniEdition?.ayahs?.map { dto ->
                val rawText = dto.text.trim()
                val cleanText = stripLeadingBismillah(surahNumber, dto.numberInSurah, rawText)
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
                QuranAyah(surahNumber, surahName, dto.numberInSurah, cleanText, words, tafsirs)
            }.orEmpty()
        }.getOrDefault(emptyList())
        if (primary.isNotEmpty()) return primary

        // Backup failover: Quran.com v4 API
        return runCatching {
            val res = NetworkModule.quranComApi.getVersesByChapter(surahNumber)
            res.verses.mapIndexed { idx, v ->
                val ayahNum = v.verseKey.substringAfter(":").toIntOrNull() ?: (idx + 1)
                val cleanText = stripLeadingBismillah(surahNumber, ayahNum, v.textUthmani.trim())
                val words = cleanText.split(Regex("\\s+")).filter { it.isNotBlank() && it != "ۚ" && it != "ۖ" && it != "ۗ" }
                QuranAyah(surahNumber, surahName, ayahNum, cleanText, words, emptyMap())
            }
        }.getOrDefault(emptyList())
    }

    private fun stripLeadingBismillah(surahNumber: Int, ayahNumber: Int, rawText: String): String {
        return if (surahNumber != 1 && surahNumber != 9 && ayahNumber == 1) {
            rawText
                .removePrefix("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ")
                .removePrefix("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ")
                .trim()
                .ifEmpty { rawText }
        } else {
            rawText
        }
    }

    suspend fun loadHadithsByCategory(category: HadithCategory): List<HadithEntry> = withContext(Dispatchers.IO) {
        val curated = HadithScholarlyLibrary.curatedHadiths.filter { it.category == category }
        remoteHadithCache[category]?.let { cached ->
            return@withContext (curated + cached).distinctBy { it.id }
        }
        offlineCache?.loadHadiths(category)?.let { disk ->
            remoteHadithCache[category] = disk
            return@withContext (curated + disk).distinctBy { it.id }
        }
        val bundled = bundledLibrary?.loadHadiths(category).orEmpty()

        val remoteItems = if (isOnlineCheck() && bundled.isEmpty()) {
            runCatching {
                val resp = NetworkModule.hadithRemoteApi.getCollection(category.apiCollectionSlug)
                resp.hadiths
                    .filter { it.text.isNotBlank() && it.text.length <= 1400 }
                    .take(120)
                    .mapIndexed { idx, item ->
                        val num = if (item.hadithnumber > 0) item.hadithnumber.toInt() else idx + 1
                        HadithEntry(
                            id = "${category.id}_remote_$num",
                            category = category,
                            title = "${category.arabicTitle} — حديث رقم ($num)",
                            arabicMatn = item.text.trim(),
                            narrator = category.arabicTitle,
                            sourceReference = "${category.arabicTitle} ($num)",
                            grade = "يُراجع التوثيق بالمصدر",
                            sharhText = "",
                            sharhSource = ""
                        )
                    }
            }.getOrDefault(emptyList())
        } else {
            bundled
        }

        if (remoteItems.isNotEmpty()) {
            remoteHadithCache[category] = remoteItems
            if (bundled.isEmpty()) offlineCache?.saveHadiths(category, remoteItems)
        }
        (curated + remoteItems).distinctBy { it.id }
    }

    suspend fun searchAllQuran(query: String, limit: Int = 50): List<com.example.data.local.QuranSearchHit> =
        withContext(Dispatchers.Default) {
            bundledLibrary?.searchAllQuran(query, limit).orEmpty()
        }

    fun getPageAndJuz(surahNumber: Int, ayahNumber: Int): Pair<Int, Int>? =
        bundledLibrary?.getPageAndJuz(surahNumber, ayahNumber)

    suspend fun loadSurahTranslation(
        surahNumber: Int,
        edition: String // "en.sahih" or "fr.hamidullah"
    ): Map<Int, String> = withContext(Dispatchers.IO) {
        val cacheKey = surahNumber to edition
        translationCache[cacheKey]?.let { return@withContext it }
        offlineCache?.loadTranslationMap(surahNumber, edition)?.let { disk ->
            translationCache[cacheKey] = disk
            return@withContext disk
        }

        if (!isOnlineCheck()) return@withContext emptyMap()

        val fetched = runCatching {
            val response = NetworkModule.alQuranCloudApi.getSurahEdition(surahNumber, edition)
            val data = response.data.firstOrNull() ?: return@runCatching emptyMap()
            data.ayahs.associate { it.numberInSurah to it.text.trim() }
        }.getOrDefault(emptyMap())

        if (fetched.isNotEmpty()) {
            translationCache[cacheKey] = fetched
            offlineCache?.saveTranslationMap(surahNumber, edition, fetched)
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
