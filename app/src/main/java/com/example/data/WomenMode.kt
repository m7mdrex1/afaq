package com.example.data

import android.content.Context
import com.example.data.model.PrayerType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** Optional, manual rest periods. No cycle prediction, account, analytics or cloud backup. */
object WomenMode {
  const val PREFS = "afaq_personal"
  private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
  private val revision = MutableStateFlow(0)
  val changes = revision.asStateFlow()
  fun enabled(c: Context) = prefs(c).getBoolean("enabled", false)
  fun durationDays(c: Context) = prefs(c).getInt("days", 7).coerceIn(1, 30)
  fun endMillis(c: Context) = prefs(c).getLong("until", 0L)
  fun isActive(c: Context, now: Long = System.currentTimeMillis()) =
    enabled(c) && now >= prefs(c).getLong("from", Long.MAX_VALUE) && now < endMillis(c)

  private fun changed() { revision.value += 1 }
  fun refresh() = changed()
  @Synchronized fun setDuration(c: Context, days: Int) {
    prefs(c).edit().putInt("days", days.coerceIn(1, 30)).commit()
    changed()
  }
  @Synchronized fun setEnabled(c: Context, enabled: Boolean, now: Long = System.currentTimeMillis()) {
    if (!enabled) end(c, now)
    prefs(c).edit().putBoolean("enabled", enabled).commit()
    changed()
  }
  @Synchronized fun start(c: Context, now: Long = System.currentTimeMillis()) {
    if (!enabled(c) || isActive(c, now)) return
    val until = now + durationDays(c) * 86_400_000L
    val ranges = ranges(c).apply { put(JSONArray().put(now).put(until)) }
    prefs(c).edit().putLong("from", now).putLong("until", until)
      .putString("ranges", ranges.toString()).commit()
    changed()
  }
  @Synchronized fun end(c: Context, now: Long = System.currentTimeMillis()) {
    val from = prefs(c).getLong("from", 0L)
    if (from > 0 && now < endMillis(c)) {
      val ranges = ranges(c)
      if (ranges.length() > 0) ranges.put(ranges.length() - 1, JSONArray().put(from).put(maxOf(from, now)))
      prefs(c).edit().putString("ranges", ranges.toString()).putLong("until", maxOf(from, now)).commit()
    }
    changed()
  }
  private fun ranges(c: Context) = try { JSONArray(prefs(c).getString("ranges", "[]")) } catch (_: Exception) { JSONArray() }
  fun earliestDay(c: Context): String? = ranges(c).optJSONArray(0)?.optLong(0)?.takeIf { it > 0 }
    ?.let { PrayerTracking.currentPrayerDayKey(c, it) }

  /** Inclusive prayer-day ranges (Fajr boundaries); future days never increase a streak. */
  fun protectedDays(c: Context, from: String, to: String, now: Long = System.currentTimeMillis()): Set<String> {
    val intervals = ranges(c)
    val spans = (0 until intervals.length()).mapNotNull { i ->
      val row = intervals.optJSONArray(i) ?: return@mapNotNull null
      val a = row.optLong(0); val b = minOf(row.optLong(1), now + 1)
      if (a >= b) null else PrayerTracking.currentPrayerDayKey(c, a) to PrayerTracking.currentPrayerDayKey(c, b - 1)
    }
    return dateKeys(from, to).filterTo(mutableSetOf()) { key -> spans.any { key >= it.first && key <= it.second } }
  }
  fun canMarkExcused(c: Context, date: String, now: Long = System.currentTimeMillis()) =
    isActive(c, now) && date in protectedDays(c, date, date, now)

  fun excusedOn(c: Context, date: String): Set<PrayerType> =
    prefs(c).getStringSet("marks", emptySet()).orEmpty().mapNotNull { key ->
      if (!key.startsWith("$date|")) null else PrayerType.entries.firstOrNull { it.name == key.substringAfter('|') && it.isObligatory }
    }.toSet()

  @Synchronized fun setExcused(c: Context, type: PrayerType, date: String, value: Boolean) {
    if (!type.isObligatory) return
    val marks = prefs(c).getStringSet("marks", emptySet()).orEmpty().toMutableSet()
    if (value) marks.add("$date|${type.name}") else marks.remove("$date|${type.name}")
    prefs(c).edit().putStringSet("marks", marks).commit()
    changed()
  }

  internal fun dateKeys(from: String, to: String): List<String> {
    if (from > to) return emptyList()
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC"); isLenient = false }
    val start = try { fmt.parse(from) } catch (_: Exception) { null } ?: return emptyList()
    val cal = Calendar.getInstance(fmt.timeZone).apply { time = start }
    val out = mutableListOf<String>()
    while (fmt.format(cal.time) <= to) { out.add(fmt.format(cal.time)); cal.add(Calendar.DAY_OF_YEAR, 1) }
    return out
  }

  /** Protected days extend the streak, but are never reported as prayers performed. */
  internal fun streak(days: List<String>, prayed: Map<String, Int>, protected: Set<String>): Int {
    val reversed = days.asReversed()
    val eligible = if (reversed.firstOrNull()?.let { (prayed[it] ?: 0) >= 5 || it in protected } == true) reversed else reversed.drop(1)
    return eligible.takeWhile { (prayed[it] ?: 0) >= 5 || it in protected }.size
  }
}
