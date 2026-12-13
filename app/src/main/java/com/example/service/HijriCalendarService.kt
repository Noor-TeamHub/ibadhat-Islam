package com.example.service

import android.icu.util.IslamicCalendar
import android.icu.util.ULocale
import java.util.Calendar
import java.util.Date

data class HijriDateInfo(
    val year: Int,
    val month: Int, // 1..12
    val day: Int,   // 1..30
    val monthNameEn: String,
    val monthNameAr: String,
    val monthNameUr: String,
    val monthNameHi: String
) {
    fun monthName(lang: String): String = when (lang) {
        "ar" -> monthNameAr
        "ur" -> monthNameUr
        "hi" -> monthNameHi
        else -> monthNameEn
    }

    fun formatted(lang: String): String {
        return when (lang) {
            "ar" -> "$day $monthNameAr $year هـ"
            "ur" -> "$day $monthNameUr $year ھ"
            "hi" -> "$day $monthNameHi $year हिजरी"
            else -> "$day $monthNameEn $year AH"
        }
    }
}

data class IslamicEvent(
    val id: String,
    val hijriMonth: Int,
    val hijriDay: Int,
    val titleEn: String,
    val titleUr: String,
    val titleHi: String,
    val titleAr: String,
    val descriptionEn: String,
    val descriptionUr: String,
    val descriptionHi: String,
    val descriptionAr: String
) {
    fun title(lang: String): String = when (lang) {
        "ur" -> titleUr
        "hi" -> titleHi
        "ar" -> titleAr
        else -> titleEn
    }

    fun description(lang: String): String = when (lang) {
        "ur" -> descriptionUr
        "hi" -> descriptionHi
        "ar" -> descriptionAr
        else -> descriptionEn
    }
}

data class HijriCalendarCell(
    val hijriDay: Int,
    val hijriMonth: Int,
    val hijriYear: Int,
    val gregorianDay: Int,
    val gregorianMonthShort: String,
    val gregorianTimeMillis: Long,
    val isToday: Boolean,
    val event: IslamicEvent?
)

data class UpcomingIslamicEvent(
    val event: IslamicEvent,
    val hijriYear: Int,
    val gregorianDateMillis: Long,
    val daysRemaining: Int
)

object HijriCalendarService {

    private val monthNamesEn = listOf(
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
        "Jumada al-Awwal", "Jumada al-Thani", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhul Qi'dah", "Dhul Hijjah"
    )
    private val monthNamesAr = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )
    private val monthNamesUr = listOf(
        "محرم الحرام", "صفر المظفر", "ربیع الاول", "ربیع الثانی",
        "جمادی الاول", "جمادی الثانی", "رجب المرجب", "شعبان المعظم",
        "رمضان المبارک", "شوال المکرم", "ذوالقعدہ", "ذوالحجہ"
    )
    private val monthNamesHi = listOf(
        "मुहर्रम", "सफ़र", "रबीउल अव्वल", "रबीउल आख़िर",
        "जुमादा अल-अव्वल", "जुमादा अल-आख़िर", "रजब", "शाबान",
        "रमज़ान", "शव्वाल", "ज़ुल क़ादा", "ज़ुल हिज्जा"
    )

    val ISLAMIC_EVENTS = listOf(
        IslamicEvent(
            "new_year", 1, 1,
            "Islamic New Year", "نیا اسلامی سال", "इस्लामी नव वर्ष", "رأس السنة الهجرية",
            "1st of Muharram – Beginning of the Hijri calendar year.",
            "یکم محرم الحرام – اسلامی ہجری سال کا آغاز۔",
            "1 मुहर्रम – हिजरी वर्ष की शुरुआत।",
            "الأول من محرم – بداية العام الهجري."
        ),
        IslamicEvent(
            "ashura", 1, 10,
            "Day of Ashura", "یومِ عاشورہ", "यौम-ए-आशूरा", "يوم عاشوراء",
            "10th of Muharram – Sacred day of fasting and remembrance.",
            "10 محرم – روزہ اور عظیم تاریخی دن۔",
            "10 मुहर्रम – रोज़ा और इबादत का मुबारक दिन।",
            "العاشر من محرم – يوم صيام وذكرى عظيمة."
        ),
        IslamicEvent(
            "milad", 3, 12,
            "Eid Milad-un-Nabi ﷺ", "عید میلاد النبی ﷺ", "ईद मिलादुन्नबी ﷺ", "المولد النبوي الشريف",
            "12th of Rabi' al-Awwal – Honoring the birth of Prophet Muhammad ﷺ.",
            "12 ربیع الاول – ولادتِ باسعادت حضرت محمد ﷺ۔",
            "12 रबीउल अव्वल – पैग़म्बर मुहम्मद ﷺ की विलादत।",
            "الثاني عشر من ربيع الأول – ذكرى مولد النبي ﷺ."
        ),
        IslamicEvent(
            "miraj", 7, 27,
            "Shab-e-Miraj", "شبِ معراج", "शब-ए-मेराज", "ليلة الإسراء والمعراج",
            "27th of Rajab – Night Journey and Ascension of the Prophet ﷺ.",
            "27 رجب – سفرِ معراج النبی ﷺ کی بابرکت رات۔",
            "27 रजब – नबी ﷺ के मेराज की मुबारक रात।",
            "السابع والعشرون من رجب – ليلة الإسراء والمعراج."
        ),
        IslamicEvent(
            "shab_e_barat", 8, 15,
            "Shab-e-Barat", "شبِ برات", "शब-ए-बरात", "ليلة النصف من شعبان",
            "15th of Sha'ban – Night of mercy, prayer, and seeking forgiveness.",
            "15 شعبان – مغفرت، دعا اور عبادت کی بابرکت رات۔",
            "15 शाबान – मग़फ़िरत और दुआओं की मुबारक रात।",
            "النصف من شعبان – ليلة المغفرة والدعاء."
        ),
        IslamicEvent(
            "ramadan_start", 9, 1,
            "Start of Ramadan", "آغازِ رمضان المبارک", "रमज़ान की शुरुआत", "بداية شهر رمضان",
            "1st of Ramadan – Beginning of the blessed month of fasting.",
            "یکم رمضان المبارک – روزوں اور برکتوں کے مہینے کا آغاز۔",
            "1 रमज़ान – रोज़ों और रहमतों के महीने की शुरुआत।",
            "الأول من رمضان – بداية شهر الصيام والبركات."
        ),
        IslamicEvent(
            "laylatul_qadr", 9, 27,
            "Laylatul Qadr (27th Night)", "شبِ قدر (ستائیسویں رات)", "लैलतुल क़द्र", "ليلة القدر",
            "27th of Ramadan – The Night of Power, better than a thousand months.",
            "27 رمضان – ہزار مہینوں سے بہتر بابرکت رات۔",
            "27 रमज़ान – हज़ार महीनों से बेहतर मुबारक रात।",
            "السابع والعشرون من رمضان – ليلة خير من ألف شهر."
        ),
        IslamicEvent(
            "eid_ul_fitr", 10, 1,
            "Eid-ul-Fitr", "عید الفطر", "ईद-उल-फ़ित्र", "عيد الفطر المبارك",
            "1st of Shawwal – Celebration after completing the month of Ramadan.",
            "یکم شوال – رمضان کی تکمیل پر خوشی اور شکرانے کی عید۔",
            "1 शव्वाल – रमज़ान के बाद खुशी और शुक्राने की ईद।",
            "الأول من شوال – عيد الفطر المبارك."
        ),
        IslamicEvent(
            "arafah", 12, 9,
            "Day of Arafah", "یومِ عرفہ", "यौम-ए-अराफ़ा", "يوم عرفة",
            "9th of Dhul Hijjah – Day of Hajj gathering and immense forgiveness.",
            "9 ذوالحجہ – وقوفِ عرفہ اور مغفرت کا عظیم دن۔",
            "9 ज़ुल हिज्जा – हज और मग़फ़िरत का महान दिन।",
            "التاسع من ذي الحجة – يوم الوقوف بعرفة."
        ),
        IslamicEvent(
            "eid_ul_adha", 12, 10,
            "Eid-ul-Adha", "عید الاضحیٰ", "ईद-उल-अज़हा", "عيد الأضحى المبارك",
            "10th of Dhul Hijjah – Festival of Sacrifice commemorating Prophet Ibrahim (AS).",
            "10 ذوالحجہ – سنتِ ابراہیمی اور قربانی کی عید۔",
            "10 ज़ुल हिज्जा – कुर्बानी और ईद-उल-अज़हा।",
            "العشر من ذي الحجة – عيد الأضحى المبارك."
        )
    )

    private fun createUmmAlQuraCalendar(
        timeMillis: Long,
        tz: java.util.TimeZone = PrayerTimeCalculator.ASIA_KOLKATA
    ): IslamicCalendar {
        return IslamicCalendar(
            android.icu.util.TimeZone.getTimeZone(tz.id),
            ULocale("@calendar=islamic-umalqura")
        ).apply {
            time = Date(timeMillis)
        }
    }

    fun getHijriDate(
        gregorianCal: Calendar = Calendar.getInstance(PrayerTimeCalculator.ASIA_KOLKATA),
        offsetDays: Int = 0
    ): HijriDateInfo {
        val shifted = (gregorianCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, offsetDays)
        }
        val islamic = createUmmAlQuraCalendar(shifted.timeInMillis, gregorianCal.timeZone)
        val year = islamic.get(IslamicCalendar.YEAR)
        val monthZeroBased = islamic.get(IslamicCalendar.MONTH).coerceIn(0, 11)
        val day = islamic.get(IslamicCalendar.DAY_OF_MONTH)
        return HijriDateInfo(
            year = year,
            month = monthZeroBased + 1,
            day = day,
            monthNameEn = monthNamesEn[monthZeroBased],
            monthNameAr = monthNamesAr[monthZeroBased],
            monthNameUr = monthNamesUr[monthZeroBased],
            monthNameHi = monthNamesHi[monthZeroBased]
        )
    }

    fun getMonthHeaderInfo(hijriYear: Int, hijriMonth1Based: Int): HijriDateInfo {
        val idx = (hijriMonth1Based - 1).coerceIn(0, 11)
        return HijriDateInfo(
            year = hijriYear,
            month = idx + 1,
            day = 1,
            monthNameEn = monthNamesEn[idx],
            monthNameAr = monthNamesAr[idx],
            monthNameUr = monthNamesUr[idx],
            monthNameHi = monthNamesHi[idx]
        )
    }

    /**
     * Returns pair of (leadingEmptyWeekdaySlotsSun0..6, list of HijriCalendarCell for the month).
     */
    fun getHijriMonthGrid(
        hijriYear: Int,
        hijriMonth1Based: Int,
        offsetDays: Int = 0,
        tz: java.util.TimeZone = PrayerTimeCalculator.ASIA_KOLKATA
    ): Pair<Int, List<HijriCalendarCell>> {
        val todayShifted = getHijriDate(Calendar.getInstance(tz), offsetDays)

        val islamic = IslamicCalendar(
            android.icu.util.TimeZone.getTimeZone(tz.id),
            ULocale("@calendar=islamic-umalqura")
        ).apply {
            set(IslamicCalendar.YEAR, hijriYear)
            set(IslamicCalendar.MONTH, hijriMonth1Based - 1)
            set(IslamicCalendar.DAY_OF_MONTH, 1)
        }

        val maxDays = islamic.getActualMaximum(IslamicCalendar.DAY_OF_MONTH).coerceIn(29, 30)
        // Adjust underlying Gregorian timestamp inversely by offsetDays so that with offsetDays applied it lands on this Hijri date
        val firstGregorianCal = Calendar.getInstance(tz).apply {
            time = islamic.time
            add(Calendar.DAY_OF_MONTH, -offsetDays)
        }
        val leadingEmpty = firstGregorianCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY // 0 = Sunday .. 6 = Saturday

        val shortMonthFmt = java.text.SimpleDateFormat("MMM", java.util.Locale.ENGLISH).apply {
            timeZone = tz
        }
        val cells = (1..maxDays).map { dayNum ->
            val dayGreg = (firstGregorianCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_MONTH, dayNum - 1)
            }
            val isToday = (hijriYear == todayShifted.year && hijriMonth1Based == todayShifted.month && dayNum == todayShifted.day)
            val event = ISLAMIC_EVENTS.find { it.hijriMonth == hijriMonth1Based && it.hijriDay == dayNum }
            HijriCalendarCell(
                hijriDay = dayNum,
                hijriMonth = hijriMonth1Based,
                hijriYear = hijriYear,
                gregorianDay = dayGreg.get(Calendar.DAY_OF_MONTH),
                gregorianMonthShort = shortMonthFmt.format(dayGreg.time),
                gregorianTimeMillis = dayGreg.timeInMillis,
                isToday = isToday,
                event = event
            )
        }
        return leadingEmpty to cells
    }

    fun getGregorianMillisForHijri(
        hijriYear: Int,
        hijriMonth1Based: Int,
        hijriDay: Int,
        offsetDays: Int = 0,
        tz: java.util.TimeZone = PrayerTimeCalculator.ASIA_KOLKATA
    ): Long {
        val islamic = IslamicCalendar(
            android.icu.util.TimeZone.getTimeZone(tz.id),
            ULocale("@calendar=islamic-umalqura")
        ).apply {
            set(IslamicCalendar.YEAR, hijriYear)
            set(IslamicCalendar.MONTH, hijriMonth1Based - 1)
            set(IslamicCalendar.DAY_OF_MONTH, hijriDay)
        }
        val cal = Calendar.getInstance(tz).apply {
            time = islamic.time
            add(Calendar.DAY_OF_MONTH, -offsetDays)
        }
        return cal.timeInMillis
    }

    fun getUpcomingEvents(
        offsetDays: Int = 0,
        tz: java.util.TimeZone = PrayerTimeCalculator.ASIA_KOLKATA
    ): List<UpcomingIslamicEvent> {
        val todayCal = Calendar.getInstance(tz).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayHijri = getHijriDate(todayCal, offsetDays)

        return ISLAMIC_EVENTS.map { ev ->
            val targetYear = if (
                ev.hijriMonth > todayHijri.month ||
                (ev.hijriMonth == todayHijri.month && ev.hijriDay >= todayHijri.day)
            ) {
                todayHijri.year
            } else {
                todayHijri.year + 1
            }
            val targetMillis = getGregorianMillisForHijri(targetYear, ev.hijriMonth, ev.hijriDay, offsetDays, tz)
            val targetDayStart = Calendar.getInstance(tz).apply {
                timeInMillis = targetMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val diffDays = ((targetDayStart - todayCal.timeInMillis) / (24L * 3600L * 1000L)).toInt().coerceAtLeast(0)
            UpcomingIslamicEvent(ev, targetYear, targetDayStart, diffDays)
        }.sortedBy { it.daysRemaining }
    }

    /**
     * Returns pair: (isCurrentlyRamadan, daysRemainingUntilRamadanOrCurrentDay)
     */
    fun getRamadanStatus(
        offsetDays: Int = 0,
        tz: java.util.TimeZone = PrayerTimeCalculator.ASIA_KOLKATA
    ): Pair<Boolean, Int> {
        val todayHijri = getHijriDate(Calendar.getInstance(tz), offsetDays)
        if (todayHijri.month == 9) {
            return true to todayHijri.day
        }
        val ramadanEvent = getUpcomingEvents(offsetDays, tz).firstOrNull { it.event.id == "ramadan_start" }
        return false to (ramadanEvent?.daysRemaining ?: 0)
    }
}
