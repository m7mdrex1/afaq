package com.example.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.example.data.WomenMode

/** Reuses the existing receiver; no visible notification or continuously running service. */
object WomenModeAlarms {
  const val ACTION_END = "com.example.action.PRIVATE_REST_END"
  private const val RC_END = 1110

  fun reschedule(c: Context, now: Long) {
    val am = c.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(c, PrayerAlarmReceiver::class.java).setAction(ACTION_END)
    PendingIntent.getBroadcast(c, RC_END, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)?.let {
      am.cancel(it); it.cancel()
    }
    if (!WomenMode.isActive(c, now)) return
    val pi = PendingIntent.getBroadcast(c, RC_END, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val at = WomenMode.endMillis(c)
    try {
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
      } else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    } catch (_: SecurityException) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) }
  }

  fun quietNow(c: Context) {
    c.stopService(Intent(c, AdhanPlaybackService::class.java))
    TakbirAudioPlayer.stopTakbir()
    val nm = NotificationManagerCompat.from(c)
    nm.cancel(PrayerNotifications.ADHAN_NOTIFICATION_ID)
    nm.cancel(PrayerNotifications.REMINDER_NOTIFICATION_ID)
    for (id in 1310..1313) nm.cancel(id)
    for (id in 1420..1422) nm.cancel(id)
  }
}
