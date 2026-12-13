package com.example.service

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.*

data class AppLocation(
    val id: String,
    val cityEnglish: String,
    val cityUrdu: String,
    val cityHindi: String,
    val cityArabic: String,
    val state: String = "Rajasthan",
    val country: String = "India",
    val latitude: Double,
    val longitude: Double,
    val timeZoneOffsetHours: Double = 5.5,
    val timeZoneId: String = "Asia/Kolkata",
    val isGps: Boolean = false
) {
    fun displayName(langCode: String): String {
        val city = when (langCode) {
            "ur" -> cityUrdu
            "hi" -> cityHindi
            "ar" -> cityArabic
            else -> cityEnglish
        }
        return if (isGps) city else "$city, $state"
    }
}

enum class CalculationMethod(
    val id: String,
    val labelEn: String,
    val labelUr: String,
    val labelHi: String,
    val labelAr: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaMinutesAfterMaghrib: Int? = null
) {
    KARACHI(
        "KARACHI",
        "Univ. of Islamic Sciences, Karachi (India/Pak)",
        "جامعہ العلوم الاسلامیہ کراچی",
        "इस्लामिक साइंसेज विश्वविद्यालय, कराची",
        "جامعة العلوم الإسلامية بكراتشي",
        18.0, 18.0
    ),
    MWL(
        "MWL",
        "Muslim World League",
        "رابطہ عالم اسلامی",
        "मुस्लिम वर्ल्ड लीग",
        "رابطة العالم الإسلامي",
        18.0, 17.0
    ),
    UMM_AL_QURA(
        "UMM_AL_QURA",
        "Umm Al-Qura, Makkah",
        "ام القریٰ، مکہ مکرمہ",
        "उम्म अल-क़ुरा, मक्का",
        "أم القرى، مكة المكرمة",
        18.5, 0.0, 90
    ),
    ISNA(
        "ISNA",
        "ISNA (North America)",
        "اسلامک سوسائٹی آف نارتھ امریکہ",
        "ISNA (उत्तरी अमेरिका)",
        "الجمعية الإسلامية لأمريكا الشمالية",
        15.0, 15.0
    ),
    EGYPT(
        "EGYPT",
        "Egyptian General Authority",
        "مصری جنرل اتھارٹی",
        "मिस्र सामान्य प्राधिकरण",
        "الهيئة المصرية العامة للمساحة",
        19.5, 17.5
    );

    fun label(lang: String): String = when (lang) {
        "ur" -> labelUr
        "hi" -> labelHi
        "ar" -> labelAr
        else -> labelEn
    }

    companion object {
        fun fromId(id: String): CalculationMethod = entries.find { it.id == id } ?: KARACHI
    }
}

enum class AsrJuristicMethod(
    val id: String,
    val labelEn: String,
    val labelUr: String,
    val labelHi: String,
    val labelAr: String,
    val shadowFactor: Double
) {
    HANAFI(
        "HANAFI",
        "Hanafi (2x Shadow)",
        "حنفی (فقہ حنفی)",
        "हनफ़ी (2x छाया)",
        "حنفي (مثلين)",
        2.0
    ),
    STANDARD(
        "STANDARD",
        "Standard / Shafi'i (1x Shadow)",
        "شافعی / مالکی / حنبلی",
        "शाफ़ई / मानक (1x छाया)",
        "شافعي / مالكي / حنبلي (مثل)",
        1.0
    );

    fun label(lang: String): String = when (lang) {
        "ur" -> labelUr
        "hi" -> labelHi
        "ar" -> labelAr
        else -> labelEn
    }

    companion object {
        fun fromId(id: String): AsrJuristicMethod = entries.find { it.id == id } ?: HANAFI
    }
}

data class PrayerSlot(
    val key: String, // Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha
    val isMandatoryPrayer: Boolean,
    val minutesFromMidnight: Int,
    val formattedTime: String,
    val triggerEpochMillis: Long
)

data class PrayerTimesDay(
    val location: AppLocation,
    val method: CalculationMethod,
    val juristic: AsrJuristicMethod,
    val slots: List<PrayerSlot>,
    val nextPrayerKey: String,
    val nextPrayerFormatted: String,
    val nextPrayerTriggerMillis: Long,
    val qiblaBearingDegrees: Double
) {
    fun getSlot(key: String): PrayerSlot? = slots.find { it.key == key }
}

object PrayerTimeCalculator {

    const val KAABA_LAT = 21.4225
    const val KAABA_LNG = 39.8262

    val RAJASTHAN_AND_INDIA_CITIES = listOf(
        AppLocation("merta_city", "Merta City", "میرٹہ سٹی", "मेड़ता सिटी", "ميرتا سيتي", "Rajasthan", "India", 26.6476, 74.0338, 5.5),
        AppLocation("jaipur", "Jaipur", "جے پور", "जयपुर", "جايبور", "Rajasthan", "India", 26.9124, 75.7873, 5.5),
        AppLocation("jodhpur", "Jodhpur", "جودھپور", "जोधपुर", "جودبور", "Rajasthan", "India", 26.2389, 73.0243, 5.5),
        AppLocation("nagaur", "Nagaur", "ناگور", "नागौर", "ناغور", "Rajasthan", "India", 27.2020, 73.7339, 5.5),
        AppLocation("ajmer", "Ajmer", "اجمیر", "अजमेर", "أجمير", "Rajasthan", "India", 26.4499, 74.6399, 5.5),
        AppLocation("udaipur", "Udaipur", "ادے پور", "उदयपुर", "أودايبور", "Rajasthan", "India", 24.5854, 73.7125, 5.5),
        AppLocation("bikaner", "Bikaner", "بیکانیر", "बीकानेर", "بيكانير", "Rajasthan", "India", 28.0229, 73.3119, 5.5),
        AppLocation("kota", "Kota", "کوٹہ", "कोटा", "كوتا", "Rajasthan", "India", 25.2138, 75.8648, 5.5),
        AppLocation("alwar", "Alwar", "الور", "अलवर", "ألوار", "Rajasthan", "India", 27.5530, 76.6346, 5.5),
        AppLocation("bhilwara", "Bhilwara", "بھیلواڑہ", "भीलवाड़ा", "بهيلوارا", "Rajasthan", "India", 25.3407, 74.6313, 5.5),
        AppLocation("sikar", "Sikar", "سیکر", "सीकर", "سيكار", "Rajasthan", "India", 27.6094, 75.1398, 5.5),
        AppLocation("pushkar", "Pushkar", "پشکر", "पुष्कर", "بوشكار", "Rajasthan", "India", 26.4897, 74.5511, 5.5),
        AppLocation("delhi", "New Delhi", "نئی دہلی", "नई दिल्ली", "نيودلهي", "Delhi", "India", 28.6139, 77.2090, 5.5),
        AppLocation("mumbai", "Mumbai", "ممبئی", "मुंबई", "مومباي", "Maharashtra", "India", 19.0760, 72.8777, 5.5),
        AppLocation("hyderabad", "Hyderabad", "حیدرآباد", "हैदराबाद", "حيدر أباد", "Telangana", "India", 17.3850, 78.4867, 5.5)
    )

    fun findCityById(id: String): AppLocation {
        return RAJASTHAN_AND_INDIA_CITIES.find { it.id == id } ?: RAJASTHAN_AND_INDIA_CITIES.first()
    }

    const val DEFAULT_TIMEZONE_ID = "Asia/Kolkata"
    val ASIA_KOLKATA: TimeZone = TimeZone.getTimeZone(DEFAULT_TIMEZONE_ID)

    fun resolveTimeZone(location: AppLocation): TimeZone {
        return TimeZone.getTimeZone(location.timeZoneId.ifBlank { DEFAULT_TIMEZONE_ID })
    }

    fun calculateForDate(
        location: AppLocation,
        calendar: Calendar = Calendar.getInstance(ASIA_KOLKATA),
        method: CalculationMethod = CalculationMethod.KARACHI,
        juristic: AsrJuristicMethod = AsrJuristicMethod.HANAFI
    ): PrayerTimesDay {
        val targetTz = resolveTimeZone(location)
        val nowMillis = calendar.timeInMillis
        val localNow = Calendar.getInstance(targetTz).apply {
            timeInMillis = nowMillis
        }

        val year = localNow.get(Calendar.YEAR)
        val month = localNow.get(Calendar.MONTH) + 1
        val day = localNow.get(Calendar.DAY_OF_MONTH)
        val tzOffset = targetTz.getOffset(nowMillis) / 3_600_000.0

        val rawMinutes = computeRawMinutes(location.latitude, location.longitude, tzOffset, year, month, day, method, juristic)

        val baseMidnight = Calendar.getInstance(targetTz).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val orderedKeys = listOf(
            "Fajr" to true,
            "Sunrise" to false,
            "Dhuhr" to true,
            "Asr" to true,
            "Maghrib" to true,
            "Isha" to true
        )

        val maghribMins = rawMinutes["Maghrib"] ?: 0
        val slots = orderedKeys.map { (key, isMandatory) ->
            val mins = rawMinutes[key] ?: 0
            val extraDayOffset = if (key == "Isha" && mins < maghribMins) 1 else 0
            val triggerCal = Calendar.getInstance(targetTz).apply {
                timeInMillis = baseMidnight.timeInMillis
                add(Calendar.DAY_OF_MONTH, extraDayOffset)
                add(Calendar.MINUTE, mins)
            }
            PrayerSlot(
                key = key,
                isMandatoryPrayer = isMandatory,
                minutesFromMidnight = mins,
                formattedTime = formatMinutes(mins),
                triggerEpochMillis = triggerCal.timeInMillis
            )
        }

        // Strict daily sequence: Fajr -> Dhuhr -> Asr -> Maghrib -> Isha -> Tomorrow's Fajr
        val mandatorySequence = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
        val upcomingToday = mandatorySequence
            .mapNotNull { key -> slots.find { it.key == key } }
            .firstOrNull { it.triggerEpochMillis > nowMillis }

        val (nextKey, nextFormatted, nextTriggerMillis) = if (upcomingToday != null) {
            Triple(upcomingToday.key, upcomingToday.formattedTime, upcomingToday.triggerEpochMillis)
        } else {
            // Current time is after Isha -> compute tomorrow's Fajr in target timezone
            val tomorrow = Calendar.getInstance(targetTz).apply {
                timeInMillis = baseMidnight.timeInMillis
                add(Calendar.DAY_OF_MONTH, 1)
            }
            val tomorrowTzOffset = targetTz.getOffset(tomorrow.timeInMillis) / 3_600_000.0
            val tomorrowMins = computeRawMinutes(
                location.latitude,
                location.longitude,
                tomorrowTzOffset,
                tomorrow.get(Calendar.YEAR),
                tomorrow.get(Calendar.MONTH) + 1,
                tomorrow.get(Calendar.DAY_OF_MONTH),
                method,
                juristic
            )["Fajr"] ?: (rawMinutes["Fajr"] ?: 300)
            val tomorrowTrigger = Calendar.getInstance(targetTz).apply {
                timeInMillis = tomorrow.timeInMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MINUTE, tomorrowMins)
            }
            Triple("Fajr", formatMinutes(tomorrowMins), tomorrowTrigger.timeInMillis)
        }

        val qibla = calculateQiblaBearing(location.latitude, location.longitude)

        return PrayerTimesDay(
            location = location,
            method = method,
            juristic = juristic,
            slots = slots,
            nextPrayerKey = nextKey,
            nextPrayerFormatted = nextFormatted,
            nextPrayerTriggerMillis = nextTriggerMillis,
            qiblaBearingDegrees = qibla
        )
    }

    private fun computeRawMinutes(
        lat: Double,
        lng: Double,
        tzOffset: Double,
        year: Int,
        month: Int,
        day: Int,
        method: CalculationMethod,
        juristic: AsrJuristicMethod
    ): Map<String, Int> {
        val jd = getJulianDate(year, month, day) - lng / (15.0 * 24.0)
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2.0 * g))
        val e = 23.439 - 0.00000036 * d
        val decl = dasin(dsin(e) * dsin(l))
        val raHours = fixHour(datan2(dcos(e) * dsin(l), dcos(l)) / 15.0)
        var eqOfTime = q / 15.0 - raHours
        if (eqOfTime > 12.0) eqOfTime -= 24.0
        if (eqOfTime < -12.0) eqOfTime += 24.0

        val dhuhrHour = 12.0 + tzOffset - (lng / 15.0) - eqOfTime

        fun hourAngle(altDeg: Double): Double {
            val cosVal = (dsin(altDeg) - dsin(lat) * dsin(decl)) / (dcos(lat) * dcos(decl))
            return if (cosVal in -1.0..1.0) dacos(cosVal) else 0.0
        }

        val sunriseHour = dhuhrHour - hourAngle(-0.8333) / 15.0
        val sunsetHour = dhuhrHour + hourAngle(-0.8333) / 15.0
        val fajrHour = dhuhrHour - hourAngle(-method.fajrAngle) / 15.0
        val asrAlt = datan(1.0 / (juristic.shadowFactor + dtan(abs(lat - decl))))
        val asrHour = dhuhrHour + hourAngle(asrAlt) / 15.0
        val ishaHour = if (method.ishaMinutesAfterMaghrib != null) {
            sunsetHour + method.ishaMinutesAfterMaghrib / 60.0
        } else {
            dhuhrHour + hourAngle(-method.ishaAngle) / 15.0
        }

        return mapOf(
            "Fajr" to toMinutes(fajrHour),
            "Sunrise" to toMinutes(sunriseHour),
            "Dhuhr" to toMinutes(dhuhrHour),
            "Asr" to toMinutes(asrHour),
            "Maghrib" to toMinutes(sunsetHour),
            "Isha" to toMinutes(ishaHour)
        )
    }

    fun calculateQiblaBearing(latitude: Double, longitude: Double): Double {
        val latRad = Math.toRadians(latitude)
        val lngRad = Math.toRadians(longitude)
        val kaabaLatRad = Math.toRadians(KAABA_LAT)
        val kaabaLngRad = Math.toRadians(KAABA_LNG)
        val deltaLng = kaabaLngRad - lngRad
        val y = sin(deltaLng) * cos(kaabaLatRad)
        val x = cos(latRad) * sin(kaabaLatRad) - sin(latRad) * cos(kaabaLatRad) * cos(deltaLng)
        val deg = (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
        return (deg * 10.0).roundToInt() / 10.0
    }

    fun formatCountdown(millisRemaining: Long): String {
        val totalSecs = max(0L, millisRemaining / 1000L)
        val hrs = totalSecs / 3600L
        val mins = (totalSecs % 3600L) / 60L
        val secs = totalSecs % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    }

    fun formatMinutes(totalMinutes: Int): String {
        val mins = ((totalMinutes % (24 * 60)) + (24 * 60)) % (24 * 60)
        val hours24 = mins / 60
        val minutes = mins % 60
        val amPm = if (hours24 >= 12) "PM" else "AM"
        val hours12 = when {
            hours24 == 0 -> 12
            hours24 > 12 -> hours24 - 12
            else -> hours24
        }
        return String.format(Locale.US, "%02d:%02d %s", hours12, minutes, amPm)
    }

    private fun getJulianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun dsin(d: Double): Double = sin(Math.toRadians(d))
    private fun dcos(d: Double): Double = cos(Math.toRadians(d))
    private fun dtan(d: Double): Double = tan(Math.toRadians(d))
    private fun dasin(x: Double): Double = Math.toDegrees(asin(x.coerceIn(-1.0, 1.0)))
    private fun dacos(x: Double): Double = Math.toDegrees(acos(x.coerceIn(-1.0, 1.0)))
    private fun datan(x: Double): Double = Math.toDegrees(atan(x))
    private fun datan2(y: Double, x: Double): Double = Math.toDegrees(atan2(y, x))
    private fun fixAngle(angle: Double): Double = (angle % 360.0 + 360.0) % 360.0
    private fun fixHour(hour: Double): Double = (hour % 24.0 + 24.0) % 24.0
    private fun toMinutes(decHours: Double): Int = (fixHour(decHours) * 60.0).roundToInt() % (24 * 60)

    fun formatGregorianDate(calendar: Calendar, langCode: String): String {
        val locale = when (langCode) {
            "ur" -> Locale("ur", "IN")
            "hi" -> Locale("hi", "IN")
            "ar" -> Locale("ar")
            else -> Locale.ENGLISH
        }
        return SimpleDateFormat("EEEE, dd MMMM yyyy", locale).apply {
            timeZone = calendar.timeZone
        }.format(calendar.time)
    }
}
