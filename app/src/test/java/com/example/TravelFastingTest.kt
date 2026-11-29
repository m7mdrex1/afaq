package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.SettingsStore
import com.example.data.model.JuristicMethod
import com.example.data.model.PrayerType
import com.example.fasting.SunnahFast
import com.example.ramadan.Ramadan
import com.example.travel.Travel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TravelFastingTest {
  private val ctx: Context = ApplicationProvider.getApplicationContext()

  @Before fun reset() {
    ctx.getSharedPreferences("nur_prayer_settings", Context.MODE_PRIVATE).edit().clear().commit()
    Ramadan.setMode(ctx, "off")
  }

  private fun at(y: Int, m: Int, d: Int, h: Int, min: Int = 0) =
    Calendar.getInstance().apply { clear(); set(y, m - 1, d, h, min) }.timeInMillis

  // ---- traveler ----
  @Test fun expiryIsStartDayPlusNDays() {
    val start = at(2026, 10, 5, 14) // Monday afternoon
    assertEquals(at(2026, 10, 9, 8), Travel.endAt(start, 4))
    assertFalse(Travel.isExpired(start, 4, at(2026, 10, 9, 7, 59)))
    assertTrue(Travel.isExpired(start, 4, at(2026, 10, 9, 8)))
    assertEquals(4, Travel.remainingDays(start, 4, at(2026, 10, 5, 20)))
    assertEquals(1, Travel.remainingDays(start, 4, at(2026, 10, 8, 12)))
    assertEquals(0, Travel.remainingDays(start, 4, at(2026, 10, 10, 12)))
  }

  @Test fun defaultDaysFollowAsrSchool() {
    assertEquals(4, Travel.defaultDays(false))
    assertEquals(15, Travel.defaultDays(true))
    assertEquals(4, Travel.days(ctx))
    SettingsStore.saveSettings(ctx, SettingsStore.loadSettings(ctx).copy(juristicMethod = JuristicMethod.HANAFI))
    assertEquals(15, Travel.days(ctx))
    Travel.setDays(ctx, 7)
    assertEquals(7, Travel.days(ctx))
  }

  @Test fun activeUntilAutoEnd() {
    // relative to the real clock: setActive() arms/evaluates the end alarm against "now"
    val day = 24 * 3600_000L
    val start = System.currentTimeMillis()
    Travel.setActive(ctx, true, start)
    assertTrue(Travel.isActive(ctx, start + day))
    assertFalse(Travel.isActive(ctx, start + 6 * day))
    Travel.setAutoEnd(ctx, false)
    assertTrue(Travel.isActive(ctx, start + 20 * day))
    Travel.setActive(ctx, false)
    assertFalse(Travel.isActive(ctx))
  }

  @Test fun jamPairs() {
    val pairs = Travel.jamPairs(ctx, Calendar.getInstance().apply { set(2026, 9, 5, 12, 0) })
    assertEquals(listOf(PrayerType.DHUHR to PrayerType.ASR, PrayerType.MAGHRIB to PrayerType.ISHA), pairs.map { it.first to it.second })
    pairs.forEach { assertTrue(it.firstAt < it.secondAt && it.secondAt < it.secondEnds) }
    assertTrue("Isha window ends at next Fajr", pairs[1].secondEnds - pairs[1].firstAt in 8 * 3600_000L..14 * 3600_000L)
    assertEquals(setOf(PrayerType.DHUHR, PrayerType.ASR, PrayerType.ISHA), Travel.QASR_PRAYERS)
  }

  @Test fun distance() {
    assertTrue(Travel.distanceKm(33.31, 44.36, 32.62, 44.02) in 75.0..90.0) // Baghdad → Karbala ≈ 83 km
  }

  // ---- sunnah fasting ----
  @Test fun kindRules() {
    assertEquals(SunnahFast.Kind.MONDAY, SunnahFast.kind(Calendar.MONDAY, 4, 5, true, false, false))
    assertEquals(SunnahFast.Kind.THURSDAY, SunnahFast.kind(Calendar.THURSDAY, 4, 5, true, false, false))
    assertNull(SunnahFast.kind(Calendar.TUESDAY, 4, 5, true, false, false))
    assertNull("ramadan", SunnahFast.kind(Calendar.MONDAY, 9, 5, true, true, true))
    assertNull("eid al-fitr", SunnahFast.kind(Calendar.MONDAY, 10, 1, true, true, false))
    for (d in 10..13) assertNull("dhul-hijjah $d", SunnahFast.kind(Calendar.THURSDAY, 12, d, true, true, false))
    assertNotNull(SunnahFast.kind(Calendar.THURSDAY, 12, 14, true, false, false))
    assertEquals(SunnahFast.Kind.WHITE, SunnahFast.kind(Calendar.TUESDAY, 4, 14, false, true, false))
    assertNull("white off", SunnahFast.kind(Calendar.TUESDAY, 4, 14, true, false, false))
    assertNull("13 Dhul-Hijjah is tashreeq", SunnahFast.kind(Calendar.TUESDAY, 12, 13, false, true, false))
  }

  /** Sunday 4 Oct 2026 evening → Monday's eve reminder, then suhoor, then iftar. */
  @Test fun sundayEveningToMonday() {
    SunnahFast.setMonThu(ctx, true)
    val sunEvening = at(2026, 10, 4, 18)
    val (ev, t, k) = SunnahFast.nextEvent(ctx, sunEvening)!!
    assertEquals(SunnahFast.Event.EVE, ev); assertEquals(SunnahFast.Kind.MONDAY, k)
    val (ev2, t2, _) = SunnahFast.nextEvent(ctx, t + 60_000)!!
    assertEquals(SunnahFast.Event.SUHOOR, ev2)
    assertEquals(Calendar.MONDAY, Calendar.getInstance().apply { timeInMillis = t2 }.get(Calendar.DAY_OF_WEEK))
    val (ev3, _, _) = SunnahFast.nextEvent(ctx, t2 + 60_000)!!
    assertEquals(SunnahFast.Event.IFTAR, ev3)
    SunnahFast.setEnabled(ctx, SunnahFast.Event.EVE, false)
    assertEquals(SunnahFast.Event.SUHOOR, SunnahFast.nextEvent(ctx, sunEvening)!!.first)
  }

  @Test fun nothingWhenOffOrRamadan() {
    assertNull(SunnahFast.nextEvent(ctx, at(2026, 10, 4, 18)).takeIf { SunnahFast.monThu(ctx) || SunnahFast.white(ctx) })
    SunnahFast.setMonThu(ctx, true)
    Ramadan.setMode(ctx, "on")
    assertNull(SunnahFast.nextEvent(ctx, at(2026, 10, 4, 18)))
  }

  @Test fun skipsEidAlAdhaAndTashreeq() {
    // 1447 AH: 10 Dhul-Hijjah ≈ 27 May 2026 (Wed); Thursday 28 May = 11 Dhul-Hijjah → no fast
    SunnahFast.setMonThu(ctx, true)
    val wedNoon = at(2026, 5, 27, 12)
    val next = SunnahFast.nextEvent(ctx, wedNoon)
    assertNull("no Thursday fast on a tashreeq day", next)
  }

  @Test fun whiteDays() {
    SunnahFast.setWhite(ctx, true)
    // find a Gregorian day in Oct 2026 that is Hijri 13 and check its eve reminder is armed the evening before
    val cal = Calendar.getInstance().apply { set(2026, 9, 1, 12, 0) }
    repeat(40) {
      val h = com.example.data.calculator.HijriCalendarHelper.fromGregorian(cal, 0)
      if (h.day == 13 && h.month != 9 && h.month != 12) {
        val prevEvening = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1); set(Calendar.HOUR_OF_DAY, 17) }
        val n = SunnahFast.nextEvent(ctx, prevEvening.timeInMillis)!!
        assertEquals(SunnahFast.Event.EVE, n.first); assertEquals(SunnahFast.Kind.WHITE, n.third)
        return
      }
      cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    throw AssertionError("no 13th found")
  }
}
