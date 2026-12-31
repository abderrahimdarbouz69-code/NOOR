package com.example.domain

import android.icu.util.IslamicCalendar
import android.icu.util.ULocale
import com.example.model.HijriCalendarDay
import com.example.model.HijriDateInfo
import java.util.Calendar
import java.util.Locale

/**
 * Hijri Calendar Engine using Android ICU IslamicCalendar (Umm al-Qura)
 * for accurate Islamic dates, White Days (الأيام البيض), and Islamic occasions.
 */
object HijriCalendarEngine {

    val hijriMonthsArabic = listOf(
        "محرّم",
        "صفر",
        "ربيع الأول",
        "ربيع الآخر",
        "جمادى الأولى",
        "جمادى الآخرة",
        "رجب",
        "شعبان",
        "رمضان",
        "شوّال",
        "ذو القعدة",
        "ذو الحجة"
    )

    private val weekdaysArabic = mapOf(
        Calendar.SUNDAY to "الأحد",
        Calendar.MONDAY to "الإثنين",
        Calendar.TUESDAY to "الثلاثاء",
        Calendar.WEDNESDAY to "الأربعاء",
        Calendar.THURSDAY to "الخميس",
        Calendar.FRIDAY to "الجمعة",
        Calendar.SATURDAY to "السبت"
    )

    private val gregorianMonthsArabic = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    fun getHijriDate(gregorianCal: Calendar = Calendar.getInstance()): HijriDateInfo {
        val icuCal = IslamicCalendar(ULocale("ar_SA@calendar=islamic-umalqura"))
        icuCal.timeInMillis = gregorianCal.timeInMillis

        val hDay = icuCal.get(IslamicCalendar.DAY_OF_MONTH)
        val hMonthIndex = icuCal.get(IslamicCalendar.MONTH).coerceIn(0, 11)
        val hYear = icuCal.get(IslamicCalendar.YEAR)

        val gDay = gregorianCal.get(Calendar.DAY_OF_MONTH)
        val gMonthIndex = gregorianCal.get(Calendar.MONTH).coerceIn(0, 11)
        val gYear = gregorianCal.get(Calendar.YEAR)
        val weekday = weekdaysArabic[gregorianCal.get(Calendar.DAY_OF_WEEK)] ?: ""

        val gregorianLabel = "$gDay ${gregorianMonthsArabic[gMonthIndex]} $gYear م"
        val occasion = getOccasionNote(hMonthIndex + 1, hDay, gregorianCal.get(Calendar.DAY_OF_WEEK))

        return HijriDateInfo(
            day = hDay,
            month = hMonthIndex + 1,
            monthNameArabic = hijriMonthsArabic[hMonthIndex],
            year = hYear,
            weekdayArabic = weekday,
            gregorianLabel = gregorianLabel,
            occasionNote = occasion
        )
    }

    fun getMonthGrid(monthOffset: Int = 0): Pair<HijriDateInfo, List<HijriCalendarDay>> {
        val todayGreg = Calendar.getInstance()
        val todayIcu = IslamicCalendar(ULocale("ar_SA@calendar=islamic-umalqura"))
        todayIcu.timeInMillis = todayGreg.timeInMillis

        val targetIcu = IslamicCalendar(ULocale("ar_SA@calendar=islamic-umalqura"))
        targetIcu.timeInMillis = todayGreg.timeInMillis
        targetIcu.set(IslamicCalendar.DAY_OF_MONTH, 1)
        targetIcu.add(IslamicCalendar.MONTH, monthOffset)

        val targetMonth = targetIcu.get(IslamicCalendar.MONTH)
        val targetYear = targetIcu.get(IslamicCalendar.YEAR)
        val daysInMonth = targetIcu.getActualMaximum(IslamicCalendar.DAY_OF_MONTH)

        val days = (1..daysInMonth).map { day ->
            val dayIcu = IslamicCalendar(ULocale("ar_SA@calendar=islamic-umalqura"))
            dayIcu.set(IslamicCalendar.YEAR, targetYear)
            dayIcu.set(IslamicCalendar.MONTH, targetMonth)
            dayIcu.set(IslamicCalendar.DAY_OF_MONTH, day)

            val gCal = Calendar.getInstance().apply { timeInMillis = dayIcu.timeInMillis }
            val isToday = day == todayIcu.get(IslamicCalendar.DAY_OF_MONTH) &&
                targetMonth == todayIcu.get(IslamicCalendar.MONTH) &&
                targetYear == todayIcu.get(IslamicCalendar.YEAR)

            HijriCalendarDay(
                hijriDay = day,
                gregorianDay = gCal.get(Calendar.DAY_OF_MONTH),
                gregorianMonth = gCal.get(Calendar.MONTH) + 1,
                isToday = isToday,
                isCurrentHijriMonth = true,
                isWhiteDay = day in listOf(13, 14, 15)
            )
        }

        val headerCal = Calendar.getInstance().apply { timeInMillis = targetIcu.timeInMillis }
        val headerInfo = getHijriDate(headerCal)
        return headerInfo to days
    }

    private fun getOccasionNote(hijriMonth: Int, hijriDay: Int, dayOfWeek: Int): String? {
        return when {
            hijriMonth == 1 && hijriDay == 1 -> "رأس السنة الهجرية"
            hijriMonth == 1 && hijriDay == 10 -> "يوم عاشوراء — يُستحب صيامه"
            hijriMonth == 7 && hijriDay in 1..30 -> "شهر رجب من الأشهر الحرم"
            hijriMonth == 9 && hijriDay == 1 -> "غرة شهر رمضان المبارك"
            hijriMonth == 9 && hijriDay in 21..30 -> "العشر الأواخر من رمضان"
            hijriMonth == 10 && hijriDay == 1 -> "عيد الفطر المبارك"
            hijriMonth == 12 && hijriDay == 9 -> "يوم عرفة — صيامه يكفّر سنتين"
            hijriMonth == 12 && hijriDay == 10 -> "عيد الأضحى المبارك"
            hijriDay in 13..15 -> "الأيام البيض — يُستحب صيامها"
            dayOfWeek == Calendar.FRIDAY -> "يوم الجمعة — الإكثار من الصلاة على النبي ﷺ وقراءة الكهف"
            dayOfWeek == Calendar.MONDAY || dayOfWeek == Calendar.THURSDAY -> "سُنّة صيام الإثنين والخميس"
            else -> null
        }
    }

    fun todayDateKey(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }
}
