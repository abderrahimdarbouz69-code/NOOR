package com.example.data.local

import android.content.Context
import com.example.model.HadithCategory
import com.example.model.HadithEntry
import com.example.model.QuranAyah
import com.example.model.ScholarlyTafsir
import com.example.model.TafsirScholar
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Persistent disk cache for Quran surahs, scholarly Tafsirs, translations, and Hadith collections.
 * Every item fetched while online is saved here automatically so it opens instantly offline
 * even after app restarts.
 */
class OfflineIslamicCache(context: Context) {

    private val baseDir: File = File(context.applicationContext.filesDir, "offline_islamic_cache").apply {
        if (!exists()) mkdirs()
    }

    private fun surahFile(surahNumber: Int): File = File(baseDir, "surah_${surahNumber}.json")
    private fun tafsirFile(surahNumber: Int, scholar: TafsirScholar): File =
        File(baseDir, "tafsir_${surahNumber}_${scholar.firestoreKey}.json")
    private fun translationFile(surahNumber: Int, edition: String): File =
        File(baseDir, "trans_${surahNumber}_${edition.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.json")
    private fun hadithFile(category: HadithCategory): File =
        File(baseDir, "hadith_${category.id}.json")

    fun hasSurah(surahNumber: Int): Boolean = surahFile(surahNumber).let { it.exists() && it.length() > 10L }

    fun hasHadithCategory(category: HadithCategory): Boolean =
        hadithFile(category).let { it.exists() && it.length() > 10L }

    fun saveSurah(surahNumber: Int, ayahs: List<QuranAyah>) {
        if (ayahs.isEmpty()) return
        runCatching {
            val arr = JSONArray()
            ayahs.forEach { ayah ->
                val obj = JSONObject().apply {
                    put("surahNumber", ayah.surahNumber)
                    put("surahName", ayah.surahName)
                    put("ayahNumber", ayah.ayahNumber)
                    put("text", ayah.text)
                    val wordsArr = JSONArray()
                    ayah.words.forEach { wordsArr.put(it) }
                    put("words", wordsArr)
                    val tafObj = JSONObject()
                    ayah.tafsirs.forEach { (scholar, item) ->
                        tafObj.put(scholar.firestoreKey, JSONObject().apply {
                            put("text", item.text)
                            put("sourceBook", item.sourceBook)
                        })
                    }
                    put("tafsirs", tafObj)
                }
                arr.put(obj)
            }
            surahFile(surahNumber).writeText(arr.toString())
        }
    }

    fun loadSurah(surahNumber: Int): List<QuranAyah>? {
        val file = surahFile(surahNumber)
        if (!file.exists()) return null
        return runCatching {
            val arr = JSONArray(file.readText())
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val wordsArr = obj.optJSONArray("words") ?: JSONArray()
                    val words = buildList(wordsArr.length()) {
                        for (w in 0 until wordsArr.length()) add(wordsArr.getString(w))
                    }
                    val tafObj = obj.optJSONObject("tafsirs") ?: JSONObject()
                    val tafsirs = buildMap<TafsirScholar, ScholarlyTafsir> {
                        val keys = tafObj.keys()
                        while (keys.hasNext()) {
                            val key = keys.next()
                            val scholar = TafsirScholar.entries.firstOrNull { it.firestoreKey == key } ?: continue
                            val item = tafObj.optJSONObject(key) ?: continue
                            put(
                                scholar,
                                ScholarlyTafsir(
                                    scholar = scholar,
                                    text = item.optString("text"),
                                    sourceBook = item.optString("sourceBook")
                                )
                            )
                        }
                    }
                    add(
                        QuranAyah(
                            surahNumber = obj.getInt("surahNumber"),
                            surahName = obj.getString("surahName"),
                            ayahNumber = obj.getInt("ayahNumber"),
                            text = obj.getString("text"),
                            words = words,
                            tafsirs = tafsirs
                        )
                    )
                }
            }.takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    fun saveTafsirMap(surahNumber: Int, scholar: TafsirScholar, map: Map<String, String>) {
        if (map.isEmpty()) return
        runCatching {
            val obj = JSONObject()
            map.forEach { (k, v) -> obj.put(k, v) }
            tafsirFile(surahNumber, scholar).writeText(obj.toString())
        }
    }

    fun loadTafsirMap(surahNumber: Int, scholar: TafsirScholar): Map<String, String>? {
        val file = tafsirFile(surahNumber, scholar)
        if (!file.exists()) return null
        return runCatching {
            val obj = JSONObject(file.readText())
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, obj.optString(key))
                }
            }.takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    fun saveTranslationMap(surahNumber: Int, edition: String, map: Map<Int, String>) {
        if (map.isEmpty()) return
        runCatching {
            val obj = JSONObject()
            map.forEach { (k, v) -> obj.put(k.toString(), v) }
            translationFile(surahNumber, edition).writeText(obj.toString())
        }
    }

    fun loadTranslationMap(surahNumber: Int, edition: String): Map<Int, String>? {
        val file = translationFile(surahNumber, edition)
        if (!file.exists()) return null
        return runCatching {
            val obj = JSONObject(file.readText())
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    key.toIntOrNull()?.let { put(it, obj.optString(key)) }
                }
            }.takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    fun saveHadiths(category: HadithCategory, items: List<HadithEntry>) {
        if (items.isEmpty()) return
        runCatching {
            val arr = JSONArray()
            items.forEach { h ->
                arr.put(JSONObject().apply {
                    put("id", h.id)
                    put("title", h.title)
                    put("arabicMatn", h.arabicMatn)
                    put("narrator", h.narrator)
                    put("sourceReference", h.sourceReference)
                    put("grade", h.grade)
                    put("sharhText", h.sharhText)
                    put("sharhSource", h.sharhSource)
                })
            }
            hadithFile(category).writeText(arr.toString())
        }
    }

    fun loadHadiths(category: HadithCategory): List<HadithEntry>? {
        val file = hadithFile(category)
        if (!file.exists()) return null
        return runCatching {
            val arr = JSONArray(file.readText())
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        HadithEntry(
                            id = obj.getString("id"),
                            category = category,
                            title = obj.getString("title"),
                            arabicMatn = obj.getString("arabicMatn"),
                            narrator = obj.optString("narrator"),
                            sourceReference = obj.optString("sourceReference"),
                            grade = obj.optString("grade"),
                            sharhText = obj.optString("sharhText"),
                            sharhSource = obj.optString("sharhSource")
                        )
                    )
                }
            }.takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    fun getCachedSurahCount(): Int =
        baseDir.listFiles { f -> f.name.startsWith("surah_") && f.name.endsWith(".json") }?.size ?: 0

    fun getCachedHadithCount(): Int =
        baseDir.listFiles { f -> f.name.startsWith("hadith_") && f.name.endsWith(".json") }?.size ?: 0

    fun getCacheSizeBytes(): Long =
        baseDir.listFiles()?.sumOf { it.length() } ?: 0L

    fun clearAll(): Long {
        val total = getCacheSizeBytes()
        baseDir.listFiles()?.forEach { runCatching { it.delete() } }
        return total
    }
}
