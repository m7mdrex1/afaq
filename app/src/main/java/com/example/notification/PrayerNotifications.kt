package com.example.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.SettingsStore
import com.example.data.model.AdhanSound
import com.example.data.model.PrayerType

/** Channels, localized text and builders for all prayer notifications. */
object PrayerNotifications {

  const val ADHAN_NOTIFICATION_ID = 2002
  const val REMINDER_NOTIFICATION_ID = 3003
  const val CONFIRMATION_NOTIFICATION_ID = 3004

  /** Silent channel used while [AdhanPlaybackService] plays the audio itself. */
  const val CHANNEL_ADHAN_PLAYBACK = "adhan_playback_v3"
  const val CHANNEL_REMINDER = "prayer_reminder_v3"

  private val LEGACY_CHANNELS = listOf("prayer_adhan_channel", "juma_prayer_channel")

  // ---- localization -----------------------------------------------------------------------------

  /** Context whose resources use the given language (Arabic / English). */
  fun langContext(context: Context, isArabic: Boolean): Context {
    val conf = android.content.res.Configuration(context.resources.configuration)
    conf.setLocale(java.util.Locale.forLanguageTag(if (isArabic) "ar" else "en"))
    return context.createConfigurationContext(conf)
  }

  fun prayerName(context: Context, type: PrayerType, isArabic: Boolean, isFridayDhuhr: Boolean = false): String {
    val l = langContext(context, isArabic)
    return l.getString(
      when (type) {
        PrayerType.FAJR -> R.string.notif_prayer_fajr
        PrayerType.SUNRISE -> R.string.notif_prayer_sunrise
        PrayerType.DHUHR -> if (isFridayDhuhr) R.string.notif_prayer_jumuah else R.string.notif_prayer_dhuhr
        PrayerType.ASR -> R.string.notif_prayer_asr
        PrayerType.MAGHRIB -> R.string.notif_prayer_maghrib
        PrayerType.ISHA -> R.string.notif_prayer_isha
      }
    )
  }

  internal fun isFridayDhuhr(type: PrayerType, dateKey: String?) =
    dateKey != null && com.example.data.PrayerTracking.historyName(type, dateKey) == "JUMA"

  internal fun prayerType(intent: Intent): PrayerType? {
    val typeName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TYPE)
    return PrayerType.entries.firstOrNull { it.name == typeName }
  }

  // ---- channels -----------------------------------------------------------------------------------

  fun ensureBaseChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val nm = context.getSystemService(NotificationManager::class.java) ?: return
    LEGACY_CHANNELS.forEach { nm.deleteNotificationChannel(it) }
    val l = com.example.ramadan.Ramadan.localized(context)
    if (nm.getNotificationChannel(CHANNEL_ADHAN_PLAYBACK) == null) {
      nm.createNotificationChannel(
        NotificationChannel(
          CHANNEL_ADHAN_PLAYBACK,
          l.getString(R.string.notif_channel_adhan),
          NotificationManager.IMPORTANCE_HIGH
        ).apply {
          description = l.getString(R.string.notif_channel_adhan_desc)
          setSound(null, null)
          enableVibration(true)
          vibrationPattern = longArrayOf(0, 500, 200, 500)
          lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
      )
    }
    if (nm.getNotificationChannel(CHANNEL_REMINDER) == null) {
      nm.createNotificationChannel(
        NotificationChannel(
          CHANNEL_REMINDER,
          l.getString(R.string.notif_channel_reminder),
          NotificationManager.IMPORTANCE_HIGH
        ).apply {
          description = l.getString(R.string.notif_channel_reminder_desc)
          enableVibration(true)
        }
      )
    }
  }

  /**
   * Fallback / non-Adhan sound channels. Channel sounds are immutable after creation,
   * so each sound choice has its own channel id.
   */
  fun ensureSoundChannel(context: Context, sound: AdhanSound, customUri: String?): String {
    val id = when (sound) {
      AdhanSound.DEFAULT_ADHAN -> "adhan_official_v3"
      AdhanSound.SYSTEM_DEFAULT -> "adhan_system_v2"
      AdhanSound.SILENT -> "adhan_silent_v2"
      AdhanSound.CUSTOM -> "adhan_custom_" + (customUri?.hashCode()?.toUInt()?.toString(16) ?: "none")
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return id
    val nm = context.getSystemService(NotificationManager::class.java) ?: return id
    nm.notificationChannels
      .filter { it.id.startsWith("adhan_custom_") && it.id != id }
      .forEach { nm.deleteNotificationChannel(it.id) }
    if (nm.getNotificationChannel(id) != null) return id
    val soundUri: Uri? = when (sound) {
      AdhanSound.DEFAULT_ADHAN -> rawAdhanUri(context)
      AdhanSound.SYSTEM_DEFAULT -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
      AdhanSound.CUSTOM -> customUri?.let(Uri::parse) ?: rawAdhanUri(context)
      AdhanSound.SILENT -> null
    }
    val name = com.example.ramadan.Ramadan.localized(context).getString(
      when (sound) {
        AdhanSound.DEFAULT_ADHAN -> R.string.notif_channel_sound_official
        AdhanSound.SYSTEM_DEFAULT -> R.string.notif_channel_sound_system
        AdhanSound.SILENT -> R.string.notif_channel_sound_silent
        AdhanSound.CUSTOM -> R.string.notif_channel_sound_custom
      }
    )
    nm.createNotificationChannel(
      NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH).apply {
        enableVibration(true)
        vibrationPattern = longArrayOf(0, 500, 200, 500)
        setSound(
          soundUri,
          soundUri?.let {
            AudioAttributes.Builder()
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .setUsage(AudioAttributes.USAGE_ALARM).build()
          }
        )
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
      }
    )
    return id
  }

  private fun openAppIntent(context: Context): PendingIntent = PendingIntent.getActivity(
    context, 0,
    Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
  )

  // ---- Adhan notification -------------------------------------------------------------------------

  fun buildAdhanNotification(
    context: Context,
    alarmIntent: Intent,
    channelId: String,
    withStopAction: Boolean
  ): Notification {
    ensureBaseChannels(context)
    val ar = SettingsStore.isArabic(context)
    val type = prayerType(alarmIntent)
    val dateKey = alarmIntent.getStringExtra(PrayerAlarmScheduler.EXTRA_DATE_KEY)
    val iqama = alarmIntent.getBooleanExtra(PrayerAlarmScheduler.EXTRA_IS_IQAMA, false)
    val l = com.example.ramadan.Ramadan.localized(context)
    val baseName = type?.let { prayerName(context, it, ar, isFridayDhuhr(it, dateKey)) } ?: l.getString(R.string.notif_prayer_generic)
    // traveler mode: "(Qasr)" after Dhuhr / Asr / Isha
    val name = if (type != null && type in com.example.travel.Travel.QASR_PRAYERS && com.example.travel.Travel.isActive(context))
      baseName + " " + l.getString(R.string.travel_qasr_suffix) else baseName
    val b = NotificationCompat.Builder(context, channelId)
      .setSmallIcon(R.drawable.ic_notification_stat)
      .setColor(0xFF5B8DEF.toInt())
      .setContentTitle(l.getString(if (iqama) R.string.notif_iqama_title else R.string.notif_adhan_title, name))
      .setContentText(l.getString(if (iqama) R.string.notif_iqama_body else R.string.notif_adhan_body))
      .setPriority(NotificationCompat.PRIORITY_MAX)
      .setCategory(NotificationCompat.CATEGORY_ALARM)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setAutoCancel(true)
      .setContentIntent(openAppIntent(context))
      .setVibrate(longArrayOf(0, 500, 200, 500))
    NotificationUtils.getVectorBitmap(context, R.drawable.ic_sakeen_logo, sizeDp = 64)?.let { b.setLargeIcon(it) }
    if (type != null && dateKey != null) {
      b.addAction(0, l.getString(R.string.notif_action_prayed), PrayerReminderReceiver.markIntent(context, type, dateKey, 2301))
    }
    if (withStopAction) {
      val stop = AdhanPlaybackService.stopIntent(context)
      b.addAction(0, l.getString(if (iqama) R.string.notif_action_stop_iqama else R.string.notif_action_stop_adhan), stop)
      b.setDeleteIntent(stop) // swiping the notification away also stops the audio
    }
    return b.build()
  }

  /** Same notification after playback ended: no Stop button, dismissible. */
  fun withoutStop(context: Context, n: Notification): Notification {
    val b = NotificationCompat.Builder(context, n)
    val stopLabels = listOf(true, false).flatMap {
      val l = langContext(context, it)
      listOf(l.getString(R.string.notif_action_stop_adhan), l.getString(R.string.notif_action_stop_iqama))
    }
    val keep = n.actions?.filter { a -> val t = a.title?.toString() ?: ""; t !in stopLabels } ?: emptyList()
    b.clearActions()
    keep.forEach { a -> b.addAction(0, a.title, a.actionIntent) }
    b.setDeleteIntent(null)
    b.setOngoing(false)
    b.setSilent(true)
    return b.build()
  }

  /** Posts the Adhan notification using a sound channel (no foreground service). */
  fun postFallback(context: Context, alarmIntent: Intent) {
    if (com.example.data.WomenMode.isActive(context)) return
    val settings = SettingsStore.loadSettings(context)
    val mayPlay = AdhanPlaybackService.shouldPlay(context, alarmIntent, settings)
    val channel = if (mayPlay) ensureSoundChannel(context, settings.adhanSound, settings.customAdhanUri)
      else CHANNEL_ADHAN_PLAYBACK // Quiet channel; leave the user's chosen sound channel untouched.
    val base = buildAdhanNotification(context, alarmIntent, channel, withStopAction = false)
    val n = if (mayPlay) base else NotificationCompat.Builder(context, base).setSilent(true).build()
    notifySafely(context, ADHAN_NOTIFICATION_ID, n)
  }

  fun notifySafely(context: Context, id: Int, n: Notification) {
    try {
      NotificationManagerCompat.from(context).notify(id, n)
    } catch (_: SecurityException) {
      // POST_NOTIFICATIONS denied — nothing can be shown; scheduling continues.
    }
  }

  // ---- previous-prayer reminder ------------------------------------------------------------------

  fun buildReminder(
    context: Context,
    previous: PrayerPlanner.Occurrence,
    next: PrayerPlanner.Occurrence,
    isRetry: Boolean,
    yes: PendingIntent,
    no: PendingIntent,
    nowMillis: Long
  ): Notification {
    ensureBaseChannels(context)
    val ar = SettingsStore.isArabic(context)
    val l = com.example.ramadan.Ramadan.localized(context)
    val prevName = prayerName(context, previous.type, ar, isFridayDhuhr(previous.type, previous.dateKey))
    val nextName = prayerName(context, next.type, ar, isFridayDhuhr(next.type, next.dateKey))
    val mins = ((next.timeMillis - nowMillis + 59_999) / 60_000).coerceAtLeast(1)
    val title = l.getString(R.string.notif_reminder_title, prevName)
    val body = (if (isRetry) l.getString(R.string.notif_reminder_retry_prefix) else "") +
      l.getString(R.string.notif_reminder_body, mins.toString(), nextName)
    val b = NotificationCompat.Builder(context, CHANNEL_REMINDER)
      .setSmallIcon(R.drawable.ic_notification_stat)
      .setColor(0xFF5B8DEF.toInt())
      .setContentTitle(title)
      .setContentText(body)
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setAutoCancel(true)
      .setOnlyAlertOnce(false)
      .setContentIntent(openAppIntent(context))
      .addAction(0, l.getString(R.string.notif_action_yes), yes)
      .addAction(0, l.getString(R.string.notif_action_no), no)
    // The question stops making sense once the next Adhan starts.
    val ttl = next.timeMillis - nowMillis
    if (ttl > 0) b.setTimeoutAfter(ttl)
    NotificationUtils.getVectorBitmap(context, R.drawable.ic_sakeen_logo, sizeDp = 64)?.let { b.setLargeIcon(it) }
    return b.build()
  }

  fun showPrayedConfirmation(context: Context, type: PrayerType, dateKey: String) {
    ensureBaseChannels(context)
    val ar = SettingsStore.isArabic(context)
    val l = com.example.ramadan.Ramadan.localized(context)
    val name = prayerName(context, type, ar, isFridayDhuhr(type, dateKey))
    val n = NotificationCompat.Builder(context, CHANNEL_REMINDER)
      .setSmallIcon(R.drawable.ic_notification_stat)
      .setColor(0xFF5B8DEF.toInt())
      .setContentTitle(l.getString(R.string.notif_prayed_title))
      .setContentText(l.getString(R.string.notif_prayed_body, name))
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .setSilent(true)
      .setAutoCancel(true)
      .setTimeoutAfter(8_000)
      .setContentIntent(openAppIntent(context))
      .build()
    notifySafely(context, CONFIRMATION_NOTIFICATION_ID, n)
  }
}
