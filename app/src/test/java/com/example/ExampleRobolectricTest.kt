package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.service.HijriCalendarService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("IBADAT ISLAM", appName)
  }

  @Test
  fun `hijri calendar service calculates month grid and upcoming events`() {
    val cal = Calendar.getInstance().apply { set(2026, Calendar.MARCH, 15, 12, 0, 0) }
    val hijriBase = HijriCalendarService.getHijriDate(cal, 0)
    val hijriPlusOne = HijriCalendarService.getHijriDate(cal, 1)
    assertTrue(hijriBase.year > 1400)
    assertTrue(hijriPlusOne.day != hijriBase.day || hijriPlusOne.month != hijriBase.month)

    val (leading, cells) = HijriCalendarService.getHijriMonthGrid(hijriBase.year, 9, 0)
    assertTrue(leading in 0..6)
    assertTrue(cells.size in 29..30)

    val events = HijriCalendarService.getUpcomingEvents(0)
    assertTrue(events.any { it.event.id == "eid_ul_fitr" })
    assertTrue(events.any { it.event.id == "eid_ul_adha" })
    assertTrue(events.any { it.event.id == "ashura" })
    assertTrue(events.any { it.event.id == "shab_e_barat" })
  }
}
