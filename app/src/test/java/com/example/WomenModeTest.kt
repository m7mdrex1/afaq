package com.example

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.PrayerTracking
import com.example.data.SettingsStore
import com.example.data.WomenMode
import com.example.data.model.CalculationSettings
import com.example.data.model.PrayerAlert
import com.example.data.model.PrayerType
import com.example.data.model.UserLocation
import com.example.notification.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WomenModeTest {
  private val ctx: Context = ApplicationProvider.getApplicationContext()
  private val am get() = ctx.getSystemService(AlarmManager::class.java)
  private val nm get() = ctx.getSystemService(NotificationManager::class.java)
  private val settings = CalculationSettings(adhanInSilentMode = setOf(PrayerAlert.FAJR))
  private var now = 0L
  private fun at(day: Int, hour: Int = 13) = Calendar.getInstance(TimeZone.getTimeZone("Asia/Baghdad")).apply {
    set(2026, Calendar.OCTOBER, day, hour, 0, 0); set(Calendar.MILLISECOND, 0)
  }.timeInMillis
  @Before fun fresh() {
    TimeZone.setDefault(TimeZone.getTimeZone("Asia/Baghdad"))
    ctx.getSharedPreferences(WomenMode.PREFS, Context.MODE_PRIVATE).edit().clear().commit()
    ctx.getSharedPreferences("nur_prayer_settings", Context.MODE_PRIVATE).edit().clear().commit()
    SettingsStore.saveLocation(ctx, UserLocation.DEFAULT)
    SettingsStore.saveSettings(ctx, settings)
    ShadowAlarmManager.setCanScheduleExactAlarms(true)
    now = System.currentTimeMillis()
    shadowOf(ctx as android.app.Application).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
    nm.cancelAll()
  }
  private fun start(days: Int = 3) {
    WomenMode.setEnabled(ctx, true, now)
    WomenMode.setDuration(ctx, days)
    WomenMode.start(ctx, now)
    PrayerAlarmScheduler.rescheduleAll(ctx, now)
  }
  private fun actions() = shadowOf(am).scheduledAlarms.map { shadowOf(it.operation).savedIntent.action }

  @Test fun `fresh installs and enabling the optional feature do not pause prayer alerts`() {
    assertFalse(WomenMode.enabled(ctx)); assertFalse(WomenMode.isActive(ctx))
    WomenMode.setEnabled(ctx, true)
    assertFalse(WomenMode.isActive(ctx))
    PrayerAlarmScheduler.rescheduleAll(ctx)
    assertTrue(PrayerAlarmScheduler.ACTION_ADHAN in actions())
    assertEquals(settings, SettingsStore.loadSettings(ctx))
  }
  @Test fun `chosen duration cancels adhan reminder retry and arms a single private end alarm`() {
    PrayerAlarmScheduler.rescheduleAll(ctx)
    val occurrences = PrayerPlanner.occurrences(UserLocation.DEFAULT, settings, at(25), 0, 1)
    PrayerAlarmScheduler.scheduleRetry(ctx, at(25) + 60_000, occurrences[0], occurrences[1])
    start()
    assertEquals(now + 3 * 86_400_000L, WomenMode.endMillis(ctx))
    assertTrue(WomenMode.isActive(ctx, WomenMode.endMillis(ctx) - 1))
    assertFalse(WomenMode.isActive(ctx, WomenMode.endMillis(ctx)))
    assertFalse(PrayerAlarmScheduler.ACTION_ADHAN in actions())
    assertFalse(PrayerAlarmScheduler.ACTION_REMINDER in actions())
    assertFalse(PrayerAlarmScheduler.ACTION_REMINDER_RETRY in actions())
    assertEquals(1, actions().count { it == WomenModeAlarms.ACTION_END })
    assertTrue(NotificationHealth.read(ctx).allGood)
    assertEquals(0L, SettingsStore.scheduledAdhanAt(ctx))
  }
  @Test fun `reboot rebuilds only the end timer and expiry restores original alert preferences`() {
    start(2)
    PrayerAlarmReceiver().handle(ctx, Intent(Intent.ACTION_BOOT_COMPLETED), now)
    assertFalse(PrayerAlarmScheduler.ACTION_ADHAN in actions())
    assertEquals(1, actions().count { it == WomenModeAlarms.ACTION_END })
    val expired = WomenMode.endMillis(ctx)
    PrayerAlarmReceiver().handle(ctx, Intent(WomenModeAlarms.ACTION_END), expired)
    assertFalse(WomenMode.isActive(ctx, expired))
    assertTrue(PrayerAlarmScheduler.ACTION_ADHAN in actions())
    assertFalse(WomenModeAlarms.ACTION_END in actions())
    assertEquals(settings, SettingsStore.loadSettings(ctx))
    assertTrue(SettingsStore.scheduledAdhanAt(ctx) > expired)
  }
  @Test fun `manual end and disabling resume notifications without deleting protected past days`() {
    start(7)
    val tomorrow = now + 86_400_000L
    WomenMode.setEnabled(ctx, false, tomorrow)
    PrayerAlarmScheduler.rescheduleAll(ctx)
    assertFalse(WomenMode.isActive(ctx)); assertFalse(WomenMode.enabled(ctx))
    assertTrue(PrayerAlarmScheduler.ACTION_ADHAN in actions())
    val today = PrayerTracking.currentPrayerDayKey(ctx, now)
    val next = PrayerTracking.currentPrayerDayKey(ctx, tomorrow)
    assertEquals(setOf(today, next), WomenMode.protectedDays(ctx, today, next, tomorrow))
  }
  @Test fun `pink checks are separate from performed prayers and survive ending the period`() = runBlocking {
    start()
    val day = PrayerTracking.currentPrayerDayKey(ctx)
    PrayerTracking.unmark(ctx, PrayerType.DHUHR, day)
    val before = PrayerTracking.countsBetween(ctx, day, day)
    assertTrue(PrayerTracking.toggle(ctx, PrayerType.DHUHR, day))
    assertEquals(setOf(PrayerType.DHUHR), WomenMode.excusedOn(ctx, day))
    assertFalse(PrayerType.DHUHR in PrayerTracking.completedOn(ctx, day))
    assertEquals(before, PrayerTracking.countsBetween(ctx, day, day))
    WomenMode.end(ctx)
    assertEquals(setOf(PrayerType.DHUHR), WomenMode.excusedOn(ctx, day))
    assertFalse(PrayerTracking.toggle(ctx, PrayerType.DHUHR, day))
    assertTrue(WomenMode.excusedOn(ctx, day).isEmpty())
    assertTrue(PrayerTracking.toggle(ctx, PrayerType.DHUHR, day))
    assertTrue(PrayerType.DHUHR in PrayerTracking.completedOn(ctx, day))
    PrayerTracking.unmark(ctx, PrayerType.DHUHR, day)
  }
  @Test fun `streak grows across protected days without inventing prayers and stops at a real missed day`() {
    val days = WomenMode.dateKeys("2026-10-20", "2026-10-26")
    val prayed = mapOf("2026-10-20" to 5, "2026-10-21" to 5, "2026-10-26" to 5)
    val protected = setOf("2026-10-22", "2026-10-23", "2026-10-24", "2026-10-25")
    assertEquals(7, WomenMode.streak(days, prayed, protected))
    assertEquals(4, WomenMode.streak(days, prayed, protected - "2026-10-22"))
    assertEquals(6, WomenMode.streak(days, prayed - "2026-10-26", protected))
  }
  @Test fun `background delivery and stale action buttons stay quiet while paused`() = runBlocking {
    start()
    assertFalse(AdhanPlaybackService.shouldPlay(ctx, Intent().putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TYPE, "FAJR")))
    assertFalse(AdhanPlaybackService.start(ctx, Intent(), null))
    PrayerNotifications.postFallback(ctx, Intent())
    PrayerReminderReceiver.showTestReminder(ctx)
    PrayerReminderReceiver().handle(ctx, PrayerReminderReceiver.ACTION_MARK,
      Intent().putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TYPE, "FAJR").putExtra(PrayerAlarmScheduler.EXTRA_DATE_KEY, "2026-10-25"), now + 1_000)
    com.example.ramadan.Ramadan.notify(ctx, com.example.ramadan.Ramadan.Event.SUHOOR)
    com.example.fasting.SunnahFast.notify(ctx, com.example.fasting.SunnahFast.Event.EVE, com.example.fasting.SunnahFast.Kind.MONDAY)
    assertTrue(shadowOf(nm).allNotifications.isEmpty())
    assertTrue(WomenMode.excusedOn(ctx, "2026-10-25").isEmpty())
  }
  @Test fun `future days never increase streak and selected duration is bounded`() {
    WomenMode.setDuration(ctx, 0); assertEquals(1, WomenMode.durationDays(ctx))
    WomenMode.setDuration(ctx, 99); assertEquals(30, WomenMode.durationDays(ctx))
    now = at(25)
    start(3)
    assertEquals(setOf("2026-10-25"), WomenMode.protectedDays(ctx, "2026-10-25", "2026-10-30", now + 1_000))
  }
  @Test fun `private settings and pink checks are outside all Android backup allowlists`() {
    for (resource in listOf(R.xml.backup_rules, R.xml.data_extraction_rules)) {
      val xml = ctx.resources.getXml(resource)
      var sharedPreferenceIncludes = 0
      while (xml.eventType != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
        if (xml.eventType == org.xmlpull.v1.XmlPullParser.START_TAG && xml.name == "include" && xml.getAttributeValue(null, "domain") == "sharedpref") {
          assertEquals("nur_prayer_settings.xml", xml.getAttributeValue(null, "path"))
          sharedPreferenceIncludes++
        }
        xml.next()
      }
      assertTrue(sharedPreferenceIncludes > 0)
      xml.close()
    }
  }
}
