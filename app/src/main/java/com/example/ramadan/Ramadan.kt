package com.example.ramadan

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.SettingsStore
import com.example.data.calculator.HijriCalendarHelper
import com.example.data.calculator.PrayerTimeCalculator
import com.example.data.model.PrayerType
import com.example.notification.PrayerAlarmScheduler
import java.util.Calendar

/**
 * Ramadan mode.
 *  - Active automatically during Hijri month 9 (mode "auto"), or forced "on" / "off".
 *  - Imsak = Fajr − [imsakMinutes] (default 10).
 *  - Reminders (each optional): Suhoor (X min before Imsak), Iftar (at Maghrib, with the dua),
 *    Taraweeh (30 min after Isha), Qiyam (start of the last third of the night).
 *  - Daily Quran wird: one juz per day, 30 checkboxes.
 * One AlarmManager slot (RC 1301) always points at the next Ramadan event; each firing posts
 * its notification and arms the following one. Everything is re-armed by rescheduleAll().
 */
object Ramadan {
  private const val PREFS = "nur_prayer_settings"
  private const val RC = 1301
  const val CHANNEL = "ramadan_v1"
  const val ACTION = "com.example.action.RAMADAN_EVENT"

  enum class Event { SUHOOR, IFTAR, TARAWEEH, QIYAM }

  data class Day(
    val active: Boolean,
    val dayOfRamadan: Int,          // 1..30 (0 when not Ramadan)
    val imsak: Long,
    val fajr: Long,
    val maghrib: Long,
    val isha: Long,
    val lastThird: Long,
    val isLastTen: Boolean
  )

  private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

  /** "auto" (default) | "on" | "off" */
  fun mode(c: Context): String = p(c).getString("ram_mode", "auto") ?: "auto"
  fun setMode(c: Context, v: String) { p(c).edit().putString("ram_mode", v).apply(); reschedule(c) }
  fun imsakMinutes(c: Context) = p(c).getInt("ram_imsak", 10)
  fun setImsakMinutes(c: Context, v: Int) { p(c).edit().putInt("ram_imsak", v.coerceIn(0, 30)).apply(); reschedule(c) }
  fun suhoorLead(c: Context) = p(c).getInt("ram_suhoor_lead", 45)
  fun setSuhoorLead(c: Context, v: Int) { p(c).edit().putInt("ram_suhoor_lead", v.coerceIn(15, 120)).apply(); reschedule(c) }
  fun enabled(c: Context, e: Event) = p(c).getBoolean("ram_n_${e.name}", true)
  fun setEnabled(c: Context, e: Event, v: Boolean) { p(c).edit().putBoolean("ram_n_${e.name}", v).apply(); reschedule(c) }

  // ---- Quran wird (30 juz) ----
  private fun wirdKey(c: Context) = "ram_wird_" + HijriCalendarHelper.fromGregorian(Calendar.getInstance(), SettingsStore.loadSettings(c).hijriAdjustmentDays).year
  fun wird(c: Context): Set<Int> = p(c).getStringSet(wirdKey(c), emptySet()).orEmpty().mapNotNull { it.toIntOrNull() }.toSet()
  fun toggleWird(c: Context, juz: Int) {
    val s = wird(c).toMutableSet(); if (!s.add(juz)) s.remove(juz)
    p(c).edit().putStringSet(wirdKey(c), s.map { it.toString() }.toSet()).apply()
  }

  fun isRamadan(c: Context, day: Calendar = Calendar.getInstance()): Boolean = when (mode(c)) {
    "on" -> true
    "off" -> false
    else -> HijriCalendarHelper.fromGregorian(day, SettingsStore.loadSettings(c).hijriAdjustmentDays).month == 9
  }

  fun day(c: Context, cal: Calendar = Calendar.getInstance()): Day {
    val loc = SettingsStore.loadLocation(c)
    val s = PrayerTimeCalculator.calculateSchedule(loc, SettingsStore.loadSettings(c), cal)
    fun t(type: PrayerType) = s.prayers.first { it.type == type }.time.timeInMillis
    val fajr = t(PrayerType.FAJR); val maghrib = t(PrayerType.MAGHRIB); val isha = t(PrayerType.ISHA)
    // tomorrow's real Fajr (not +24h): correct across DST changes and fast-changing seasons
    val tomorrow = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
    val nextFajr = PrayerTimeCalculator.calculateSchedule(loc, SettingsStore.loadSettings(c), tomorrow)
      .prayers.first { it.type == PrayerType.FAJR }.time.timeInMillis
    val night = nextFajr - maghrib
    val h = HijriCalendarHelper.fromGregorian(cal, SettingsStore.loadSettings(c).hijriAdjustmentDays)
    val active = isRamadan(c, cal)
    val dayNo = if (h.month == 9) h.day else if (active) h.day else 0
    return Day(active, dayNo, fajr - imsakMinutes(c) * 60_000L, fajr, maghrib, isha,
      maghrib + night * 2 / 3, h.month == 9 && h.day >= 21)
  }

  // ---- scheduling ----
  /** Next enabled Ramadan event after [now], looking at today and tomorrow. */
  internal fun nextEvent(c: Context, now: Long = System.currentTimeMillis()): Pair<Event, Long>? {
    if (com.example.data.WomenMode.isActive(c, now)) return null
    val out = mutableListOf<Pair<Event, Long>>()
    // -1: after midnight the current night's Qiyam belongs to *yesterday's* day (maghrib → next fajr);
    // without it the midnight resync / a reboot at 01:00 silently dropped that night's Qiyam alarm.
    for (offset in -1..1) {
      val cal = Calendar.getInstance().apply { timeInMillis = now; add(Calendar.DAY_OF_YEAR, offset) }
      if (!isRamadan(c, cal)) continue
      val d = day(c, cal)
      // tomorrow's suhoor belongs to the fast of "tomorrow" — check that day is Ramadan (done above)
      out += Event.SUHOOR to (d.imsak - suhoorLead(c) * 60_000L)
      out += Event.IFTAR to d.maghrib
      out += Event.TARAWEEH to (d.isha + 30 * 60_000L)
      out += Event.QIYAM to d.lastThird
    }
    return out.filter { enabled(c, it.first) && it.second > now + 5_000 }.minByOrNull { it.second }
  }

  fun reschedule(c: Context, now: Long = System.currentTimeMillis()) {
    val app = c.applicationContext
    val am = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val base = Intent(app, RamadanReceiver::class.java).setAction(ACTION)
    val next = nextEvent(app, now)
    if (next == null) {
      PendingIntent.getBroadcast(app, RC, base, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)?.let {
        am.cancel(it)
        it.cancel()
      }
      return
    }
    val (ev, at) = next
    val pi = PendingIntent.getBroadcast(app, RC, Intent(base).putExtra("event", ev.name).putExtra("at", at),
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val priority = (ev == Event.IFTAR || ev == Event.SUHOOR) && SettingsStore.loadSettings(app).prioritizeAlarmTiming
    PrayerAlarmScheduler.scheduleExactAlert(app, at, pi, priority)
  }

  /** Context whose resources follow the app language (not the phone language). */
  fun localized(c: Context): Context {
    val conf = android.content.res.Configuration(c.resources.configuration)
    conf.setLocale(java.util.Locale.forLanguageTag(if (SettingsStore.isArabic(c)) "ar" else "en"))
    return c.createConfigurationContext(conf)
  }

  fun notify(c: Context, ev: Event) {
    if (com.example.data.WomenMode.isActive(c)) return
    val nm = c.getSystemService(NotificationManager::class.java) ?: return
    val l = localized(c)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(CHANNEL) == null) {
      nm.createNotificationChannel(NotificationChannel(CHANNEL, l.getString(R.string.ramadan_channel), NotificationManager.IMPORTANCE_HIGH))
    }
    val (title, body) = when (ev) {
      Event.SUHOOR -> l.getString(R.string.ramadan_n_suhoor_title) to l.getString(R.string.ramadan_n_suhoor_body, suhoorLead(c))
      Event.IFTAR -> l.getString(R.string.ramadan_n_iftar_title) to l.getString(R.string.ramadan_iftar_dua)
      Event.TARAWEEH -> l.getString(R.string.ramadan_n_taraweeh_title) to l.getString(R.string.ramadan_n_taraweeh_body)
      Event.QIYAM -> l.getString(R.string.ramadan_n_qiyam_title) to l.getString(R.string.ramadan_n_qiyam_body)
    }
    val open = PendingIntent.getActivity(c, 1302, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val n = NotificationCompat.Builder(c, CHANNEL)
      .setSmallIcon(R.drawable.ic_notification_stat)
      .setContentTitle(title).setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setAutoCancel(true).setContentIntent(open)
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .build()
    try { nm.notify(1310 + ev.ordinal, n) } catch (_: SecurityException) { }
  }
}

class RamadanReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val ev = Ramadan.Event.entries.firstOrNull { it.name == intent.getStringExtra("event") }
    val at = intent.getLongExtra("at", 0L)
    // ignore stale firings (phone was off / alarm very late)
    if (ev != null && System.currentTimeMillis() - at < 20 * 60_000L) Ramadan.notify(context, ev)
    Ramadan.reschedule(context)
  }
}
