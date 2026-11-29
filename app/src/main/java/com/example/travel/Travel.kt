package com.example.travel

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
import com.example.data.calculator.PrayerTimeCalculator
import com.example.data.model.JuristicMethod
import com.example.data.model.PrayerType
import com.example.data.model.UserLocation
import com.example.ramadan.Ramadan
import java.util.Calendar
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Traveler mode (qasr + jam').
 *  - One switch; started at [startedAt]; lasts [days] days (default 4, or 15 when the Asr school is Hanafi).
 *  - Ends at 08:00 on the day after the last travel day ([endAt]). One alarm (RC 1402) fires then:
 *    auto-end ON → mode turns off + notification offering "keep"; OFF → notification asking to end.
 *  - Optional suggestion when a GPS fix lands > 80 km from the saved home city (no new permissions).
 */
object Travel {
  private const val PREFS = "nur_prayer_settings"
  private const val RC_END = 1402
  const val CHANNEL = "travel_v1"
  const val ACTION_END = "com.example.action.TRAVEL_END"
  const val ACTION_ENABLE = "com.example.action.TRAVEL_ENABLE"
  const val ACTION_DISABLE = "com.example.action.TRAVEL_DISABLE"
  const val ACTION_KEEP = "com.example.action.TRAVEL_KEEP"
  const val SUGGEST_KM = 80.0
  private const val NOTIF_END = 1410
  private const val NOTIF_SUGGEST = 1411

  val QASR_PRAYERS = setOf(PrayerType.DHUHR, PrayerType.ASR, PrayerType.ISHA)

  private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

  // ---- pure logic (unit-tested) ----
  fun defaultDays(hanafi: Boolean) = if (hanafi) 15 else 4

  /** 08:00 local on the day after the last travel day: start day + [days]. */
  fun endAt(startedAt: Long, days: Int): Long = Calendar.getInstance().apply {
    timeInMillis = startedAt
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    add(Calendar.DAY_OF_YEAR, days)
    set(Calendar.HOUR_OF_DAY, 8)
  }.timeInMillis

  fun isExpired(startedAt: Long, days: Int, now: Long) = now >= endAt(startedAt, days)

  /** Calendar days left including today (≥ 0). */
  fun remainingDays(startedAt: Long, days: Int, now: Long): Int {
    val end = endAt(startedAt, days)
    if (now >= end) return 0
    fun dayIndex(t: Long) = Calendar.getInstance().apply { timeInMillis = t }.let { it.get(Calendar.YEAR) * 400 + it.get(Calendar.DAY_OF_YEAR) }
    val endDay = Calendar.getInstance().apply { timeInMillis = end; add(Calendar.DAY_OF_YEAR, -1) }
    var n = 0
    val cur = Calendar.getInstance().apply { timeInMillis = now }
    while (dayIndex(cur.timeInMillis) <= dayIndex(endDay.timeInMillis) && n < 400) { n++; cur.add(Calendar.DAY_OF_YEAR, 1) }
    return n
  }

  fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1); val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return 2 * r * asin(sqrt(a))
  }

  /** A jam' pair. Taqdim: both at [first]'s time (window first..second). Ta'khir: both before [secondEnds]. */
  data class JamPair(val first: PrayerType, val second: PrayerType, val firstAt: Long, val secondAt: Long, val secondEnds: Long)

  /** Dhuhr+Asr (until Maghrib) and Maghrib+Isha (until tomorrow's Fajr). */
  fun jamPairs(today: Map<PrayerType, Long>, nextFajr: Long): List<JamPair> = listOf(
    JamPair(PrayerType.DHUHR, PrayerType.ASR, today.getValue(PrayerType.DHUHR), today.getValue(PrayerType.ASR), today.getValue(PrayerType.MAGHRIB)),
    JamPair(PrayerType.MAGHRIB, PrayerType.ISHA, today.getValue(PrayerType.MAGHRIB), today.getValue(PrayerType.ISHA), nextFajr)
  )

  fun jamPairs(c: Context, cal: Calendar = Calendar.getInstance()): List<JamPair> {
    val loc = SettingsStore.loadLocation(c); val s = SettingsStore.loadSettings(c)
    val today = PrayerTimeCalculator.calculateSchedule(loc, s, cal).prayers.associate { it.type to it.time.timeInMillis }
    val tomorrow = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
    val nextFajr = PrayerTimeCalculator.calculateSchedule(loc, s, tomorrow).prayers.first { it.type == PrayerType.FAJR }.time.timeInMillis
    return jamPairs(today, nextFajr)
  }

  // ---- state ----
  fun isHanafi(c: Context) = SettingsStore.loadSettings(c).juristicMethod == JuristicMethod.HANAFI
  fun days(c: Context): Int = p(c).getInt("trv_days", -1).takeIf { it > 0 } ?: defaultDays(isHanafi(c))
  fun setDays(c: Context, v: Int) { p(c).edit().putInt("trv_days", v.coerceIn(1, 30)).apply(); scheduleEnd(c) }
  fun autoEnd(c: Context) = p(c).getBoolean("trv_auto_end", true)
  fun setAutoEnd(c: Context, v: Boolean) { p(c).edit().putBoolean("trv_auto_end", v).apply(); scheduleEnd(c) }
  fun suggest(c: Context) = p(c).getBoolean("trv_suggest", true)
  fun setSuggest(c: Context, v: Boolean) { p(c).edit().putBoolean("trv_suggest", v).apply() }
  fun startedAt(c: Context) = p(c).getLong("trv_start", 0L)

  /** On, and (when auto-end is on) not past its end. */
  fun isActive(c: Context, now: Long = System.currentTimeMillis()): Boolean {
    if (!p(c).getBoolean("trv_on", false)) return false
    return !(autoEnd(c) && isExpired(startedAt(c), days(c), now))
  }

  fun setActive(c: Context, on: Boolean, now: Long = System.currentTimeMillis()) {
    val e = p(c).edit().putBoolean("trv_on", on)
    if (on) e.putLong("trv_start", now)
    else SettingsStore.loadLocation(c).let { saveHome(e, it) } // where the user is when travel ends = home
    e.apply()
    val nm = c.getSystemService(NotificationManager::class.java)
    try { nm?.cancel(NOTIF_SUGGEST); nm?.cancel(NOTIF_END) } catch (_: Exception) { }
    scheduleEnd(c)
    try { com.example.widget.AfaqWidget.requestUpdate(c) } catch (_: Exception) { }
  }

  private fun saveHome(e: android.content.SharedPreferences.Editor, loc: UserLocation) {
    e.putLong("trv_home_lat", loc.latitude.toBits()).putLong("trv_home_lng", loc.longitude.toBits())
  }

  /** Called after every location change. Manual city = home; a far GPS fix suggests traveler mode. */
  fun onLocationChanged(c: Context, loc: UserLocation) {
    val pr = p(c)
    if (!pr.contains("trv_home_lat") || (!loc.isGps && !isActive(c))) { pr.edit().also { saveHome(it, loc) }.apply(); return }
    if (!loc.isGps || !suggest(c) || isActive(c)) return
    val hl = Double.fromBits(pr.getLong("trv_home_lat", 0L)); val hn = Double.fromBits(pr.getLong("trv_home_lng", 0L))
    if (distanceKm(hl, hn, loc.latitude, loc.longitude) <= SUGGEST_KM) return
    // once per destination (~10 km grid)
    val key = "${(loc.latitude * 10).toInt()}:${(loc.longitude * 10).toInt()}"
    if (pr.getString("trv_sugg_key", null) == key) return
    pr.edit().putString("trv_sugg_key", key).apply()
    post(c, NOTIF_SUGGEST, R.string.travel_n_suggest_title, R.string.travel_n_suggest_body, ACTION_ENABLE to R.string.travel_n_action_enable)
  }

  // ---- end alarm ----
  fun scheduleEnd(c: Context) {
    val app = c.applicationContext
    val am = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pi = PendingIntent.getBroadcast(app, RC_END, Intent(app, TravelReceiver::class.java).setAction(ACTION_END),
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    am.cancel(pi)
    if (!p(app).getBoolean("trv_on", false)) return
    val at = endAt(startedAt(app), days(app))
    if (at <= System.currentTimeMillis()) {
      if (!autoEnd(app)) return // already asked; stays on until the user ends it
      onEnd(app); return // expired while the phone was off
    }
    try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) } catch (_: Exception) { }
  }

  fun onEnd(c: Context) {
    if (!p(c).getBoolean("trv_on", false)) return
    if (autoEnd(c)) {
      p(c).edit().putBoolean("trv_on", false).apply()
      try { com.example.widget.AfaqWidget.requestUpdate(c) } catch (_: Exception) { }
      post(c, NOTIF_END, R.string.travel_n_end_title, R.string.travel_n_ended_body, ACTION_KEEP to R.string.travel_n_action_keep)
    } else {
      post(c, NOTIF_END, R.string.travel_n_end_title, R.string.travel_n_ask_body, ACTION_DISABLE to R.string.travel_n_action_end)
    }
  }

  private fun post(c: Context, id: Int, title: Int, body: Int, action: Pair<String, Int>) {
    val nm = c.getSystemService(NotificationManager::class.java) ?: return
    val l = Ramadan.localized(c)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(CHANNEL) == null) {
      nm.createNotificationChannel(NotificationChannel(CHANNEL, l.getString(R.string.travel_channel), NotificationManager.IMPORTANCE_DEFAULT))
    }
    val open = PendingIntent.getActivity(c, 1403, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val act = PendingIntent.getBroadcast(c, 1404 + id - NOTIF_END, Intent(c, TravelReceiver::class.java).setAction(action.first),
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val text = l.getString(body)
    val n = NotificationCompat.Builder(c, CHANNEL)
      .setSmallIcon(R.drawable.ic_notification_stat)
      .setContentTitle(l.getString(title)).setContentText(text)
      .setStyle(NotificationCompat.BigTextStyle().bigText(text))
      .setAutoCancel(true).setContentIntent(open)
      .addAction(0, l.getString(action.second), act)
      .build()
    try { nm.notify(id, n) } catch (_: SecurityException) { }
  }
}

class TravelReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    when (intent.action) {
      Travel.ACTION_END -> Travel.onEnd(context)
      Travel.ACTION_ENABLE, Travel.ACTION_KEEP -> Travel.setActive(context, true)
      Travel.ACTION_DISABLE -> Travel.setActive(context, false)
    }
  }
}
