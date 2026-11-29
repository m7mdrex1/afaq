package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Compatibility shim for the previous reminder implementation.
 *
 * The interactive "did you pray?" reminder now lives in [PrayerReminderReceiver]. This receiver
 * stays registered only so an alarm or notification button created by the old version (after an
 * app update) is handled safely: it just rebuilds the new schedule and does nothing else.
 */
class JumaNotificationReceiver : BroadcastReceiver() {

  companion object {
    /** Used by the Settings "test notification" button. */
    @Suppress("UNUSED_PARAMETER")
    fun triggerInteractiveNotificationNow(
      context: Context,
      isFiveMinFollowup: Boolean = false,
      previousPrayer: String = "",
      upcomingPrayer: String = ""
    ) = PrayerReminderReceiver.showTestReminder(context)
  }

  override fun onReceive(context: Context, intent: Intent) {
    PrayerReminderReceiver.dismissReminder(context)
    PrayerAlarmScheduler.rescheduleAll(context)
  }
}
