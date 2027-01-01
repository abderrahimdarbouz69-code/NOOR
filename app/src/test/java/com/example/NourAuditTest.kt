package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BundledOfflineLibrary
import com.example.data.seed.QuranScholarlyLibrary
import com.example.domain.NourPlatformRules
import com.example.domain.PrayerTimeCalculator
import com.example.model.HadithCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NourAuditTest {

    @Test
    fun `arabic phrase normalization strips diacritics and keeps word boundaries`() {
        val raw = "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ"
        val normalized = QuranScholarlyLibrary.normalizeArabicPhrase(raw)
        assertEquals("الحمد لله رب العلمين", normalized)
        assertTrue(normalized.contains(" "))
        assertEquals("الحمدللهربالعلمين", QuranScholarlyLibrary.normalizeArabic(raw))
        assertEquals("", QuranScholarlyLibrary.normalizeArabicPhrase("123 !@# ..."))
    }

    @Test
    fun `bundled offline library contains full 114 surahs and valid mushaf metadata`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val library = BundledOfflineLibrary(context)

        var totalAyahs = 0
        for (surah in 1..114) {
            val ayahs = library.loadSurah(surah)
            assertNotNull("Surah $surah missing from offline bundle", ayahs)
            assertTrue("Surah $surah is empty", ayahs!!.isNotEmpty())
            totalAyahs += ayahs.size
        }
        assertEquals(6236, totalAyahs)

        assertEquals(1 to 1, library.getPageAndJuz(1, 1))
        assertEquals(2 to 1, library.getPageAndJuz(2, 1))
        assertEquals(604 to 30, library.getPageAndJuz(114, 6))
        assertNull(library.getPageAndJuz(1, 0))
        assertNull(library.getPageAndJuz(1, 999))

        assertEquals(Triple(1, 1, 1), library.getFirstAyahForPage(1))
        assertEquals(Triple(2, 1, 1), library.getFirstAyahForPage(2))
        assertEquals(Triple(112, 1, 30), library.getFirstAyahForPage(604))
        assertNull(library.getFirstAyahForPage(0))
        assertNull(library.getFirstAyahForPage(605))

        val assetNames = context.assets.list("mushaf_pages")?.toSet().orEmpty()
        assertEquals(604, assetNames.size)
        assertTrue(assetNames.contains("page_001.png"))
        assertTrue(assetNames.contains("page_604.png"))
    }

    @Test
    fun `global offline quran search matches unvocalized multi-word phrases`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val library = BundledOfflineLibrary(context)

        val fatihaHits = library.searchAllQuran("الحمد لله رب")
        assertTrue(fatihaHits.any { it.surahNumber == 1 && it.ayahNumber == 2 })

        val ikhlasHits = library.searchAllQuran("قل هو الله احد")
        assertTrue(ikhlasHits.any { it.surahNumber == 112 && it.ayahNumber == 1 })

        val kursiHits = library.searchAllQuran("الله لا اله الا هو")
        assertTrue(kursiHits.any { it.surahNumber == 2 && it.ayahNumber == 255 })

        assertTrue(library.searchAllQuran(" ").isEmpty())
    }

    @Test
    fun `bundled hadith library has accurate grades and no boilerplate sharh`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val library = BundledOfflineLibrary(context)

        val nawawi = library.loadHadiths(HadithCategory.NAWAWI).orEmpty()
        val iman = library.loadHadiths(HadithCategory.IMAN).orEmpty()
        val akhlaq = library.loadHadiths(HadithCategory.AKHLAQ).orEmpty()
        val ibadat = library.loadHadiths(HadithCategory.IBADAT).orEmpty()

        assertEquals(42, nawawi.size)
        assertEquals(120, iman.size)
        assertEquals(120, akhlaq.size)
        assertEquals(120, ibadat.size)

        val all = nawawi + iman + akhlaq + ibadat
        assertTrue("Expected zero boilerplate sharh strings on bundled hadiths", all.all { it.sharhText.isBlank() })
        val weakCount = ibadat.count { it.grade.contains("ضعيف") }
        assertEquals("Expected 19 weak Tirmidhi narrations preserved accurately", 19, weakCount)
    }

    @Test
    fun `url sanitizer blocks dangerous schemes and validates http hosts`() {
        assertNull(NourPlatformRules.sanitizeHttpUrl("javascript:alert(1)"))
        assertNull(NourPlatformRules.sanitizeHttpUrl("javascript:alert(1)", autoPrefixHttps = true))
        assertNull(NourPlatformRules.sanitizeHttpUrl("file:///etc/passwd"))
        assertNull(NourPlatformRules.sanitizeHttpUrl("content://media/external/video/1"))
        assertNull(NourPlatformRules.sanitizeHttpUrl("tel:+212600000000"))
        assertNull(NourPlatformRules.sanitizeHttpUrl("https://not a valid url.com"))
        assertNull(NourPlatformRules.sanitizeHttpUrl("https://localhost"))
        assertEquals("https://quran.com", NourPlatformRules.sanitizeHttpUrl("https://quran.com"))
        assertEquals("https://sunnah.com/bukhari", NourPlatformRules.sanitizeHttpUrl("sunnah.com/bukhari", autoPrefixHttps = true))
    }

    @Test
    fun `video upload validator enforces policy and quality thresholds`() {
        assertTrue(
            NourPlatformRules.validateVideoUploadSpecs("video/mp4", 10_000_000L, 720, true, true).valid
        )
        assertFalse(
            NourPlatformRules.validateVideoUploadSpecs("video/avi", 10_000_000L, 720, true, true).valid
        )
        assertFalse(
            NourPlatformRules.validateVideoUploadSpecs("video/mp4", 10_000_000L, 360, true, true).valid
        )
        assertFalse(
            NourPlatformRules.validateVideoUploadSpecs("video/mp4", 10_000_000L, 720, false, true).valid
        )
        assertFalse(
            NourPlatformRules.validateVideoUploadSpecs("video/mp4", 10_000_000L, 720, true, false).valid
        )
    }

    @Test
    fun `prayer time calculator returns valid ordered times for major cities`() {
        val cities = listOf(
            Triple("الدار البيضاء", 33.5731, -7.5898),
            Triple("مكة المكرمة", 21.4225, 39.8262),
            Triple("باريس", 48.8566, 2.3522),
            Triple("لندن", 51.5072, -0.1276)
        )
        for ((name, lat, lng) in cities) {
            val schedule = PrayerTimeCalculator.calculateDailySchedule(cityName = name, latitude = lat, longitude = lng)
            assertEquals(6, schedule.slots.size)
            val mins = schedule.slots.map { it.hour * 60 + it.minute }
            for (i in 0 until mins.lastIndex) {
                assertTrue("Prayer order broken for $name: $mins", mins[i] < mins[i + 1])
            }
            assertTrue("Qibla bearing out of range for $name: ${schedule.qiblaDegrees}", schedule.qiblaDegrees in 0.0..360.0)
        }
    }
}
