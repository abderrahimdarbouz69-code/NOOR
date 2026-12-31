package com.example.domain

import com.example.data.local.AdhanAlarmPreferences
import com.example.data.local.PrayerCalcMethod
import com.example.model.DailyPrayerSchedule
import com.example.model.PrayerTimeSlot
import com.example.model.PrayerType
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Astronomical solar prayer-time engine supporting multiple recognized calculation methods,
 * independent per-prayer manual minute offsets, and Qibla bearing toward the Kaaba.
 */
object PrayerTimeCalculator {

    private const val KAABA_LAT = 21.422487
    private const val KAABA_LNG = 39.826206

    data class CityPreset(val arabicName: String, val latitude: Double, val longitude: Double)

    val popularCities = listOf(
        CityPreset("مكة المكرمة", 21.4225, 39.8262),
        CityPreset("المدينة المنورة", 24.4672, 39.6111),
        CityPreset("الرياض", 24.7136, 46.6753),
        CityPreset("القاهرة", 30.0444, 31.2357),
        CityPreset("الجزائر", 36.7538, 3.0588),
        CityPreset("الرباط", 34.0209, -6.8416),
        CityPreset("عمّان", 31.9454, 35.9284),
        CityPreset("إسطنبول", 41.0082, 28.9784),
        CityPreset("باريس", 48.8566, 2.3522),
        CityPreset("لندن", 51.5072, -0.1276)
    )

    private val timeZoneCityMap = mapOf(
        "Africa/Casablanca" to CityPreset("الدار البيضاء", 33.5731, -7.5898),
        "Africa/El_Aaiun" to CityPreset("العيون", 27.1253, -13.1625),
        "Africa/Algiers" to CityPreset("الجزائر", 36.7538, 3.0588),
        "Africa/Tunis" to CityPreset("تونس", 36.8065, 10.1815),
        "Africa/Tripoli" to CityPreset("طرابلس", 32.8872, 13.1913),
        "Africa/Cairo" to CityPreset("القاهرة", 30.0444, 31.2357),
        "Africa/Khartoum" to CityPreset("الخرطوم", 15.5007, 32.5599),
        "Africa/Dakar" to CityPreset("داكار", 14.7167, -17.4677),
        "Africa/Lagos" to CityPreset("لاغوس", 6.5244, 3.3792),
        "Africa/Nouakchott" to CityPreset("نواكشوط", 18.0735, -15.9582),
        "Asia/Riyadh" to CityPreset("الرياض", 24.7136, 46.6753),
        "Asia/Dubai" to CityPreset("دبي", 25.2048, 55.2708),
        "Asia/Qatar" to CityPreset("الدوحة", 25.2854, 51.5310),
        "Asia/Kuwait" to CityPreset("الكويت", 29.3759, 47.9774),
        "Asia/Bahrain" to CityPreset("المنامة", 26.2285, 50.5860),
        "Asia/Muscat" to CityPreset("مسقط", 23.5880, 58.3829),
        "Asia/Amman" to CityPreset("عمّان", 31.9454, 35.9284),
        "Asia/Baghdad" to CityPreset("بغداد", 33.3152, 44.3661),
        "Asia/Beirut" to CityPreset("بيروت", 33.8938, 35.5018),
        "Asia/Damascus" to CityPreset("دمشق", 33.5138, 36.2765),
        "Asia/Jerusalem" to CityPreset("القدس", 31.7683, 35.2137),
        "Asia/Gaza" to CityPreset("غزة", 31.5017, 34.4668),
        "Asia/Hebron" to CityPreset("الخليل", 31.5326, 35.0998),
        "Asia/Aden" to CityPreset("عدن", 12.7855, 45.0187),
        "Asia/Karachi" to CityPreset("كراتشي", 24.8607, 67.0011),
        "Asia/Dhaka" to CityPreset("دكا", 23.8103, 90.4125),
        "Asia/Jakarta" to CityPreset("جاكرتا", -6.2088, 106.8456),
        "Asia/Kuala_Lumpur" to CityPreset("كوالالمبور", 3.1390, 101.6869),
        "Asia/Tehran" to CityPreset("طهران", 35.6892, 51.3890),
        "Europe/Istanbul" to CityPreset("إسطنبول", 41.0082, 28.9784),
        "Asia/Istanbul" to CityPreset("إسطنبول", 41.0082, 28.9784),
        "Europe/Paris" to CityPreset("باريس", 48.8566, 2.3522),
        "Europe/London" to CityPreset("لندن", 51.5072, -0.1276),
        "Europe/Madrid" to CityPreset("مدريد", 40.4168, -3.7038),
        "Europe/Berlin" to CityPreset("برلين", 52.5200, 13.4050),
        "Europe/Brussels" to CityPreset("بروكسل", 50.8503, 4.3517),
        "Europe/Amsterdam" to CityPreset("أمستردام", 52.3676, 4.9041),
        "Europe/Rome" to CityPreset("روما", 41.9028, 12.4964),
        "Europe/Stockholm" to CityPreset("ستوكهولم", 59.3293, 18.0686),
        "America/New_York" to CityPreset("نيويورك", 40.7128, -74.0060),
        "America/Toronto" to CityPreset("تورونتو", 43.6532, -79.3832),
        "America/Chicago" to CityPreset("شيكاغو", 41.8781, -87.6298),
        "America/Los_Angeles" to CityPreset("لوس أنجلوس", 34.0522, -118.2437),
        "America/Montreal" to CityPreset("مونتريال", 45.5017, -73.5673),
        "Australia/Sydney" to CityPreset("سيدني", -33.8688, 151.2093)
    )

    /**
     * Automatically resolves a sensible default city/coordinates completely offline using the
     * device's system timezone (zero internet and zero GPS permission required).
     */
    fun detectDefaultCityFromTimeZone(timeZone: TimeZone = TimeZone.getDefault()): CityPreset {
        timeZoneCityMap[timeZone.id]?.let { return it }

        val offsetHours = timeZone.getOffset(System.currentTimeMillis()) / 3_600_000.0
        val estimatedLng = (offsetHours * 15.0).coerceIn(-180.0, 180.0)
        return when {
            offsetHours in 2.5..3.5 -> CityPreset("مكة المكرمة", 21.4225, 39.8262)
            offsetHours in 1.5..2.5 -> CityPreset("القاهرة", 30.0444, 31.2357)
            offsetHours in 0.5..1.5 -> CityPreset("الجزائر", 36.7538, 3.0588)
            offsetHours in -0.5..0.5 -> CityPreset("الرباط", 34.0209, -6.8416)
            offsetHours in 3.5..4.5 -> CityPreset("دبي", 25.2048, 55.2708)
            else -> CityPreset("حسب منطقتك الزمنية", 25.0, estimatedLng)
        }
    }

    fun calculateQiblaBearing(latitude: Double, longitude: Double): Double {
        val phiK = Math.toRadians(KAABA_LAT)
        val lambdaK = Math.toRadians(KAABA_LNG)
        val phi = Math.toRadians(latitude)
        val lambda = Math.toRadians(longitude)
        val y = sin(lambdaK - lambda)
        val x = cos(phi) * tan(phiK) - sin(phi) * cos(lambdaK - lambda)
        val deg = Math.toDegrees(atan2(y, x))
        return (deg + 360.0) % 360.0
    }

    fun calculateDailySchedule(
        cityName: String,
        latitude: Double,
        longitude: Double,
        adhanPrefs: AdhanAlarmPreferences = AdhanAlarmPreferences(),
        calendar: Calendar = Calendar.getInstance(),
        sourceLabel: String? = null
    ): DailyPrayerSchedule {
        val method: PrayerCalcMethod = adhanPrefs.calcMethod
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val tzOffsetHours = calendar.timeZone.getOffset(calendar.timeInMillis) / 3_600_000.0

        val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)
        val d = jd - 2451545.0

        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = Math.toDegrees(atan2(dcos(e) * dsin(l), dcos(l))) / 15.0
        val decl = Math.toDegrees(asin(dsin(e) * dsin(l)))
        val eqt = (q / 15.0) - fixHour(ra)

        val dhuhrDecimal = fixHour(12.0 + tzOffsetHours - longitude / 15.0 - eqt)

        val fajrDecimal = dhuhrDecimal - sunAngleTime(method.fajrAngle, latitude, decl)
        val sunriseDecimal = dhuhrDecimal - sunAngleTime(0.833, latitude, decl)
        val asrDecimal = dhuhrDecimal + asrTime(1.0, latitude, decl)
        val maghribDecimal = dhuhrDecimal + sunAngleTime(0.833, latitude, decl)
        val ishaDecimal = if (method == PrayerCalcMethod.UMM_AL_QURA) {
            maghribDecimal + 1.5 // Standard Umm al-Qura: 90 minutes after Maghrib
        } else {
            dhuhrDecimal + sunAngleTime(method.ishaAngle, latitude, decl)
        }

        val rawSlots = listOf(
            PrayerType.FAJR to fajrDecimal,
            PrayerType.SUNRISE to sunriseDecimal,
            PrayerType.DHUHR to dhuhrDecimal,
            PrayerType.ASR to asrDecimal,
            PrayerType.MAGHRIB to maghribDecimal,
            PrayerType.ISHA to ishaDecimal
        )

        val nowMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        var nextFound = false

        val slots = rawSlots.map { (type, decHour) ->
            val (baseH, baseM) = decimalToHourMinute(decHour)
            val offset = adhanPrefs.offsetForPrayer(type.key)
            val adjustedTotal = ((baseH * 60 + baseM + offset) % (24 * 60) + (24 * 60)) % (24 * 60)
            val h = adjustedTotal / 60
            val m = adjustedTotal % 60
            val isNext = !nextFound && adjustedTotal > nowMinutes && type != PrayerType.SUNRISE
            if (isNext) nextFound = true
            PrayerTimeSlot(
                type = type,
                hour = h,
                minute = m,
                formattedTime = formatTime12Arabic(h, m),
                isNext = isNext
            )
        }

        val finalSlots = if (!nextFound && slots.isNotEmpty()) {
            slots.mapIndexed { idx, slot -> if (idx == 0) slot.copy(isNext = true) else slot }
        } else {
            slots
        }

        val nextSlot = finalSlots.firstOrNull { it.isNext } ?: finalSlots.first()
        val nextMinutes = nextSlot.hour * 60 + nextSlot.minute
        val diffMinutes = if (nextMinutes > nowMinutes) {
            nextMinutes - nowMinutes
        } else {
            (24 * 60 - nowMinutes) + nextMinutes
        }
        val remH = diffMinutes / 60
        val remM = diffMinutes % 60
        val remainingLabel = when {
            remH > 0 -> "متبقي $remH ساعة و$remM دقيقة"
            else -> "متبقي $remM دقيقة"
        }

        val dateLabel = String.format(Locale.US, "%04d/%02d/%02d", year, month, day)
        val resolvedSource = sourceLabel ?: if (adhanPrefs.useLocalMosqueSchedule && adhanPrefs.mosqueName.isNotBlank()) {
            "توقيت المسجد المحلي: ${adhanPrefs.mosqueName}"
        } else {
            "حساب فلكي دقيق (${method.arabicName})"
        }

        return DailyPrayerSchedule(
            cityName = cityName,
            dateLabel = dateLabel,
            slots = finalSlots,
            nextPrayer = nextSlot,
            remainingLabel = remainingLabel,
            qiblaDegrees = calculateQiblaBearing(latitude, longitude),
            sourceLabel = resolvedSource
        )
    }

    fun formatTime12Arabic(hour24: Int, minute: Int): String {
        val period = if (hour24 < 12) "ص" else "م"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%02d:%02d %s", hour12, minute, period)
    }

    private fun decimalToHourMinute(value: Double): Pair<Int, Int> {
        val normalized = fixHour(value + 0.5 / 60.0)
        val hours = floor(normalized).toInt() % 24
        val minutes = floor((normalized - floor(normalized)) * 60.0).toInt() % 60
        return hours to minutes
    }

    private fun sunAngleTime(angle: Double, latitude: Double, decl: Double): Double {
        val num = -dsin(angle) - dsin(latitude) * dsin(decl)
        val den = dcos(latitude) * dcos(decl)
        val ratio = (num / den).coerceIn(-0.9999, 0.9999)
        return Math.toDegrees(acos(ratio)) / 15.0
    }

    private fun asrTime(factor: Double, latitude: Double, decl: Double): Double {
        val angle = -Math.toDegrees(atan2(1.0, factor + tan(Math.toRadians(kotlin.math.abs(latitude - decl)))))
        return sunAngleTime(angle, latitude, decl)
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun dsin(d: Double) = sin(Math.toRadians(d))
    private fun dcos(d: Double) = cos(Math.toRadians(d))
    private fun fixAngle(a: Double): Double {
        var res = a - 360.0 * floor(a / 360.0)
        if (res < 0) res += 360.0
        return res
    }

    private fun fixHour(a: Double): Double {
        var res = a - 24.0 * floor(a / 24.0)
        if (res < 0) res += 24.0
        return res
    }
}
