package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.SettingsStore
import com.example.data.model.AdhanSound

/**
 * Receives the Adhan alarm plus the system events that invalidate the schedule
 * (reboot, clock/timezone change, app update, exact-alarm permission change) and the
 * daily resync. It never runs long work: validate → notify / start playback → re-arm.
 */
class PrayerAlarmReceiver : BroadcastReceiver() {

  companion object {
    private val RESCHEDULE_EVENTS = setOf(
      Intent.ACTION_BOOT_COMPLETED,
      "android.intent.action.QUICKBOOT_POWERON",
      Intent.ACTION_TIME_CHANGED,          // "android.intent.action.TIME_SET"
      Intent.ACTION_TIMEZONE_CHANGED,
      Intent.ACTION_MY_PACKAGE_REPLACED,
      "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
      PrayerAlarmScheduler.ACTION_RESYNC,
      WomenModeAlarms.ACTION_END,
      "com.example.ACTION_PRAYER_ALARM"    // alarm left over from the previous version
    )
  }

  override fun onReceive(context: Context, intent: Intent) =
    handle(context, intent, System.currentTimeMillis())

  internal fun handle(context: Context, intent: Intent, now: Long) {
    val action = intent.action
    if (action in RESCHEDULE_EVENTS) {
      if (action == WomenModeAlarms.ACTION_END) com.example.data.WomenMode.refresh()
      // Never sound an Adhan here — only rebuild the schedule from persisted settings.
      PrayerAlarmScheduler.rescheduleAll(context, now)
      return
    }
    if (action == PrayerAlarmScheduler.ACTION_IQAMA) {
      val prayer = validIqama(context, intent, now)
      if (prayer != null && SettingsStore.claimIqama(context, prayer.key)) {
        intent.putExtra(PrayerAlarmScheduler.EXTRA_IS_IQAMA, true)
        deliverPrayerAlert(context, intent)
      }
      PrayerAlarmScheduler.scheduleFollowing(context, action, now)
      return
    }
    if (action != PrayerAlarmScheduler.ACTION_ADHAN) return

    if (isValidAdhan(context, intent, now)) {
      // A new prayer started: any still-open "did you pray…?" question is obsolete.
      PrayerReminderReceiver.dismissReminder(context)
      deliverPrayerAlert(context, intent)
    }
    // Always chain the next prayer (fresh times: new day, changed settings, etc.).
    // (max with target guards against re-arming the same prayer if delivered a hair early)
    val target = intent.getLongExtra(PrayerAlarmScheduler.EXTRA_TARGET_MILLIS, 0L)
    PrayerAlarmScheduler.scheduleFollowing(context, action, maxOf(now, target) + 1_000)
  }

  private fun validIqama(context: Context, intent: Intent, now: Long): PrayerPlanner.Occurrence? {
    val target = intent.getLongExtra(PrayerAlarmScheduler.EXTRA_TARGET_MILLIS, 0L)
    if (target <= 0 || now < target || now - target > PrayerPlanner.IQAMA_MAX_LATE_MS) return null
    if (com.example.data.WomenMode.isActive(context, now)) return null
    val plan = PrayerPlanner.nextIqama(
      SettingsStore.loadLocation(context), SettingsStore.loadSettings(context), target - 1L
    ) ?: return null
    return plan.prayer.takeIf {
      plan.triggerMillis == target && now < plan.cutoffMillis &&
        it.type.name == intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TYPE) &&
        it.dateKey == intent.getStringExtra(PrayerAlarmScheduler.EXTRA_DATE_KEY)
    }
  }

  /**
   * Drops obsolete alarms: fired far too late (phone was off / heavily deferred), or the
   * prayer's freshly computed time no longer matches (settings/location changed), or the
   * user disabled that prayer's notification after it was scheduled.
   */
  private fun isValidAdhan(context: Context, intent: Intent, now: Long): Boolean {
    if (com.example.data.WomenMode.isActive(context, now)) return false
    val target = intent.getLongExtra(PrayerAlarmScheduler.EXTRA_TARGET_MILLIS, 0L)
    val type = PrayerNotifications.prayerType(intent)
    val dateKey = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_DATE_KEY)
    if (target <= 0L || type == null || dateKey == null) return false
    if (now - target > PrayerPlanner.MAX_LATE_MS) return false
    val settings = SettingsStore.loadSettings(context)
    if (settings.notificationsEnabled[type] == false) return false
    val fresh = PrayerPlanner.freshOccurrence(
      SettingsStore.loadLocation(context), settings, "$dateKey|${type.name}", now
    ) ?: return false
    return kotlin.math.abs(fresh.timeMillis - target) <= PrayerPlanner.MATCH_TOLERANCE_MS
  }

  private fun deliverPrayerAlert(context: Context, intent: Intent) {
    val settings = SettingsStore.loadSettings(context)
    val playsAudioFile = settings.adhanSound == AdhanSound.DEFAULT_ADHAN || settings.adhanSound == AdhanSound.CUSTOM
    if (playsAudioFile && AdhanPlaybackService.shouldPlay(context, intent, settings)) {
      val uri = if (settings.adhanSound == AdhanSound.CUSTOM) settings.customAdhanUri else null
      // Foreground media service only for the duration of the Adhan.
      if (AdhanPlaybackService.start(context, intent, uri)) return
    }
    // System tone / vibrate-only, or Android refused the service start: channel-sound notification.
    PrayerNotifications.postFallback(context, intent)
  }
}
