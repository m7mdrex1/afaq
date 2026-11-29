package com.example.fasting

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
import com.example.ramadan.Ramadan
import java.util.Calendar

/**
 * Voluntary fasting: Mondays & Thursdays, and optionally the white days (13–15 Hijri).
 * Reminders (each optional): the evening before (Isha + lead), suhoor (Fajr − lead), iftar (Maghrib, with the dua).
 * Skipped during Ramadan and on days fasting is forbidden (1 Shawwal, 10–13 Dhul-Hijjah).
 * One AlarmManager slot (RC 1401) always points at the next event; the receiver re-arms it.
 */
object SunnahFast {
  private const val PREFS = "nur_prayer_settings"
  private const val RC = 1401
  const val CHANNEL = "sunnah_fast_v1"
  const val ACTION = "com.example.action.SUNNAH_FAST_EVENT"

  enum class Event { EVE, SUHOOR, IFTAR }
  enum class Kind { MONDAY, THURSDAY, WHITE }

  private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

  fun monThu(c: Context) = p(c).getBoolean("fast_monthu", false)
  fun setMonThu(c: Context, v: Boolean) { p(c).edit().putBoolean("fast_monthu", v).apply(); reschedule(c) }
  fun white(c: Context) = p(c).getBoolean("fast_white", false)
  fun setWhite(c: Context, v: Boolean) { p(c).edit().putBoolean("fast_white", v).apply(); reschedule(c) }
  fun enabled(c: Context, e: Event) = p(c).getBoolean("fast_n_${e.name}", true)
  fun setEnabled(c: Context, e: Event, v: Boolean) { p(c).edit().putBoolean("fast_n_${e.name}", v).apply(); reschedule(c) }
  fun eveLead(c: Context) = p(c).getInt("fast_eve_lead", 60)
  fun setEveLead(c: Context, v: Int) { p(c).edit().putInt("fast_eve_lead", v.coerceIn(0, 180)).apply(); reschedule(c) }
  fun suhoorLead(c: Context) = p(c).getInt("fast_suhoor_lead", 45)
  fun setSuhoorLead(c: Context, v: Int) { p(c).edit().putInt("fast_suhoor_lead", v.coerceIn(15, 120)).apply(); reschedule(c) }

  private fun dayKey(cal: Calendar) = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
  fun skippedToday(c: Context) = p(c).getString("fast_skip", null) == dayKey(Calendar.getInstance())
  fun skipToday(c: Context) { p(c).edit().putString("fast_skip", dayKey(Calendar.getInstance())).apply(); reschedule(c) }

  // ---- pure logic (unit-tested) ----
  /** Eid al-Fitr (1 Shawwal), Eid al-Adha + tashreeq (10–13 Dhul-Hijjah). */
  fun isForbidden(hMonth: Int, hDay: Int) = (hMonth == 10 && hDay == 1) || (hMonth == 12 && hDay in 10..13)

  /** Why [dayOfWeek] / Hijri date is a sunnah fast, or null. Mon/Thu wins over white days. */
  fun kind(dayOfWeek: Int, hMonth: Int, hDay: Int, monThu: Boolean, white: Boolean, ramadan: Boolean): Kind? {
    if (ramadan || hMonth == 9 || isForbidden(hMonth, hDay)) return null
    if (monThu && dayOfWeek == Calendar.MONDAY) return Kind.MONDAY
    if (monThu && dayOfWeek == Calendar.THURSDAY) return Kind.THURSDAY
    if (white && hDay in 13..15) return Kind.WHITE
    return null
  }

  fun kind(c: Context, cal: Calendar): Kind? {
    val h = HijriCalendarHelper.fromGregorian(cal, SettingsStore.loadSettings(c).hijriAdjustmentDays)
    return kind(cal.get(Calendar.DAY_OF_WEEK), h.month, h.day, monThu(c), white(c), Ramadan.isRamadan(c, cal))
  }

  data class Day(val kind: Kind, val fajr: Long, val maghrib: Long)

  private fun times(c: Context, cal: Calendar): Map<PrayerType, Long> =
    PrayerTimeCalculator.calculateSchedule(SettingsStore.loadLocation(c), SettingsStore.loadSettings(c), cal)
      .prayers.associate { it.type to it.time.timeInMillis }

  /** Today's fast (null if none / dismissed). */
  fun today(c: Context): Day? {
    if (skippedToday(c)) return null
    val cal = Calendar.getInstance()
    val k = kind(c, cal) ?: return null
    val t = times(c, cal)
    return Day(k, t.getValue(PrayerType.FAJR), t.getValue(PrayerType.MAGHRIB))
  }

  /** Next enabled event after [now]: the fast of today or tomorrow (tomorrow's eve reminder is tonight). */
  internal fun nextEvent(c: Context, now: Long = System.currentTimeMillis()): Triple<Event, Long, Kind>? {
    if (com.example.data.WomenMode.isActive(c, now)) return null
    val out = mutableListOf<Triple<Event, Long, Kind>>()
    val skipKey = p(c).getString("fast_skip", null)
    for (offset in 0..1) {
      val cal = Calendar.getInstance().apply { timeInMillis = now; add(Calendar.DAY_OF_YEAR, offset) }
      val k = kind(c, cal) ?: continue
      if (dayKey(cal) == skipKey) continue
      val t = times(c, cal)
      val prev = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
      out += Triple(Event.EVE, times(c, prev).getValue(PrayerType.ISHA) + eveLead(c) * 60_000L, k)
      out += Triple(Event.SUHOOR, t.getValue(PrayerType.FAJR) - suhoorLead(c) * 60_000L, k)
      out += Triple(Event.IFTAR, t.getValue(PrayerType.MAGHRIB), k)
    }
    return out.filter { enabled(c, it.first) && it.second > now + 5_000 }.minByOrNull { it.second }
  }

  fun reschedule(c: Context, now: Long = System.currentTimeMillis()) {
    val app = c.applicationContext
    val am = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val base = Intent(app, SunnahFastReceiver::class.java).setAction(ACTION)
    val next = if (monThu(app) || white(app)) nextEvent(app, now) else null
    if (next == null) {
      PendingIntent.getBroadcast(app, RC, base, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)?.let {
        am.cancel(it)
        it.cancel()
      }
      return
    }
    val (ev, at, k) = next
    val pi = PendingIntent.getBroadcast(app, RC, Intent(base).putExtra("event", ev.name).putExtra("kind", k.name).putExtra("at", at),
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    com.example.notification.PrayerAlarmScheduler.scheduleExactAlert(app, at, pi)
  }

  fun kindName(l: Context, k: Kind) = l.getString(when (k) {
    Kind.MONDAY -> R.string.fast_kind_monday
    Kind.THURSDAY -> R.string.fast_kind_thursday
    Kind.WHITE -> R.string.fast_kind_white
  })

  fun notify(c: Context, ev: Event, k: Kind) {
    if (com.example.data.WomenMode.isActive(c)) return
    val nm = c.getSystemService(NotificationManager::class.java) ?: return
    val l = Ramadan.localized(c)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(CHANNEL) == null) {
      nm.createNotificationChannel(NotificationChannel(CHANNEL, l.getString(R.string.fast_channel), NotificationManager.IMPORTANCE_HIGH))
    }
    val name = kindName(l, k)
    val (title, body) = when (ev) {
      Event.EVE -> l.getString(R.string.fast_n_eve_title, name) to l.getString(R.string.fast_n_eve_body)
      Event.SUHOOR -> l.getString(R.string.fast_n_suhoor_title) to l.getString(R.string.fast_n_suhoor_body, suhoorLead(c))
      Event.IFTAR -> l.getString(R.string.fast_n_iftar_title) to l.getString(R.string.ramadan_iftar_dua)
    }
    val open = PendingIntent.getActivity(c, 1405, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val n = NotificationCompat.Builder(c, CHANNEL)
      .setSmallIcon(R.drawable.ic_notification_stat)
      .setContentTitle(title).setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setAutoCancel(true).setContentIntent(open)
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .build()
    try { nm.notify(1420 + ev.ordinal, n) } catch (_: SecurityException) { }
  }
}

class SunnahFastReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val ev = SunnahFast.Event.entries.firstOrNull { it.name == intent.getStringExtra("event") }
    val k = SunnahFast.Kind.entries.firstOrNull { it.name == intent.getStringExtra("kind") }
    val at = intent.getLongExtra("at", 0L)
    // ignore stale firings (phone was off / alarm very late)
    if (ev != null && k != null && System.currentTimeMillis() - at < 20 * 60_000L) SunnahFast.notify(context, ev, k)
    SunnahFast.reschedule(context)
  }
}
