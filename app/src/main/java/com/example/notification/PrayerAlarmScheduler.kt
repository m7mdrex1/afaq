package com.example.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.example.MainActivity
import com.example.data.SettingsStore
import com.example.data.model.CalculationSettings
import com.example.data.model.UserLocation

/**
 * Native AlarmManager scheduling. At any moment at most these alarms exist for the app:
 *
 *  - ADHAN    (slot 1101): the next enabled prayer time.
 *  - IQAMA    (slot 1105): the next optional alert after a prayer's Adhan.
 *  - REMINDER (slot 1102): "did you pray X?" 10 min before the following prayer.
 *  - RETRY    (slot 1103): one 5-minute follow-up after the user pressed NO.
 *  - RESYNC   (slot 1104): inexact daily safety resync shortly after local midnight.
 *
 * Every slot uses a fixed request code + action, so re-scheduling REPLACES the previous alarm
 * (FLAG_UPDATE_CURRENT) — there can never be duplicate alarms. Each alarm chains the next one
 * when it fires; reboot/time/timezone/update/settings changes call [rescheduleAll].
 * Nothing runs between alarms: no services, loops, polling or WorkManager.
 */
object PrayerAlarmScheduler {

  const val ACTION_ADHAN = "com.example.action.ADHAN"
  const val ACTION_IQAMA = "com.example.action.IQAMA"
  const val ACTION_REMINDER = "com.example.action.PRAYER_REMINDER"
  const val ACTION_REMINDER_RETRY = "com.example.action.PRAYER_REMINDER_RETRY"
  const val ACTION_RESYNC = "com.example.action.SCHEDULE_RESYNC"

  const val EXTRA_PRAYER_TYPE = "extra_prayer_type"
  const val EXTRA_DATE_KEY = "extra_date_key"
  const val EXTRA_TARGET_MILLIS = "extra_target_millis"
  const val EXTRA_NEXT_TYPE = "extra_next_type"
  const val EXTRA_NEXT_DATE_KEY = "extra_next_date_key"
  const val EXTRA_NEXT_MILLIS = "extra_next_millis"
  const val EXTRA_IS_IQAMA = "extra_is_iqama"

  const val RC_ADHAN = 1101
  const val RC_REMINDER = 1102
  const val RC_RETRY = 1103
  const val RC_RESYNC = 1104
  const val RC_IQAMA = 1105

  // Request codes used by the previous implementation — cancelled once on migration.
  private const val LEGACY_RC_ADHAN = 1001
  private const val LEGACY_RC_REMINDER = 1005
  private const val LEGACY_ACTION_ADHAN = "com.example.ACTION_PRAYER_ALARM"
  private const val LEGACY_ACTION_REMINDER = "com.example.ACTION_JUMA_REMINDER"

  /** Kept for source compatibility with existing callers. */
  @Suppress("UNUSED_PARAMETER")
  fun scheduleNextPrayerAlarm(context: Context, location: UserLocation, settings: CalculationSettings) =
    rescheduleAll(context)

  /**
   * Recompute and (re)arm everything from the persisted city + settings.
   * Safe to call any number of times: it only replaces the fixed slots.
   * Does NOT touch a pending 5-minute retry (that is validated when it fires).
   */
  fun rescheduleAll(context: Context, nowMillis: Long = System.currentTimeMillis()) {
    try { com.example.ramadan.Ramadan.reschedule(context, nowMillis) } catch (_: Exception) { }
    try { com.example.fasting.SunnahFast.reschedule(context, nowMillis) } catch (_: Exception) { }
    try { com.example.travel.Travel.scheduleEnd(context) } catch (_: Exception) { }
    val app = context.applicationContext
    val location = SettingsStore.loadLocation(app)
    val settings = SettingsStore.loadSettings(app)
    cancelLegacy(app)
    val paused = com.example.data.WomenMode.isActive(app, nowMillis)
    WomenModeAlarms.reschedule(app, nowMillis)
    if (paused) { cancelRetry(app); WomenModeAlarms.quietNow(app) }

    armAdhan(app, location, settings, nowMillis, paused)
    armIqama(app, location, settings, nowMillis, paused)
    armReminder(app, location, settings, nowMillis, paused)
    if (!settings.preAdhanReminderEnabled || !settings.followUpReminderEnabled) cancelRetry(app)

    // Housekeeping can wait until the device is awake. The user-facing alarm chains keep their own times.
    val resync = PendingIntent.getBroadcast(
      app, RC_RESYNC,
      Intent(app, PrayerAlarmReceiver::class.java).setAction(ACTION_RESYNC),
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    alarmManager(app)?.set(AlarmManager.RTC, PrayerPlanner.nextMidnightResync(location, nowMillis), resync)
    try { com.example.widget.AfaqWidget.requestUpdate(app) } catch (_: Exception) { }
  }

  /** Replacing a different slot here can swallow an alert whose broadcast is already due. */
  internal fun scheduleFollowing(context: Context, action: String, now: Long) {
    val app = context.applicationContext
    val location = SettingsStore.loadLocation(app)
    val settings = SettingsStore.loadSettings(app)
    val paused = com.example.data.WomenMode.isActive(app, now)
    when (action) {
      ACTION_ADHAN -> armAdhan(app, location, settings, now, paused)
      ACTION_IQAMA -> armIqama(app, location, settings, now, paused)
      ACTION_REMINDER -> armReminder(app, location, settings, now, paused)
    }
  }

  private fun armAdhan(app: Context, location: UserLocation, settings: CalculationSettings, now: Long, paused: Boolean) {
    val adhan = if (paused) null else PrayerPlanner.nextAdhan(location, settings, now)
    if (adhan == null) {
      cancel(app, RC_ADHAN, ACTION_ADHAN, PrayerAlarmReceiver::class.java)
    } else {
      val operation = prayerPendingIntent(app, adhan, adhan.timeMillis, iqama = false)
      scheduleExactAlert(app, adhan.timeMillis, operation, settings.prioritizeAlarmTiming)
    }
    SettingsStore.saveScheduledAdhan(app, adhan?.timeMillis ?: 0L, adhan?.type?.name)
  }

  private fun armIqama(app: Context, location: UserLocation, settings: CalculationSettings, now: Long, paused: Boolean) {
    val iqama = if (paused) null else PrayerPlanner.nextIqama(location, settings, now, SettingsStore.deliveredIqamas(app))
    if (iqama != null) {
      val pi = prayerPendingIntent(app, iqama.prayer, iqama.triggerMillis, iqama = true)
      scheduleExactAlert(app, iqama.triggerMillis, pi, settings.prioritizeAlarmTiming)
    } else {
      cancel(app, RC_IQAMA, ACTION_IQAMA, PrayerAlarmReceiver::class.java)
    }

  }

  private fun armReminder(app: Context, location: UserLocation, settings: CalculationSettings, now: Long, paused: Boolean) {
    val reminder = if (paused) null else PrayerPlanner.nextReminder(location, settings, now)
    if (reminder != null) {
      val pi = reminderPendingIntent(app, RC_REMINDER, ACTION_REMINDER, reminder.previous, reminder.next)
      scheduleExactAlert(app, reminder.triggerMillis, pi)
    } else {
      cancel(app, RC_REMINDER, ACTION_REMINDER, PrayerReminderReceiver::class.java)
    }
  }

  /** Schedule the single 5-minute follow-up (replaces any previous one). */
  fun scheduleRetry(context: Context, at: Long, previous: PrayerPlanner.Occurrence, next: PrayerPlanner.Occurrence) {
    if (com.example.data.WomenMode.isActive(context)) { cancelRetry(context); return }
    val pi = reminderPendingIntent(context.applicationContext, RC_RETRY, ACTION_REMINDER_RETRY, previous, next)
    scheduleExactAlert(context.applicationContext, at, pi)
  }

  fun cancelRetry(context: Context) =
    cancel(context.applicationContext, RC_RETRY, ACTION_REMINDER_RETRY, PrayerReminderReceiver::class.java)

  fun cancelAlarm(context: Context) {
    val app = context.applicationContext
    cancel(app, RC_ADHAN, ACTION_ADHAN, PrayerAlarmReceiver::class.java)
    cancel(app, RC_IQAMA, ACTION_IQAMA, PrayerAlarmReceiver::class.java)
    cancel(app, RC_REMINDER, ACTION_REMINDER, PrayerReminderReceiver::class.java)
    cancelRetry(app)
  }

  fun canScheduleExact(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    return alarmManager(context)?.canScheduleExactAlarms() == true
  }

  /** True when the Adhan slot actually holds a pending alarm right now. */
  fun isAdhanScheduled(context: Context): Boolean = PendingIntent.getBroadcast(
    context.applicationContext, RC_ADHAN,
    Intent(context.applicationContext, PrayerAlarmReceiver::class.java).setAction(ACTION_ADHAN),
    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
  ) != null

  // ---------------------------------------------------------------------------------------------

  private fun prayerPendingIntent(
    context: Context, prayer: PrayerPlanner.Occurrence, at: Long, iqama: Boolean
  ): PendingIntent {
    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      action = if (iqama) ACTION_IQAMA else ACTION_ADHAN
      putExtra(EXTRA_PRAYER_TYPE, prayer.type.name)
      putExtra(EXTRA_DATE_KEY, prayer.dateKey)
      putExtra(EXTRA_TARGET_MILLIS, at)
      putExtra(EXTRA_IS_IQAMA, iqama)
    }
    return PendingIntent.getBroadcast(
      context, if (iqama) RC_IQAMA else RC_ADHAN, intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
  }

  private fun reminderPendingIntent(
    context: Context,
    requestCode: Int,
    action: String,
    previous: PrayerPlanner.Occurrence,
    next: PrayerPlanner.Occurrence
  ): PendingIntent {
    val intent = Intent(context, PrayerReminderReceiver::class.java).apply {
      this.action = action
      putExtra(EXTRA_PRAYER_TYPE, previous.type.name)
      putExtra(EXTRA_DATE_KEY, previous.dateKey)
      putExtra(EXTRA_TARGET_MILLIS, previous.timeMillis)
      putExtra(EXTRA_NEXT_TYPE, next.type.name)
      putExtra(EXTRA_NEXT_DATE_KEY, next.dateKey)
      putExtra(EXTRA_NEXT_MILLIS, next.timeMillis)
    }
    return PendingIntent.getBroadcast(
      context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
  }

  private fun alarmManager(context: Context) =
    context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

  /** Alarm-clock priority is opt-in because Android exposes it as the device's next alarm. */
  internal fun scheduleExactAlert(context: Context, at: Long, pi: PendingIntent, alarmClockPriority: Boolean = false) {
    val am = alarmManager(context) ?: return
    if (canScheduleExact(context)) {
      try {
        if (alarmClockPriority) {
          val show = PendingIntent.getActivity(
            context, RC_ADHAN,
            Intent(context, MainActivity::class.java).setData(Uri.parse("nurprayer://open/adhan")),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
          )
          am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pi)
        } else {
          am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
        return
      } catch (_: SecurityException) { /* permission revoked in between — fall through */ }
    }
    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
  }

  private fun cancel(context: Context, rc: Int, action: String, cls: Class<*>) {
    val pi = PendingIntent.getBroadcast(
      context, rc, Intent(context, cls).setAction(action),
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    ) ?: return
    alarmManager(context)?.cancel(pi)
    pi.cancel()
  }

  private fun cancelLegacy(context: Context) {
    cancel(context, LEGACY_RC_ADHAN, LEGACY_ACTION_ADHAN, PrayerAlarmReceiver::class.java)
    cancel(context, LEGACY_RC_REMINDER, LEGACY_ACTION_REMINDER, JumaNotificationReceiver::class.java)
  }
}
