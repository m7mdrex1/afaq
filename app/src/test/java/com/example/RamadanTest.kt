package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ramadan.Ramadan
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RamadanTest {
  private val ctx: Context = ApplicationProvider.getApplicationContext()

  @Test fun dayTimesAreOrdered() {
    Ramadan.setMode(ctx, "on")
    val d = Ramadan.day(ctx)
    assertTrue(d.active)
    assertTrue(d.imsak < d.fajr)
    assertTrue(d.fajr < d.maghrib && d.maghrib < d.isha)
    assertTrue("last third after isha-ish", d.lastThird > d.maghrib)
    assertTrue("last third before next fajr", d.lastThird < d.fajr + 24 * 3600_000L)
  }

  @Test fun nextEventExistsWhenOn() {
    Ramadan.setMode(ctx, "on")
    assertNotNull(Ramadan.nextEvent(ctx))
    Ramadan.setMode(ctx, "off")
    assertTrue(Ramadan.nextEvent(ctx) == null)
  }

  /** DST night (Europe/Berlin, last Sunday of March): last third must stay before the real next Fajr. */
  @Test fun dstNight() {
    val old = TimeZone.getDefault()
    try {
      TimeZone.setDefault(TimeZone.getTimeZone("Europe/Berlin"))
      Ramadan.setMode(ctx, "on")
      val cal = Calendar.getInstance().apply { set(2027, Calendar.MARCH, 27, 12, 0) }
      val d = Ramadan.day(ctx, cal)
      val next = Ramadan.day(ctx, (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) })
      assertTrue(d.lastThird > d.isha - 3600_000L && d.lastThird < next.fajr)
    } finally { TimeZone.setDefault(old) }
  }

  /** Rescheduling after midnight (daily resync / reboot) must keep tonight's Qiyam alarm. */
  @Test fun qiyamSurvivesMidnightResync() {
    Ramadan.setMode(ctx, "on")
    Ramadan.Event.entries.forEach { Ramadan.setEnabled(ctx, it, it == Ramadan.Event.QIYAM) }
    try {
      val yesterday = Calendar.getInstance().apply { set(2027, Calendar.FEBRUARY, 20, 12, 0) }
      val qiyam = Ramadan.day(ctx, yesterday).lastThird
      val afterMidnight = Calendar.getInstance().apply { set(2027, Calendar.FEBRUARY, 21, 0, 5) }.timeInMillis
      assertTrue(qiyam > afterMidnight)
      val ev = Ramadan.nextEvent(ctx, afterMidnight)
      assertNotNull(ev)
      org.junit.Assert.assertEquals(Ramadan.Event.QIYAM, ev!!.first)
      assertTrue(kotlin.math.abs(qiyam - ev.second) < 60_000L)
    } finally { Ramadan.Event.entries.forEach { Ramadan.setEnabled(ctx, it, true) } }
  }
}
