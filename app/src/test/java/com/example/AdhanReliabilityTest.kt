package com.example

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.PrayerTracking
import com.example.data.SettingsStore
import com.example.data.database.PrayerDatabase
import com.example.data.model.AdhanSound
import com.example.data.model.CalculationMethod
import com.example.data.model.CalculationSettings
import com.example.data.model.PrayerType
import com.example.data.model.UserLocation
import com.example.notification.AdhanPlaybackService
import com.example.notification.NotificationHealth
import com.example.notification.PrayerAlarmReceiver
import com.example.notification.PrayerAlarmScheduler
import com.example.notification.PrayerNotifications
import com.example.notification.PrayerPlanner
import com.example.notification.PrayerReminderReceiver
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
class AdhanReliabilityTest {
  private val ctx: Context = ApplicationProvider.getApplicationContext()
  private val nm get() = ctx.getSystemService(NotificationManager::class.java)
  private val am get() = ctx.getSystemService(AlarmManager::class.java)
  private val baghdad = UserLocation.DEFAULT
  private val settings = CalculationSettings()

  /** Thursday 2026-09-24, 13:00 Baghdad — a normal (non-Friday) day. */
  private val thursday1300: Long = Calendar.getInstance(TimeZone.getTimeZone("Asia/Baghdad")).apply {
    set(2026, Calendar.SEPTEMBER, 24, 13, 0, 0); set(Calendar.MILLISECOND, 0)
  }.timeInMillis

  @Before fun setUp() {
    TimeZone.setDefault(TimeZone.getTimeZone("Asia/Baghdad"))
    ShadowAlarmManager.setCanScheduleExactAlarms(true)
    SettingsStore.saveLocation(ctx, baghdad)
    SettingsStore.saveSettings(ctx, settings)
  }

  @After fun tearDown() = runBlocking {
    val dao = PrayerDatabase.getDatabase(ctx).prayerLogDao()
    for (d in listOf("2026-09-23", "2026-09-24", "2026-09-25", "2026-09-26"))
      for (p in listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA", "JUMA")) dao.deleteLog(d, p)
  }

  private fun occ(now: Long = thursday1300) = PrayerPlanner.occurrences(baghdad, settings, now, -1, 2)
  private fun find(type: PrayerType, date: String) = occ().first { it.type == type && it.dateKey == date }

  private fun reminderIntent(action: String, prev: PrayerPlanner.Occurrence, next: PrayerPlanner.Occurrence) =
    Intent(action).apply {
      putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TYPE, prev.type.name)
      putExtra(PrayerAlarmScheduler.EXTRA_DATE_KEY, prev.dateKey)
      putExtra(PrayerAlarmScheduler.EXTRA_TARGET_MILLIS, prev.timeMillis)
      putExtra(PrayerAlarmScheduler.EXTRA_NEXT_TYPE, next.type.name)
      putExtra(PrayerAlarmScheduler.EXTRA_NEXT_DATE_KEY, next.dateKey)
      putExtra(PrayerAlarmScheduler.EXTRA_NEXT_MILLIS, next.timeMillis)
    }

  private fun postedReminder() = shadowOf(nm).getNotification(PrayerNotifications.REMINDER_NOTIFICATION_ID)

  /** Fires the YES / NO button of the currently shown reminder. */
  private fun pressAction(index: Int, now: Long) = runBlocking {
    val n = postedReminder() ?: error("no reminder shown")
    val pi = n.actions[index].actionIntent
    val intent = shadowOf(pi).savedIntent
    PrayerReminderReceiver().handle(ctx, intent.action!!, intent, now)
  }

  private fun retryAlarms() = shadowOf(am).scheduledAlarms.filter {
    shadowOf(it.operation).savedIntent.action == PrayerAlarmScheduler.ACTION_REMINDER_RETRY
  }

  // ------------------------------------------------------------------------------------ planner

  @Test fun `retry only when strictly before next prayer`() {
    val asr = 15 * 3600_000L + 30 * 60_000L
    val at1520 = asr - 10 * 60_000L
    assertEquals(asr - 5 * 60_000L, PrayerPlanner.retryTimeOrNull(at1520, asr))      // 15:20 NO → 15:25
    assertNull(PrayerPlanner.retryTimeOrNull(asr - 5 * 60_000L, asr))                 // 15:25 NO → none (15:30 = Asr)
    assertNull(PrayerPlanner.retryTimeOrNull(asr - 1, asr))
  }

  @Test fun `reminder is 10 min before next prayer and asks about the previous one`() {
    val plan = PrayerPlanner.nextReminder(baghdad, settings, thursday1300)!!
    assertEquals(PrayerType.DHUHR, plan.previous.type)
    assertEquals(PrayerType.ASR, plan.next.type)
    assertEquals(plan.next.timeMillis - 10 * 60_000L, plan.triggerMillis)
  }

  @Test fun `isha question is asked before next fajr and keeps isha's own date`() {
    val isha = find(PrayerType.ISHA, "2026-09-24")
    val plan = PrayerPlanner.nextReminder(baghdad, settings, isha.timeMillis + 60_000)!!
    assertEquals(PrayerType.ISHA, plan.previous.type)
    assertEquals("2026-09-24", plan.previous.dateKey)
    assertEquals(PrayerType.FAJR, plan.next.type)
    assertEquals("2026-09-25", plan.next.dateKey)
  }

  @Test fun `next adhan skips prayers whose notification is disabled`() {
    val s = settings.copy(notificationsEnabled = PrayerType.entries.associateWith { it != PrayerType.ASR })
    assertEquals(PrayerType.MAGHRIB, PrayerPlanner.nextAdhan(baghdad, s, thursday1300)!!.type)
  }

  @Test fun `prayer times follow the date - new day gives new timestamps`() {
    // Autumn: Maghrib gets ~1-2 min earlier each day
    val a = find(PrayerType.MAGHRIB, "2026-09-24"); val b = find(PrayerType.MAGHRIB, "2026-09-26")
    assertTrue(b.timeMillis - a.timeMillis < 48 * 3600_000L)
    assertTrue(b.timeMillis - a.timeMillis > 47 * 3600_000L)
  }

  @Test fun `friday dhuhr is tracked as JUMA to stay in sync with the jumuah card`() {
    assertEquals("JUMA", PrayerTracking.historyName(PrayerType.DHUHR, "2026-09-25"))
    assertEquals("DHUHR", PrayerTracking.historyName(PrayerType.DHUHR, "2026-09-24"))
    assertEquals("ASR", PrayerTracking.historyName(PrayerType.ASR, "2026-09-25"))
  }

  // ---------------------------------------------------------------------------------- scheduler

  @Test fun `rescheduling many times never duplicates alarms`() {
    repeat(5) { PrayerAlarmScheduler.rescheduleAll(ctx, thursday1300) }
    val actions = shadowOf(am).scheduledAlarms.map { shadowOf(it.operation).savedIntent.action }
    assertEquals(1, actions.count { it == PrayerAlarmScheduler.ACTION_ADHAN })
    assertEquals(1, actions.count { it == PrayerAlarmScheduler.ACTION_REMINDER })
    assertEquals(1, actions.count { it == PrayerAlarmScheduler.ACTION_RESYNC })
  }

  @Test
  @Config(sdk = [24, 28, 33, 36])
  fun `adhan is scheduled at the calculated time without claiming the next system alarm`() {
    PrayerAlarmScheduler.rescheduleAll(ctx, thursday1300)
    val adhan = shadowOf(am).scheduledAlarms.first { shadowOf(it.operation).savedIntent.action == PrayerAlarmScheduler.ACTION_ADHAN }
    assertNull(adhan.alarmClockInfo)
    assertNull(am.nextAlarmClock)
    assertEquals(find(PrayerType.ASR, "2026-09-24").timeMillis, adhan.triggerAtMs)
  }

  @Test fun `timing priority uses the clock and disabling it removes the clock without removing alerts`() {
    SettingsStore.saveSettings(ctx, settings.copy(iqamaEnabled = true, prioritizeAlarmTiming = true))
    PrayerAlarmScheduler.rescheduleAll(ctx, thursday1300)
    assertNotNull(am.nextAlarmClock)
    assertTrue(SettingsStore.loadSettings(ctx).prioritizeAlarmTiming)
    SettingsStore.saveSettings(ctx, settings.copy(iqamaEnabled = true))
    PrayerAlarmScheduler.rescheduleAll(ctx, thursday1300)
    val byAction = shadowOf(am).scheduledAlarms.associateBy { shadowOf(it.operation).savedIntent.action }
    assertNull(am.nextAlarmClock)
    assertNotNull(byAction[PrayerAlarmScheduler.ACTION_ADHAN])
    assertNotNull(byAction[PrayerAlarmScheduler.ACTION_IQAMA])
    assertEquals(AlarmManager.RTC, byAction[PrayerAlarmScheduler.ACTION_RESYNC]?.type)
  }

  @Test fun `rearming a reminder leaves the imminent adhan and fasting alarms alone`() {
    com.example.ramadan.Ramadan.setMode(ctx, "on")
    PrayerAlarmScheduler.rescheduleAll(ctx, thursday1300)
    val scheduled = shadowOf(am).scheduledAlarms.associateBy { shadowOf(it.operation).savedIntent.action }
    val at = checkNotNull(scheduled[PrayerAlarmScheduler.ACTION_ADHAN]).triggerAtMs
    PrayerAlarmScheduler.scheduleFollowing(ctx, PrayerAlarmScheduler.ACTION_REMINDER, at)
    val updated = shadowOf(am).scheduledAlarms.associateBy { shadowOf(it.operation).savedIntent.action }
    assertEquals(at, updated[PrayerAlarmScheduler.ACTION_ADHAN]?.triggerAtMs)
    assertNotNull(scheduled[com.example.ramadan.Ramadan.ACTION])
    assertEquals(scheduled[com.example.ramadan.Ramadan.ACTION]?.triggerAtMs, updated[com.example.ramadan.Ramadan.ACTION]?.triggerAtMs)
    assertNull(updated[com.example.ramadan.Ramadan.ACTION]?.alarmClockInfo)
  }
  @Test fun `exact alarms denied - no crash, inexact fallback, status reports it`() {
    ShadowAlarmManager.setCanScheduleExactAlarms(false)
    PrayerAlarmScheduler.rescheduleAll(ctx)
    val adhan = shadowOf(am).scheduledAlarms.first { shadowOf(it.operation).savedIntent.action == PrayerAlarmScheduler.ACTION_ADHAN }
    assertNull(adhan.alarmClockInfo)
    assertFalse(NotificationHealth.read(ctx).exactAlarmsEnabled)
  }

  @Test fun `settings change moves the adhan alarm`() {
    PrayerAlarmScheduler.rescheduleAll(ctx, thursday1300)
    SettingsStore.saveSettings(ctx, settings.copy(asrOffsetMinutes = 7))
    PrayerAlarmScheduler.rescheduleAll(ctx, thursday1300)
    val alarms = shadowOf(am).scheduledAlarms.filter { shadowOf(it.operation).savedIntent.action == PrayerAlarmScheduler.ACTION_ADHAN }
    assertEquals(1, alarms.size)
    assertEquals(find(PrayerType.ASR, "2026-09-24").timeMillis + 7 * 60_000L, alarms[0].triggerAtMs)
  }

  @Test fun `all prayers disabled means no adhan alarm`() {
    SettingsStore.saveSettings(ctx, settings.copy(notificationsEnabled = PrayerType.entries.associateWith { false }))
    PrayerAlarmScheduler.rescheduleAll(ctx)
    assertFalse(PrayerAlarmScheduler.isAdhanScheduled(ctx))
  }

  @Test fun `settings and city survive restart`() {
    val basra = UserLocation.PRESET_CITIES.first { it.cityName == "Basra" }
    val s = settings.copy(method = CalculationMethod.MWL, adhanSound = AdhanSound.SILENT, ishaOffsetMinutes = 3)
    SettingsStore.saveSettings(ctx, s); SettingsStore.saveLocation(ctx, basra)
    assertEquals(s, SettingsStore.loadSettings(ctx))
    assertEquals(basra, SettingsStore.loadLocation(ctx))
  }

  // ---------------------------------------------------------------------------- system events

  @Test fun `reboot and timezone change re-arm without sounding adhan`() {
    for (a in listOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_TIME_CHANGED)) {
      PrayerAlarmReceiver().onReceive(ctx, Intent(a))
    }
    assertTrue(shadowOf(nm).allNotifications.isEmpty())
    assertNull(shadowOf(ctx as Application).nextStartedService)
    assertTrue(PrayerAlarmScheduler.isAdhanScheduled(ctx))
  }

  // ------------------------------------------------------------------------------------- adhan

  private fun adhanIntent(target: Long, type: PrayerType, date: String) = Intent(PrayerAlarmScheduler.ACTION_ADHAN)
    .putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TYPE, type.name)
    .putExtra(PrayerAlarmScheduler.EXTRA_DATE_KEY, date)
    .putExtra(PrayerAlarmScheduler.EXTRA_TARGET_MILLIS, target)

  @Test fun `valid adhan starts foreground playback only for the adhan`() {
    val asr = find(PrayerType.ASR, "2026-09-24")
    PrayerAlarmReceiver().handle(ctx, adhanIntent(asr.timeMillis, asr.type, asr.dateKey), asr.timeMillis + 2_000)
    val started = shadowOf(ctx as Application).nextStartedService
    assertEquals(AdhanPlaybackService.ACTION_PLAY, started?.action)
    // chain continues with the next prayer (Maghrib)
    val adhan = shadowOf(am).scheduledAlarms.first { shadowOf(it.operation).savedIntent.action == PrayerAlarmScheduler.ACTION_ADHAN }
    assertEquals(find(PrayerType.MAGHRIB, "2026-09-24").timeMillis, adhan.triggerAtMs)
  }

  @Test fun `vibrate-only setting posts notification without starting audio service`() {
    SettingsStore.saveSettings(ctx, settings.copy(adhanSound = AdhanSound.SILENT))
    val asr = find(PrayerType.ASR, "2026-09-24")
    PrayerAlarmReceiver().handle(ctx, adhanIntent(asr.timeMillis, asr.type, asr.dateKey), asr.timeMillis + 2_000)
    assertNull(shadowOf(ctx as Application).nextStartedService)
    assertNotNull(shadowOf(nm).getNotification(PrayerNotifications.ADHAN_NOTIFICATION_ID))
  }

  @Test fun `adhan closes an open previous-prayer question`() = runBlocking {
    val dhuhr = find(PrayerType.DHUHR, "2026-09-24"); val asr = find(PrayerType.ASR, "2026-09-24")
    PrayerReminderReceiver().handle(ctx, PrayerAlarmScheduler.ACTION_REMINDER,
      reminderIntent(PrayerAlarmScheduler.ACTION_REMINDER, dhuhr, asr), asr.timeMillis - 10 * 60_000L)
    PrayerAlarmReceiver().handle(ctx, adhanIntent(asr.timeMillis, asr.type, asr.dateKey), asr.timeMillis + 1_000)
    assertNull(postedReminder())
  }

  @Test fun `obsolete adhan alarms are dropped`() {
    val asr = find(PrayerType.ASR, "2026-09-24")
    // delivered 3 hours late (phone was off)
    PrayerAlarmReceiver().handle(ctx, adhanIntent(asr.timeMillis, asr.type, asr.dateKey), asr.timeMillis + 3 * 3600_000L)
    // time no longer matches the calculated prayer (settings changed after scheduling)
    PrayerAlarmReceiver().handle(ctx, adhanIntent(asr.timeMillis + 40 * 60_000L, asr.type, asr.dateKey), asr.timeMillis + 40 * 60_000L)
    // prayer disabled after scheduling
    SettingsStore.saveSettings(ctx, settings.copy(notificationsEnabled = PrayerType.entries.associateWith { it != PrayerType.ASR }))
    PrayerAlarmReceiver().handle(ctx, adhanIntent(asr.timeMillis, asr.type, asr.dateKey), asr.timeMillis + 1_000)
    assertTrue(shadowOf(nm).allNotifications.isEmpty())
    assertNull(shadowOf(ctx as Application).nextStartedService)
  }

  // ---------------------------------------------------------------------------------- reminders

  @Test fun `reminder asks about previous prayer with yes and no actions`() {
    SettingsStore.setArabic(ctx, true) // app language follows the phone by default; test the Arabic text
    val dhuhr = find(PrayerType.DHUHR, "2026-09-24"); val asr = find(PrayerType.ASR, "2026-09-24")
    runBlocking {
      PrayerReminderReceiver().handle(ctx, PrayerAlarmScheduler.ACTION_REMINDER,
        reminderIntent(PrayerAlarmScheduler.ACTION_REMINDER, dhuhr, asr), asr.timeMillis - 10 * 60_000L)
    }
    val n = postedReminder()!!
    assertEquals(2, n.actions.size)
    assertTrue(n.extras.getString("android.title")!!.contains("الظهر"))
  }

  @Test fun `YES marks prayer completed once, cancels retry, keeps next adhan`() = runBlocking {
    val dhuhr = find(PrayerType.DHUHR, "2026-09-24"); val asr = find(PrayerType.ASR, "2026-09-24")
    val t = asr.timeMillis - 10 * 60_000L
    PrayerAlarmScheduler.rescheduleAll(ctx, t - 1000)
    PrayerAlarmScheduler.scheduleRetry(ctx, t + 5 * 60_000L, dhuhr, asr)
    PrayerReminderReceiver().handle(ctx, PrayerAlarmScheduler.ACTION_REMINDER,
      reminderIntent(PrayerAlarmScheduler.ACTION_REMINDER, dhuhr, asr), t)
    val n = postedReminder()!!
    pressAction(0, t + 1000)
    // double tap on the same (stale) button
    val intent = shadowOf(n.actions[0].actionIntent).savedIntent
    PrayerReminderReceiver().handle(ctx, intent.action!!, intent, t + 2000)

    assertTrue(PrayerTracking.isCompleted(ctx, PrayerType.DHUHR, "2026-09-24"))
    assertEquals(1, PrayerDatabase.getDatabase(ctx).prayerLogDao().let { dao ->
      listOfNotNull(dao.getLog("2026-09-24", "DHUHR")).size
    })
    assertTrue(retryAlarms().isEmpty())
    assertNull(shadowOf(nm).getNotification(PrayerNotifications.REMINDER_NOTIFICATION_ID))
    val adhan = shadowOf(am).scheduledAlarms.first { shadowOf(it.operation).savedIntent.action == PrayerAlarmScheduler.ACTION_ADHAN }
    assertEquals(asr.timeMillis, adhan.triggerAtMs)
  }

  @Test fun `NO at 10 min schedules one retry 5 min later, NO at 5 min schedules none`() = runBlocking {
    val dhuhr = find(PrayerType.DHUHR, "2026-09-24"); val asr = find(PrayerType.ASR, "2026-09-24")
    val t = asr.timeMillis - 10 * 60_000L
    PrayerReminderReceiver().handle(ctx, PrayerAlarmScheduler.ACTION_REMINDER,
      reminderIntent(PrayerAlarmScheduler.ACTION_REMINDER, dhuhr, asr), t)
    pressAction(1, t)
    assertEquals(listOf(t + 5 * 60_000L), retryAlarms().map { it.triggerAtMs })
    assertFalse(PrayerTracking.isCompleted(ctx, PrayerType.DHUHR, "2026-09-24"))

    // the retry fires at 15:25 → shown again → NO again → 15:30 is not < Asr → no new retry
    val retry = retryAlarms().single()
    shadowOf(am).fireAlarm(retry) // consume
    val ri = shadowOf(retry.operation).savedIntent
    PrayerReminderReceiver().handle(ctx, ri.action!!, ri, t + 5 * 60_000L)
    assertNotNull(postedReminder())
    pressAction(1, t + 5 * 60_000L)
    assertTrue(retryAlarms().isEmpty())
  }

  @Test fun `retry is suppressed when prayer was completed manually meanwhile`() = runBlocking {
    val dhuhr = find(PrayerType.DHUHR, "2026-09-24"); val asr = find(PrayerType.ASR, "2026-09-24")
    PrayerTracking.markCompleted(ctx, PrayerType.DHUHR, "2026-09-24")
    PrayerReminderReceiver().handle(ctx, PrayerAlarmScheduler.ACTION_REMINDER_RETRY,
      reminderIntent(PrayerAlarmScheduler.ACTION_REMINDER_RETRY, dhuhr, asr), asr.timeMillis - 5 * 60_000L)
    assertNull(postedReminder())
  }

  @Test fun `retry firing after next prayer started is obsolete`() = runBlocking {
    val dhuhr = find(PrayerType.DHUHR, "2026-09-24"); val asr = find(PrayerType.ASR, "2026-09-24")
    PrayerReminderReceiver().handle(ctx, PrayerAlarmScheduler.ACTION_REMINDER_RETRY,
      reminderIntent(PrayerAlarmScheduler.ACTION_REMINDER_RETRY, dhuhr, asr), asr.timeMillis + 60_000L)
    assertNull(postedReminder())
  }

  @Test fun `stale button marks the exact prayer and date it was about`() = runBlocking {
    val isha = find(PrayerType.ISHA, "2026-09-24"); val fajr = find(PrayerType.FAJR, "2026-09-25")
    val t = fajr.timeMillis - 10 * 60_000L
    PrayerReminderReceiver().handle(ctx, PrayerAlarmScheduler.ACTION_REMINDER,
      reminderIntent(PrayerAlarmScheduler.ACTION_REMINDER, isha, fajr), t)
    pressAction(0, fajr.timeMillis + 3 * 3600_000L) // pressed hours later, next day
    assertTrue(PrayerTracking.isCompleted(ctx, PrayerType.ISHA, "2026-09-24"))
    assertFalse(PrayerTracking.isCompleted(ctx, PrayerType.ISHA, "2026-09-25"))
    assertFalse(PrayerTracking.isCompleted(ctx, PrayerType.FAJR, "2026-09-25"))
  }

  @Test fun `reminder disabled in settings is never shown`() = runBlocking {
    SettingsStore.saveSettings(ctx, settings.copy(preAdhanReminderEnabled = false))
    val dhuhr = find(PrayerType.DHUHR, "2026-09-24"); val asr = find(PrayerType.ASR, "2026-09-24")
    PrayerReminderReceiver().handle(ctx, PrayerAlarmScheduler.ACTION_REMINDER,
      reminderIntent(PrayerAlarmScheduler.ACTION_REMINDER, dhuhr, asr), asr.timeMillis - 10 * 60_000L)
    assertNull(postedReminder())
    assertNull(PrayerPlanner.nextReminder(baghdad, SettingsStore.loadSettings(ctx), thursday1300))
  }

  // ------------------------------------------------------------------------------ adhan service

  @Test fun `adhan service is foreground only while playing, then stops and keeps notification`() {
    org.robolectric.shadows.ShadowMediaPlayer.setMediaInfoProvider {
      org.robolectric.shadows.ShadowMediaPlayer.MediaInfo(3_000, 0)
    }
    val asr = find(PrayerType.ASR, "2026-09-24")
    val start = Intent(ctx, AdhanPlaybackService::class.java)
      .setAction(AdhanPlaybackService.ACTION_PLAY)
      .putExtras(adhanIntent(asr.timeMillis, asr.type, asr.dateKey))
    val controller = org.robolectric.Robolectric.buildService(AdhanPlaybackService::class.java, start).create()
    controller.startCommand(0, 1)
    val service = controller.get()
    val shadow = shadowOf(service)
    assertNotNull("must call startForeground", shadow.lastForegroundNotification)
    assertEquals(PrayerNotifications.ADHAN_NOTIFICATION_ID, shadow.lastForegroundNotificationId)
    assertEquals(2, shadow.lastForegroundNotification.actions.size) // Prayed ✓ + Stop
    assertFalse(shadow.isStoppedBySelf)

    // Adhan finishes → service leaves foreground and stops itself.
    org.robolectric.shadows.ShadowLooper.idleMainLooper(4, java.util.concurrent.TimeUnit.SECONDS)
    assertTrue(shadow.isStoppedBySelf)
    assertTrue(shadow.isForegroundStopped)
    val left = shadowOf(nm).getNotification(PrayerNotifications.ADHAN_NOTIFICATION_ID)
    assertNotNull("prayer notification stays in the shade", left)
    assertEquals("only 'Prayed ✓' remains after the Adhan ends", 1, left.actions?.size ?: 0)
  }

  @Test fun `stop action ends playback immediately`() {
    val asr = find(PrayerType.ASR, "2026-09-24")
    org.robolectric.shadows.ShadowMediaPlayer.setMediaInfoProvider {
      org.robolectric.shadows.ShadowMediaPlayer.MediaInfo(180_000, 0)
    }
    val controller = org.robolectric.Robolectric.buildService(AdhanPlaybackService::class.java,
      Intent(ctx, AdhanPlaybackService::class.java).setAction(AdhanPlaybackService.ACTION_PLAY)
        .putExtras(adhanIntent(asr.timeMillis, asr.type, asr.dateKey))).create()
    controller.startCommand(0, 1)
    controller.withIntent(Intent(ctx, AdhanPlaybackService::class.java).setAction(AdhanPlaybackService.ACTION_STOP))
      .startCommand(0, 2)
    assertTrue(shadowOf(controller.get()).isStoppedBySelf)
  }
}
