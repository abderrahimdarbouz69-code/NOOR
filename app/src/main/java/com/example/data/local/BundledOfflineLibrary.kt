package com.example.data.local

import android.content.Context
import com.example.data.seed.QuranScholarlyLibrary
import com.example.model.HadithCategory
import com.example.model.HadithEntry
import com.example.model.QuranAyah
import com.example.model.ScholarlyTafsir
import com.example.model.TafsirScholar
import org.json.JSONObject

data class QuranSearchHit(
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val text: String,
    val page: Int?,
    val juz: Int?
)

/**
 * Reads the pre-bundled full Quran (114 Surahs / 6,236 ayahs in Uthmani script),
 * full Tafsir Al-Muyassar (6,236 entries), Madinah Mushaf page/juz metadata (604 pages / 30 juz),
 * and 402 authentic Hadiths with accurate per-hadith grading directly from APK assets.
 */
class BundledOfflineLibrary(context: Context) {

    private val appContext = context.applicationContext

    @Volatile
    private var uthmaniJson: JSONObject? = null

    @Volatile
    private var muyassarJson: JSONObject? = null

    @Volatile
    private var metaJson: JSONObject? = null

    @Volatile
    private var hadithJson: JSONObject? = null

    private fun ensureUthmani(): JSONObject? = uthmaniJson ?: synchronized(this) {
        uthmaniJson ?: runCatching {
            val raw = appContext.assets.open("quran_uthmani_offline.json").bufferedReader().use { it.readText() }
            JSONObject(raw)
        }.getOrNull()?.also { uthmaniJson = it }
    }

    private fun ensureMuyassar(): JSONObject? = muyassarJson ?: synchronized(this) {
        muyassarJson ?: runCatching {
            val raw = appContext.assets.open("quran_muyassar_offline.json").bufferedReader().use { it.readText() }
            JSONObject(raw)
        }.getOrNull()?.also { muyassarJson = it }
    }

    private fun ensureMeta(): JSONObject? = metaJson ?: synchronized(this) {
        metaJson ?: runCatching {
            val raw = appContext.assets.open("quran_meta_offline.json").bufferedReader().use { it.readText() }
            JSONObject(raw)
        }.getOrNull()?.also { metaJson = it }
    }

    private fun ensureHadiths(): JSONObject? = hadithJson ?: synchronized(this) {
        hadithJson ?: runCatching {
            val raw = appContext.assets.open("hadith_offline_bundle.json").bufferedReader().use { it.readText() }
            JSONObject(raw)
        }.getOrNull()?.also { hadithJson = it }
    }

    fun hasBundledQuran(): Boolean = ensureUthmani()?.has("1") == true

    @Volatile
    private var pageIndexMap: Map<Int, Triple<Int, Int, Int>>? = null

    /** Returns Pair(mushafPage 1..604, juz 1..30) for any Surah & Ayah using Madinah Mushaf metadata. */
    fun getPageAndJuz(surahNumber: Int, ayahNumber: Int): Pair<Int, Int>? {
        val arr = ensureMeta()?.optJSONArray(surahNumber.toString()) ?: return null
        if (ayahNumber !in 1..arr.length()) return null
        val pair = arr.optJSONArray(ayahNumber - 1) ?: return null
        val page = pair.optInt(0, -1)
        val juz = pair.optInt(1, -1)
        return if (page in 1..604 && juz in 1..30) page to juz else null
    }

    /** Returns Triple(surahNumber, ayahNumber, juz) for the first ayah appearing on a Madinah Mushaf page (1..604). */
    fun getFirstAyahForPage(page: Int): Triple<Int, Int, Int>? {
        if (page !in 1..604) return null
        val map = pageIndexMap ?: synchronized(this) {
            pageIndexMap ?: run {
                val meta = ensureMeta() ?: return null
                val built = HashMap<Int, Triple<Int, Int, Int>>(620)
                for (surah in 1..114) {
                    val arr = meta.optJSONArray(surah.toString()) ?: continue
                    for (i in 0 until arr.length()) {
                        val pair = arr.optJSONArray(i) ?: continue
                        val p = pair.optInt(0, -1)
                        val j = pair.optInt(1, -1)
                        if (p in 1..604 && j in 1..30 && !built.containsKey(p)) {
                            built[p] = Triple(surah, i + 1, j)
                        }
                    }
                }
                built
            }.also { pageIndexMap = it }
        }
        return map[page]
    }

    /** Fast normalized Arabic phrase search across all 6,236 ayahs offline (ignores diacritics & alef variants while keeping word boundaries). */
    fun searchAllQuran(query: String, limit: Int = 50): List<QuranSearchHit> {
        val normQuery = QuranScholarlyLibrary.normalizeArabicPhrase(query)
        if (normQuery.replace(" ", "").length < 2) return emptyList()
        val uObj = ensureUthmani() ?: return emptyList()
        val results = ArrayList<QuranSearchHit>(limit.coerceAtMost(60))
        for (surah in QuranScholarlyLibrary.allSurahs) {
            val arr = uObj.optJSONArray(surah.number.toString()) ?: continue
            for (i in 0 until arr.length()) {
                val txt = arr.optString(i).trim()
                if (txt.isEmpty()) continue
                val normText = QuranScholarlyLibrary.normalizeArabicPhrase(txt)
                if (normText.contains(normQuery)) {
                    val pj = getPageAndJuz(surah.number, i + 1)
                    results.add(
                        QuranSearchHit(
                            surahNumber = surah.number,
                            surahName = surah.arabicName,
                            ayahNumber = i + 1,
                            text = txt,
                            page = pj?.first,
                            juz = pj?.second
                        )
                    )
                    if (results.size >= limit) return results
                }
            }
        }
        return results
    }

    fun loadSurah(surahNumber: Int): List<QuranAyah>? {
        val uObj = ensureUthmani() ?: return null
        val ayahsArr = uObj.optJSONArray(surahNumber.toString()) ?: return null
        val muyassarArr = ensureMuyassar()?.optJSONArray(surahNumber.toString())
        val surahName = QuranScholarlyLibrary.allSurahs.firstOrNull { it.number == surahNumber }?.arabicName
            ?: "سورة $surahNumber"
        val fallbackByAyah = QuranScholarlyLibrary.getFallbackSurahAyahs(surahNumber)
            .associateBy { it.ayahNumber }

        return buildList(ayahsArr.length()) {
            for (i in 0 until ayahsArr.length()) {
                val ayahNum = i + 1
                val cleanText = ayahsArr.optString(i).trim()
                if (cleanText.isEmpty()) continue
                val words = cleanText
                    .split(Regex("\\s+"))
                    .filter { it.isNotBlank() && it != "ۚ" && it != "ۖ" && it != "ۗ" }
                val fallbackTafsirs = fallbackByAyah[ayahNum]?.tafsirs.orEmpty()
                val muyassarText = muyassarArr?.optString(i)?.trim().orEmpty()
                val tafsirs = buildMap {
                    putAll(fallbackTafsirs)
                    if (muyassarText.isNotEmpty()) {
                        put(
                            TafsirScholar.MUYASSAR,
                            ScholarlyTafsir(
                                scholar = TafsirScholar.MUYASSAR,
                                text = muyassarText,
                                sourceBook = "التفسير الميسر — مجمع الملك فهد"
                            )
                        )
                    }
                }
                add(
                    QuranAyah(
                        surahNumber = surahNumber,
                        surahName = surahName,
                        ayahNumber = ayahNum,
                        text = cleanText,
                        words = words,
                        tafsirs = tafsirs
                    )
                )
            }
        }.takeIf { it.isNotEmpty() }
    }

    fun loadHadiths(category: HadithCategory): List<HadithEntry>? {
        val hObj = ensureHadiths() ?: return null
        val arr = hObj.optJSONArray(category.id) ?: return null
        val collectionLabel = when (category) {
            HadithCategory.NAWAWI -> "الأربعون النووية"
            HadithCategory.IMAN -> "صحيح البخاري"
            HadithCategory.AKHLAQ -> "صحيح مسلم"
            HadithCategory.IBADAT -> "جامع الترمذي"
        }
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val num = item.optInt("n", i + 1)
                val text = item.optString("t").trim()
                val grade = item.optString("g").trim().ifBlank { "يُراجع التوثيق بالمصدر" }
                if (text.isEmpty()) continue
                add(
                    HadithEntry(
                        id = "${category.id}_bundled_$num",
                        category = category,
                        title = "$collectionLabel — حديث رقم ($num)",
                        arabicMatn = text,
                        narrator = collectionLabel,
                        sourceReference = "$collectionLabel ($num)",
                        grade = grade,
                        // No fabricated or copy-pasted sharh — leave blank so UI honestly indicates text-only
                        sharhText = "",
                        sharhSource = ""
                    )
                )
            }
        }.takeIf { it.isNotEmpty() }
    }
}
