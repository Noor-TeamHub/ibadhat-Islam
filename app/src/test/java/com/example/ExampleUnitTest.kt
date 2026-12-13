package com.example

import com.example.service.AsrJuristicMethod
import com.example.service.CalculationMethod
import com.example.service.PrayerTimeCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ExampleUnitTest {

  @Test
  fun default_location_is_merta_city_rajasthan_india() {
    val defaultCity = PrayerTimeCalculator.findCityById("merta_city")
    assertEquals("Merta City", defaultCity.cityEnglish)
    assertEquals("Rajasthan", defaultCity.state)
    assertEquals("India", defaultCity.country)
    assertTrue(PrayerTimeCalculator.RAJASTHAN_AND_INDIA_CITIES.any { it.cityEnglish == "Jaipur" })
    assertTrue(PrayerTimeCalculator.RAJASTHAN_AND_INDIA_CITIES.any { it.cityEnglish == "Jodhpur" })
    assertTrue(PrayerTimeCalculator.RAJASTHAN_AND_INDIA_CITIES.any { it.cityEnglish == "Nagaur" })
    assertTrue(PrayerTimeCalculator.RAJASTHAN_AND_INDIA_CITIES.any { it.cityEnglish == "Ajmer" })
  }

  @Test
  fun prayer_times_for_rajasthan_are_astronomically_ordered_and_sensitive_to_juristic_method() {
    val merta = PrayerTimeCalculator.findCityById("merta_city")
    val cal = Calendar.getInstance().apply {
      set(2026, Calendar.MARCH, 20, 10, 0, 0)
    }

    val hanafi = PrayerTimeCalculator.calculateForDate(
      location = merta,
      calendar = cal,
      method = CalculationMethod.KARACHI,
      juristic = AsrJuristicMethod.HANAFI
    )
    val standard = PrayerTimeCalculator.calculateForDate(
      location = merta,
      calendar = cal,
      method = CalculationMethod.KARACHI,
      juristic = AsrJuristicMethod.STANDARD
    )

    val fajr = hanafi.getSlot("Fajr")!!.minutesFromMidnight
    val sunrise = hanafi.getSlot("Sunrise")!!.minutesFromMidnight
    val dhuhr = hanafi.getSlot("Dhuhr")!!.minutesFromMidnight
    val asrHanafi = hanafi.getSlot("Asr")!!.minutesFromMidnight
    val asrStandard = standard.getSlot("Asr")!!.minutesFromMidnight
    val maghrib = hanafi.getSlot("Maghrib")!!.minutesFromMidnight
    val isha = hanafi.getSlot("Isha")!!.minutesFromMidnight

    assertTrue(fajr < sunrise)
    assertTrue(sunrise < dhuhr)
    assertTrue(dhuhr < asrStandard)
    assertTrue(asrStandard < asrHanafi)
    assertTrue(asrHanafi < maghrib)
    assertTrue(maghrib < isha)
    assertTrue(hanafi.qiblaBearingDegrees in 260.0..275.0)
  }

  @Test
  fun language_options_support_english_hindi_and_urdu() {
    val en = com.example.data.AppStrings.forCode("en")
    val hi = com.example.data.AppStrings.forCode("hi")
    val ur = com.example.data.AppStrings.forCode("ur")

    assertEquals("en", en.langCode)
    assertEquals("hi", hi.langCode)
    assertEquals("ur", ur.langCode)
    assertEquals(false, en.isRtl)
    assertEquals(false, hi.isRtl)
    assertEquals(true, ur.isRtl)

    assertEquals("IBADAT ISLAM", en.appName)
    assertEquals("عبادة الإسلام", en.arabicBranding)
    assertEquals("Your Daily Islamic Companion", en.subtitle)
    assertEquals("IBADAT ISLAM – Namaz Time", en.notificationTitle)
    assertEquals("IBADAT ISLAM – Namaz Time", hi.notificationTitle)
    assertEquals("IBADAT ISLAM – Namaz Time", ur.notificationTitle)
  }

  @Test
  fun next_prayer_sequence_across_all_five_daily_windows_and_midnight() {
    val merta = PrayerTimeCalculator.findCityById("merta_city")
    val ist = PrayerTimeCalculator.ASIA_KOLKATA

    fun calAtIst(hour: Int, minute: Int, dayOffset: Int = 0): Calendar {
      return Calendar.getInstance(ist).apply {
        set(2026, Calendar.DECEMBER, 11, hour, minute, 30)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_MONTH, dayOffset)
      }
    }

    val daySlots = PrayerTimeCalculator.calculateForDate(merta, calAtIst(12, 0))
    val fajr = daySlots.getSlot("Fajr")!!
    val dhuhr = daySlots.getSlot("Dhuhr")!!
    val asr = daySlots.getSlot("Asr")!!
    val maghrib = daySlots.getSlot("Maghrib")!!
    val isha = daySlots.getSlot("Isha")!!

    fun calAfter(triggerMillis: Long, deltaMinutes: Int = 5): Calendar {
      return Calendar.getInstance(ist).apply {
        timeInMillis = triggerMillis + deltaMinutes * 60_000L
      }
    }

    // 0. Before Fajr -> today's Fajr
    val beforeFajr = PrayerTimeCalculator.calculateForDate(merta, calAtIst(0, 30))
    assertEquals("Fajr", beforeFajr.nextPrayerKey)
    assertEquals(fajr.triggerEpochMillis, beforeFajr.nextPrayerTriggerMillis)

    // 1. After Fajr -> Dhuhr
    val afterFajr = PrayerTimeCalculator.calculateForDate(merta, calAfter(fajr.triggerEpochMillis))
    assertEquals("Dhuhr", afterFajr.nextPrayerKey)
    assertEquals(dhuhr.triggerEpochMillis, afterFajr.nextPrayerTriggerMillis)

    // 2. After Dhuhr -> Asr
    val afterDhuhr = PrayerTimeCalculator.calculateForDate(merta, calAfter(dhuhr.triggerEpochMillis))
    assertEquals("Asr", afterDhuhr.nextPrayerKey)
    assertEquals(asr.triggerEpochMillis, afterDhuhr.nextPrayerTriggerMillis)

    // 3. After Asr -> Maghrib
    val afterAsr = PrayerTimeCalculator.calculateForDate(merta, calAfter(asr.triggerEpochMillis))
    assertEquals("Maghrib", afterAsr.nextPrayerKey)
    assertEquals(maghrib.triggerEpochMillis, afterAsr.nextPrayerTriggerMillis)

    // 4. After Maghrib -> Isha (never Fajr!)
    val afterMaghrib = PrayerTimeCalculator.calculateForDate(merta, calAfter(maghrib.triggerEpochMillis))
    assertEquals("Isha", afterMaghrib.nextPrayerKey)
    assertEquals(isha.triggerEpochMillis, afterMaghrib.nextPrayerTriggerMillis)

    // 5. After Isha -> Tomorrow's Fajr
    val afterIsha = PrayerTimeCalculator.calculateForDate(merta, calAfter(isha.triggerEpochMillis))
    assertEquals("Fajr", afterIsha.nextPrayerKey)
    assertTrue(afterIsha.nextPrayerTriggerMillis > isha.triggerEpochMillis)

    // 6. Midnight IST rollover continuity: 23:59 IST -> 00:01 IST next day targets the same Fajr timestamp
    val beforeMidnight = PrayerTimeCalculator.calculateForDate(merta, calAtIst(23, 59))
    val afterMidnight = PrayerTimeCalculator.calculateForDate(merta, calAtIst(0, 1, dayOffset = 1))
    assertEquals("Fajr", beforeMidnight.nextPrayerKey)
    assertEquals("Fajr", afterMidnight.nextPrayerKey)
    assertEquals(beforeMidnight.nextPrayerTriggerMillis, afterMidnight.nextPrayerTriggerMillis)
  }

  @Test
  fun next_prayer_during_rajasthan_maghrib_is_isha_even_when_caller_calendar_is_pst_or_utc() {
    val merta = PrayerTimeCalculator.findCityById("merta_city")
    val ist = PrayerTimeCalculator.ASIA_KOLKATA

    val dec11 = PrayerTimeCalculator.calculateForDate(
      merta,
      Calendar.getInstance(ist).apply { set(2026, Calendar.DECEMBER, 11, 12, 0, 0) }
    )
    val maghribMillis = dec11.getSlot("Maghrib")!!.triggerEpochMillis
    val ishaMillis = dec11.getSlot("Isha")!!.triggerEpochMillis
    val maghribActiveInstant = maghribMillis + 15 * 60_000L // 15 min after Maghrib in Rajasthan

    // Simulate caller passing a Calendar created in America/Los_Angeles (PST) or UTC at the same real instant
    val pstCalendar = Calendar.getInstance(java.util.TimeZone.getTimeZone("America/Los_Angeles")).apply {
      timeInMillis = maghribActiveInstant
    }
    val utcCalendar = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
      timeInMillis = maghribActiveInstant
    }

    val resultFromPst = PrayerTimeCalculator.calculateForDate(merta, pstCalendar)
    val resultFromUtc = PrayerTimeCalculator.calculateForDate(merta, utcCalendar)

    assertEquals("Isha", resultFromPst.nextPrayerKey)
    assertEquals(ishaMillis, resultFromPst.nextPrayerTriggerMillis)
    assertEquals("Isha", resultFromUtc.nextPrayerKey)
    assertEquals(ishaMillis, resultFromUtc.nextPrayerTriggerMillis)
  }

  @Test
  fun compass_unwrap_takes_shortest_path_across_north_boundary() {
    // 359 -> 1 should advance +2 degrees to 361 rather than spinning -358 degrees
    assertEquals(361f, com.example.service.CompassMath.unwrapShortestAngle(359f, 1f), 0.01f)
    // 1 -> 359 should step -2 degrees to -1 rather than spinning +358 degrees
    assertEquals(-1f, com.example.service.CompassMath.unwrapShortestAngle(1f, 359f), 0.01f)
    // Negative unwrapped angle crossing North again stays smooth
    assertEquals(-5f, com.example.service.CompassMath.unwrapShortestAngle(-1f, 355f), 0.01f)
    assertEquals(2f, com.example.service.CompassMath.unwrapShortestAngle(-1f, 2f), 0.01f)
  }

  @Test
  fun urdu_typography_enforces_rtl_text_direction_and_right_alignment() {
    val urType = com.example.ui.theme.appTypography(isUrdu = true)
    val styles = listOf(
      urType.headlineSmall,
      urType.titleLarge,
      urType.titleMedium,
      urType.bodyLarge,
      urType.bodyMedium,
      urType.bodySmall,
      urType.labelLarge,
      urType.labelSmall
    )
    styles.forEach { style ->
      assertEquals(androidx.compose.ui.text.style.TextAlign.Right, style.textAlign)
      assertEquals(androidx.compose.ui.text.style.TextDirection.Rtl, style.textDirection)
    }
  }
}
