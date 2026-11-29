package com.example.notification

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.example.data.SettingsStore
import com.example.data.model.AdhanSound
import com.example.data.model.PrayerType

/** Snapshot of everything that decides whether prayer alerts can arrive on time. */
data class NotificationStatus(
  val remindersPaused: Boolean = false,
  val notificationsEnabled: Boolean = true,
  val adhanChannelEnabled: Boolean = true,
  val exactAlarmsEnabled: Boolean = true,
  val scheduleActive: Boolean = false,
  val nextAdhanType: PrayerType? = null,
  val nextAdhanMillis: Long = 0L,
  val adhanEnabled: Boolean = true,
  val adhanExpected: Boolean = true,
  val backgroundRestricted: Boolean = false,
  val batterySaver: Boolean = false,
  /** Informational only — NOT required for normal operation. */
  val batteryUnrestricted: Boolean = false
) {
  val allGood: Boolean get() = remindersPaused ||
    (notificationsEnabled && exactAlarmsEnabled && (!adhanExpected || (adhanChannelEnabled && scheduleActive)))
}

object NotificationHealth {

  fun read(context: Context): NotificationStatus {
    val app = context.applicationContext
    PrayerNotifications.ensureBaseChannels(app)
    val nmc = NotificationManagerCompat.from(app)
    val channelOn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val ch = app.getSystemService(NotificationManager::class.java)
        ?.getNotificationChannel(PrayerNotifications.CHANNEL_ADHAN_PLAYBACK)
      ch == null || ch.importance != NotificationManager.IMPORTANCE_NONE
    } else true
    val settings = SettingsStore.loadSettings(app)
    val adhanExpected = settings.notificationsEnabled.any { (t, on) -> t.isObligatory && on }
    val nextAt = SettingsStore.scheduledAdhanAt(app)
    val pm = app.getSystemService(Context.POWER_SERVICE) as? PowerManager
    return NotificationStatus(
      remindersPaused = com.example.data.WomenMode.isActive(app),
      notificationsEnabled = nmc.areNotificationsEnabled(),
      adhanChannelEnabled = channelOn,
      exactAlarmsEnabled = PrayerAlarmScheduler.canScheduleExact(app),
      scheduleActive = PrayerAlarmScheduler.isAdhanScheduled(app) && nextAt > System.currentTimeMillis(),
      nextAdhanType = PrayerType.entries.firstOrNull { it.name == SettingsStore.scheduledAdhanType(app) },
      nextAdhanMillis = nextAt,
      adhanEnabled = settings.adhanSound != AdhanSound.SILENT && adhanExpected,
      adhanExpected = adhanExpected,
      backgroundRestricted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
        app.getSystemService(ActivityManager::class.java)?.isBackgroundRestricted == true,
      batterySaver = pm?.isPowerSaveMode == true,
      batteryUnrestricted = pm?.isIgnoringBatteryOptimizations(app.packageName) == true
    )
  }

  fun notificationSettingsIntent(context: Context): Intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    } else appDetailsIntent(context)

  /** Android 12+: the system "Alarms & reminders" special-access page for this app. */
  fun exactAlarmSettingsIntent(context: Context): Intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
    } else appDetailsIntent(context)

  /** Optional troubleshooting only (list screen — no restricted permission needed). */
  fun batterySettingsIntent(): Intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)

  fun appDetailsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
}
