package com.example

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.PrayerTracking
import com.example.data.SettingsStore
import com.example.data.database.PrayerDatabase
import com.example.data.model.CalculationSettings
import com.example.data.model.PrayerType
import com.example.data.model.UserLocation
import com.example.notification.PrayerPlanner
import com.example.widget.AfaqWidgetReceiver
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrayedMarksTest {
  private val ctx: Context = ApplicationProvider.getApplicationContext()
  private val tz = TimeZone.getTimeZone("Asia/Baghdad")
  private fun at(d: Int, h: Int, m: Int) = Calendar.getInstance(tz).apply { set(2026, Calendar.SEPTEMBER, d, h, m, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis

  @Before fun setUp() {
    TimeZone.setDefault(tz)
    SettingsStore.saveLocation(ctx, UserLocation.DEFAULT); SettingsStore.saveSettings(ctx, CalculationSettings())
  }
  @After fun clean() = runBlocking {
    val dao = PrayerDatabase.getDatabase(ctx).prayerLogDao()
    for (d in listOf("2026-09-23", "2026-09-24")) for (p in listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA", "JUMA")) dao.deleteLog(d, p)
  }

  @Test fun `prayer day resets at Fajr, not at midnight`() {
    assertEquals("2026-09-23", PrayerTracking.currentPrayerDayKey(ctx, at(24, 1, 30)))  // 1:30 am → still yesterday
    assertEquals("2026-09-23", PrayerTracking.currentPrayerDayKey(ctx, at(24, 4, 0)))   // before Fajr (4:28)
    assertEquals("2026-09-24", PrayerTracking.currentPrayerDayKey(ctx, at(24, 4, 40)))  // after Fajr → new day
    assertEquals("2026-09-24", PrayerTracking.currentPrayerDayKey(ctx, at(24, 23, 50)))
  }

  @Test fun `toggle marks and unmarks, Friday dhuhr is shared with the Jumuah card`() = runBlocking {
    assertTrue(PrayerTracking.toggle(ctx, PrayerType.ASR, "2026-09-24"))
    assertEquals(setOf(PrayerType.ASR), PrayerTracking.completedOn(ctx, "2026-09-24"))
    assertFalse(PrayerTracking.toggle(ctx, PrayerType.ASR, "2026-09-24"))
    assertTrue(PrayerTracking.completedOn(ctx, "2026-09-24").isEmpty())
    // 2026-09-25 is a Friday: Dhuhr is stored as JUMA but reads back as Dhuhr
    PrayerTracking.markCompleted(ctx, PrayerType.DHUHR, "2026-09-25")
    assertEquals("JUMA", PrayerDatabase.getDatabase(ctx).prayerLogDao().getLogsForDateOnce("2026-09-25").single().prayerName)
    assertEquals(setOf(PrayerType.DHUHR), PrayerTracking.completedOn(ctx, "2026-09-25"))
    PrayerTracking.unmark(ctx, PrayerType.DHUHR, "2026-09-25")
  }

  @Test fun `widget tap marks a past prayer but ignores a future one`() = runBlocking {
    val r = AfaqWidgetReceiver()
    fun tap(type: PrayerType, date: String, atMillis: Long) = r.onReceive(ctx, Intent(AfaqWidgetReceiver.ACTION_TOGGLE)
      .putExtra("type", type.name).putExtra("date", date).putExtra("at", atMillis))
    tap(PrayerType.FAJR, "2026-09-23", at(23, 4, 28))              // past → marked
    tap(PrayerType.ISHA, "2026-09-23", System.currentTimeMillis() + 3_600_000) // future → ignored
    org.robolectric.shadows.ShadowLooper.idleMainLooper()
    Thread.sleep(500)
    val done = PrayerTracking.completedOn(ctx, "2026-09-23")
    assertTrue(PrayerType.FAJR in done)
    assertFalse(PrayerType.ISHA in done)
  }
}
