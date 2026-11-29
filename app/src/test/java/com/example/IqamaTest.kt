package com.example

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.SettingsStore
import com.example.data.WomenMode
import com.example.data.model.AdhanSound
import com.example.data.model.CalculationSettings
import com.example.data.model.PrayerAlert
import com.example.data.model.PrayerType
import com.example.data.model.UserLocation
import com.example.notification.PrayerAlarmReceiver
import com.example.notification.PrayerAlarmScheduler
import com.example.notification.PrayerNotifications
import com.example.notification.PrayerPlanner
import com.example.notification.WomenModeAlarms
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class IqamaTest {
  private val app: Context = ApplicationProvider.getApplicationContext()
  private val location = UserLocation.DEFAULT
  private val settings = CalculationSettings(iqamaEnabled = true, adhanSound = AdhanSound.SILENT)
  private val receiver = PrayerAlarmReceiver()

  @Test fun olderSettingsDefaultToOffAndCustomDelaysSurviveToggling() {
    SettingsStore.saveSettings(app, CalculationSettings())
    assertFalse(SettingsStore.loadSettings(app).iqamaEnabled)
    assertEquals(20, SettingsStore.loadSettings(app).iqamaDelay(PrayerAlert.FAJR))
    val custom = settings.copy(iqamaDelays = mapOf(PrayerAlert.FRIDAY to 28, PrayerAlert.MAGHRIB to 0))
    SettingsStore.saveSettings(app, custom)
    val stored = SettingsStore.loadSettings(app)
    assertTrue(stored.iqamaEnabled)
    assertEquals(28, stored.iqamaDelay(PrayerAlert.FRIDAY))
    assertEquals(1, stored.iqamaDelay(PrayerAlert.MAGHRIB))
    SettingsStore.saveSettings(app, stored.copy(iqamaEnabled = false))
    assertEquals(28, SettingsStore.loadSettings(app).iqamaDelay(PrayerAlert.FRIDAY))
  }

  @Test fun fridayDelayIsIndependentAndCanBeScheduledAfterAdhan() {
    val custom = settings.copy(iqamaDelays = mapOf(PrayerAlert.FRIDAY to 28, PrayerAlert.DHUHR to 7))
    for ((day, minutes) in listOf(22 to 7L, 23 to 28L)) {
      val dhuhr = prayerOn(day, PrayerType.DHUHR)
      val actual = checkNotNull(PrayerPlanner.nextIqama(location, custom, dhuhr.timeMillis + 60_000))
      assertEquals(dhuhr, actual.prayer)
      assertEquals(dhuhr.timeMillis + minutes * 60_000, actual.triggerMillis)
    }
  }

  @Test fun noAlarmForDisabledPrayerSunriseOrAPlanThatOverlapsTheNextPrayer() {
    val fajr = prayerOn(23, PrayerType.FAJR)
    val disabled = settings.copy(notificationsEnabled = mapOf(PrayerType.FAJR to false))
    assertEquals(PrayerType.DHUHR, PrayerPlanner.nextIqama(location, disabled, fajr.timeMillis)?.prayer?.type)
    val isha = prayerOn(23, PrayerType.ISHA)
    val maghrib = prayerOn(23, PrayerType.MAGHRIB)
    assertTrue(isha.timeMillis - maghrib.timeMillis < 2 * 60 * 60_000L)
    val shortGap = settings.copy(ishaOffsetMinutes = -60, iqamaDelays = mapOf(PrayerAlert.MAGHRIB to 60))
    assertEquals(PrayerType.ISHA, PrayerPlanner.nextIqama(location, shortGap, maghrib.timeMillis)?.prayer?.type)
  }

  @Test fun alarmDeliversOnceAndRejectsAnOldDelayOrLateDelivery() {
    SettingsStore.saveSettings(app, settings)
    SettingsStore.setArabic(app, false)
    val maghrib = prayerOn(23, PrayerType.MAGHRIB)
    val at = maghrib.timeMillis + 5 * 60_000
    val intent = Intent(PrayerAlarmScheduler.ACTION_IQAMA)
      .putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TYPE, maghrib.type.name)
      .putExtra(PrayerAlarmScheduler.EXTRA_DATE_KEY, maghrib.dateKey)
      .putExtra(PrayerAlarmScheduler.EXTRA_TARGET_MILLIS, at)
    val manager = app.getSystemService(NotificationManager::class.java)
    SettingsStore.saveSettings(app, settings.copy(iqamaDelays = mapOf(PrayerAlert.MAGHRIB to 1)))
    receiver.handle(app, intent, at)
    assertTrue(SettingsStore.deliveredIqamas(app).isEmpty())
    SettingsStore.saveSettings(app, settings)
    receiver.handle(app, intent, at + PrayerPlanner.IQAMA_MAX_LATE_MS + 1)
    assertTrue(SettingsStore.deliveredIqamas(app).isEmpty())
    receiver.handle(app, intent, at)
    assertEquals(setOf(maghrib.key), SettingsStore.deliveredIqamas(app))
    val posted = shadowOf(manager).getNotification(PrayerNotifications.ADHAN_NOTIFICATION_ID)
    assertEquals("Iqama · Maghrib", posted.extras.getString(Notification.EXTRA_TITLE))
    manager.cancelAll()
    receiver.handle(app, intent, at + 1)
    assertNull(shadowOf(manager).getNotification(PrayerNotifications.ADHAN_NOTIFICATION_ID))
  }

  @Test fun rebootAndRestModeRebuildTheSingleIqamaSlot() {
    val now = System.currentTimeMillis()
    val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
    fun count() = alarms.scheduledAlarms.count {
      shadowOf(it.operation).savedIntent.action == PrayerAlarmScheduler.ACTION_IQAMA
    }
    receiver.handle(app, Intent(Intent.ACTION_BOOT_COMPLETED), now)
    assertEquals(0, count())
    SettingsStore.saveSettings(app, settings)
    repeat(2) { receiver.handle(app, Intent(Intent.ACTION_BOOT_COMPLETED), now) }
    assertEquals(1, count())
    WomenMode.setEnabled(app, true, now)
    WomenMode.start(app, now)
    receiver.handle(app, Intent(Intent.ACTION_TIMEZONE_CHANGED), now)
    assertEquals(0, count())
    val end = WomenMode.endMillis(app)
    receiver.handle(app, Intent(WomenModeAlarms.ACTION_END), end)
    assertEquals(1, count())
    SettingsStore.saveSettings(app, settings.copy(iqamaEnabled = false))
    PrayerAlarmScheduler.rescheduleAll(app, end)
    assertEquals(0, count())
  }

  private fun prayerOn(day: Int, type: PrayerType): PrayerPlanner.Occurrence {
    val noon = Calendar.getInstance(PrayerPlanner.zone(location)).apply {
      clear()
      set(2026, Calendar.OCTOBER, day, 12, 0, 0)
    }.timeInMillis
    return PrayerPlanner.occurrences(location, settings, noon, 0, 0).single { it.type == type }
  }
}
