package com.example.notification

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationManagerCompat
import com.example.data.PrayerTracking
import com.example.data.SettingsStore
import com.example.data.model.PrayerType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * "Did you pray X?" reminder, 10 minutes before the following prayer.
 *
 *  - YES → marks X completed in prayer history (Room), cancels any retry, dismisses.
 *  - NO  → keeps X incomplete, schedules ONE retry 5 min later, only if retry < next prayer time.
 *  - Dismiss/ignore → nothing (no retry).
 *
 * Every reminder/retry re-reads the persisted completion state first and is suppressed if X was
 * already marked prayed (e.g. manually in the app). Action buttons carry the exact prayer
 * (type + date) and a per-instance id, so stale or double-tapped buttons can't touch the wrong
 * prayer and are processed at most once.
 */
class PrayerReminderReceiver : BroadcastReceiver() {

  companion object {
    const val ACTION_YES = "com.example.action.PRAYER_REMINDER_YES"
    const val ACTION_NO = "com.example.action.PRAYER_REMINDER_NO"
    /** "Prayed ✓" on the Adhan notification / widget: mark a specific prayer (type + date). */
    const val ACTION_MARK = "com.example.action.PRAYER_MARK"
    private const val EXTRA_INSTANCE = "extra_instance_id"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun dismissReminder(context: Context) {
      NotificationManagerCompat.from(context).cancel(PrayerNotifications.REMINDER_NOTIFICATION_ID)
    }

    /** Close the open "did you pray X?" question if it is about this prayer (marked elsewhere). */
    fun dismissReminderFor(context: Context, type: PrayerType, dateKey: String) {
      val shown = context.getSharedPreferences("nur_prayer_settings", Context.MODE_PRIVATE)
        .getString("shown_reminder_key", null)
      if (shown == "$dateKey|${type.name}") {
        dismissReminder(context)
        PrayerAlarmScheduler.cancelRetry(context)
      }
    }

    /** PendingIntent that marks [type] on [dateKey] as prayed (no UI needed). */
    fun markIntent(context: Context, type: PrayerType, dateKey: String, requestCode: Int): PendingIntent {
      val i = Intent(context, PrayerReminderReceiver::class.java).apply {
        action = ACTION_MARK
        data = Uri.parse("nurprayer://mark/$dateKey/${type.name}")
        putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TYPE, type.name)
        putExtra(PrayerAlarmScheduler.EXTRA_DATE_KEY, dateKey)
      }
      return PendingIntent.getBroadcast(context, requestCode, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    internal fun readPair(intent: Intent): Pair<PrayerPlanner.Occurrence, PrayerPlanner.Occurrence>? {
      val pType = PrayerType.entries.firstOrNull { it.name == intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TYPE) }
      val nType = PrayerType.entries.firstOrNull { it.name == intent.getStringExtra(PrayerAlarmScheduler.EXTRA_NEXT_TYPE) }
      val pDate = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_DATE_KEY)
      val nDate = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_NEXT_DATE_KEY)
      val pAt = intent.getLongExtra(PrayerAlarmScheduler.EXTRA_TARGET_MILLIS, 0L)
      val nAt = intent.getLongExtra(PrayerAlarmScheduler.EXTRA_NEXT_MILLIS, 0L)
      if (pType == null || nType == null || pDate == null || nDate == null || nAt <= 0L) return null
      return PrayerPlanner.Occurrence(pType, pDate, pAt) to PrayerPlanner.Occurrence(nType, nDate, nAt)
    }

    private fun putPair(i: Intent, prev: PrayerPlanner.Occurrence, next: PrayerPlanner.Occurrence) = i.apply {
      putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TYPE, prev.type.name)
      putExtra(PrayerAlarmScheduler.EXTRA_DATE_KEY, prev.dateKey)
      putExtra(PrayerAlarmScheduler.EXTRA_TARGET_MILLIS, prev.timeMillis)
      putExtra(PrayerAlarmScheduler.EXTRA_NEXT_TYPE, next.type.name)
      putExtra(PrayerAlarmScheduler.EXTRA_NEXT_DATE_KEY, next.dateKey)
      putExtra(PrayerAlarmScheduler.EXTRA_NEXT_MILLIS, next.timeMillis)
    }

    /** Settings-screen "test" button: shows the real question for the current prayer now. */
    fun showTestReminder(context: Context) {
      val app = context.applicationContext
      val now = System.currentTimeMillis()
      val list = PrayerPlanner.occurrences(SettingsStore.loadLocation(app), SettingsStore.loadSettings(app), now, -1, 2)
      val idx = list.indexOfFirst { it.timeMillis > now }
      if (idx <= 0) return
      show(app, list[idx - 1], list[idx], isRetry = false, now = now)
    }

    internal fun show(
      context: Context,
      prev: PrayerPlanner.Occurrence,
      next: PrayerPlanner.Occurrence,
      isRetry: Boolean,
      now: Long
    ) {
      if (com.example.data.WomenMode.isActive(context, now)) return
      val instance = "${prev.key}@$now"
      fun action(act: String, rc: Int): PendingIntent {
        val i = putPair(Intent(context, PrayerReminderReceiver::class.java), prev, next).apply {
          action = act
          // Unique data URI per reminder instance → no PendingIntent collisions between instances.
          data = Uri.parse("nurprayer://reminder/${Uri.encode(instance)}/$act")
          putExtra(EXTRA_INSTANCE, instance)
        }
        return PendingIntent.getBroadcast(context, rc, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
      }
      val n = PrayerNotifications.buildReminder(
        context, prev, next, isRetry, action(ACTION_YES, 2201), action(ACTION_NO, 2202), now
      )
      PrayerNotifications.notifySafely(context, PrayerNotifications.REMINDER_NOTIFICATION_ID, n)
      context.getSharedPreferences("nur_prayer_settings", Context.MODE_PRIVATE).edit()
        .putString("shown_reminder_key", prev.key).apply()
    }
  }

  override fun onReceive(context: Context, intent: Intent) {
    val app = context.applicationContext
    val action = intent.action ?: return
    if (action !in setOf(
        PrayerAlarmScheduler.ACTION_REMINDER, PrayerAlarmScheduler.ACTION_REMINDER_RETRY, ACTION_YES, ACTION_NO, ACTION_MARK
      )
    ) return
    val pending = goAsync()
    scope.launch {
      try {
        handle(app, action, intent, System.currentTimeMillis())
      } finally {
        pending.finish()
      }
    }
  }

  internal suspend fun handle(context: Context, action: String, intent: Intent, now: Long) {
    if (com.example.data.WomenMode.isActive(context, now)) {
      dismissReminder(context)
      PrayerAlarmScheduler.cancelRetry(context)
      return
    }
    val pair = readPair(intent)
    when (action) {
      PrayerAlarmScheduler.ACTION_REMINDER, PrayerAlarmScheduler.ACTION_REMINDER_RETRY -> {
        val isRetry = action == PrayerAlarmScheduler.ACTION_REMINDER_RETRY
        if (pair != null) maybeShow(context, pair.first, pair.second, isRetry, now)
        if (!isRetry) {
          // chain the next reminder (e.g. Asr question before Maghrib)
          val trigger = (pair?.second?.timeMillis ?: now) - PrayerPlanner.REMINDER_LEAD_MS
          PrayerAlarmScheduler.scheduleFollowing(context, action, maxOf(now, trigger) + 1_000)
        }
      }

      ACTION_YES -> {
        val instance = intent.getStringExtra(EXTRA_INSTANCE) ?: return
        if (pair == null || !SettingsStore.claimReminderAnswer(context, instance)) return
        dismissReminder(context)
        PrayerTracking.markCompleted(context, pair.first.type, pair.first.dateKey)
        PrayerAlarmScheduler.cancelRetry(context) // stop further reminders for this prayer
        com.example.widget.AfaqWidget.requestUpdate(context)
        // The next prayer's Adhan alarm is untouched.
      }

      ACTION_MARK -> {
        val type = PrayerType.entries.firstOrNull { it.name == intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TYPE) } ?: return
        val dateKey = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_DATE_KEY) ?: return
        PrayerTracking.markCompleted(context, type, dateKey)
        dismissReminderFor(context, type, dateKey)
        NotificationManagerCompat.from(context).cancel(PrayerNotifications.ADHAN_NOTIFICATION_ID)
        com.example.widget.AfaqWidget.requestUpdate(context)
      }

      ACTION_NO -> {
        val instance = intent.getStringExtra(EXTRA_INSTANCE) ?: return
        if (pair == null || !SettingsStore.claimReminderAnswer(context, instance)) return
        dismissReminder(context)
        val settings = SettingsStore.loadSettings(context)
        if (!settings.followUpReminderEnabled) return
        val next = freshNext(context, pair.first, pair.second, now) ?: return
        val retryAt = PrayerPlanner.retryTimeOrNull(now, next.timeMillis) ?: return // too close to next prayer
        PrayerAlarmScheduler.scheduleRetry(context, retryAt, pair.first, next)
      }
    }
  }

  /** Validates against freshly computed times, then checks completion state before showing. */
  private suspend fun maybeShow(
    context: Context,
    prev: PrayerPlanner.Occurrence,
    next: PrayerPlanner.Occurrence,
    isRetry: Boolean,
    now: Long
  ) {
    val settings = SettingsStore.loadSettings(context)
    if (prev.dateKey in com.example.data.WomenMode.protectedDays(context, prev.dateKey, prev.dateKey, now)) return
    if (!settings.preAdhanReminderEnabled) return
    if (isRetry && !settings.followUpReminderEnabled) return
    val freshNext = freshNext(context, prev, next, now) ?: return
    if (now >= freshNext.timeMillis) return                    // next prayer already started → obsolete
    if (!isRetry && freshNext.timeMillis - now > PrayerPlanner.REMINDER_LEAD_MS + PrayerPlanner.MAX_LATE_MS) {
      return                                                    // times moved (settings changed) → not due
    }
    if (PrayerTracking.isCompleted(context, prev.type, prev.dateKey)) return // already prayed
    show(context, prev, freshNext, isRetry, now)
  }

  /** The prayer following [prev] per current settings (settings/location may have changed). */
  private fun freshNext(
    context: Context,
    prev: PrayerPlanner.Occurrence,
    stored: PrayerPlanner.Occurrence,
    now: Long
  ): PrayerPlanner.Occurrence? {
    val fresh = PrayerPlanner.followingPrayer(
      SettingsStore.loadLocation(context), SettingsStore.loadSettings(context), prev, now
    ) ?: return null
    return if (fresh.key == stored.key) fresh else null
  }
}
