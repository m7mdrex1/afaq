package com.example.data

import android.content.Context
import com.example.data.database.PrayerDatabase
import com.example.data.model.PrayerType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Thin layer over the app's existing prayer history (Room `prayer_logs`).
 *
 * The existing app tracks Jumu'ah as prayerName = "JUMA" (shown in the Jumu'ah card), so on a
 * Friday the Dhuhr slot is read/written as "JUMA" to keep that card in sync. Other prayers use
 * their [PrayerType] name. Rows are keyed by `yyyy-MM-dd` — the date the prayer belongs to.
 */
object PrayerTracking {
  const val STATUS_PRAYED = "PRAYED"

  fun historyName(type: PrayerType, dateKey: String): String {
    if (type != PrayerType.DHUHR) return type.name
    val isFriday = try {
      val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey) ?: return type.name
      Calendar.getInstance().apply { time = d }.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
    } catch (_: Exception) { false }
    return if (isFriday) "JUMA" else type.name
  }

  suspend fun isCompleted(context: Context, type: PrayerType, dateKey: String): Boolean {
    val dao = PrayerDatabase.getDatabase(context).prayerLogDao()
    return type in WomenMode.excusedOn(context, dateKey) || dao.getLog(dateKey, historyName(type, dateKey))?.status == STATUS_PRAYED
  }

  suspend fun markCompleted(context: Context, type: PrayerType, dateKey: String) {
    PrayerDatabase.getDatabase(context).prayerLogDao()
      .upsertStatus(dateKey, historyName(type, dateKey), STATUS_PRAYED, System.currentTimeMillis())
  }

  suspend fun unmark(context: Context, type: PrayerType, dateKey: String) {
    PrayerDatabase.getDatabase(context).prayerLogDao().deleteLog(dateKey, historyName(type, dateKey))
  }

  suspend fun toggle(context: Context, type: PrayerType, dateKey: String): Boolean {
    if (type in WomenMode.excusedOn(context, dateKey)) {
      WomenMode.setExcused(context, type, dateKey, false)
      return false
    }
    val done = isCompleted(context, type, dateKey)
    if (done) unmark(context, type, dateKey)
    else if (WomenMode.canMarkExcused(context, dateKey)) WomenMode.setExcused(context, type, dateKey, true)
    else markCompleted(context, type, dateKey)
    return !done
  }

  data class Marks(val prayed: Set<PrayerType>, val excused: Set<PrayerType>) {
    val tracked get() = prayed + excused
  }
  fun observeMarks(context: Context, dateKey: String): kotlinx.coroutines.flow.Flow<Marks> =
    kotlinx.coroutines.flow.combine(observeCompletedOn(context, dateKey), WomenMode.changes) { prayed, _ ->
      Marks(prayed, WomenMode.excusedOn(context, dateKey))
    }

  private fun typeFromHistory(name: String): PrayerType? =
    if (name == "JUMA") PrayerType.DHUHR else PrayerType.entries.firstOrNull { it.name == name }

  /** Total prayers ever marked as prayed (used for the one-time "Support Afaq" nudge). */
  suspend fun totalMarked(context: Context): Int =
    PrayerDatabase.getDatabase(context).prayerLogDao().getLogsBetween("0000-00-00", "9999-99-99")
      .count { it.status == STATUS_PRAYED }

  /** Prayed prayers of one date (Friday JUMA counts as Dhuhr). */
  suspend fun completedOn(context: Context, dateKey: String): Set<PrayerType> =
    PrayerDatabase.getDatabase(context).prayerLogDao().getLogsForDateOnce(dateKey)
      .filter { it.status == STATUS_PRAYED }.mapNotNull { typeFromHistory(it.prayerName) }.toSet()

  /** Dates (yyyy-MM-dd, inclusive range) on which all five obligatory prayers were marked. */
  suspend fun fullDaysBetween(context: Context, from: String, to: String): Set<String> =
    PrayerDatabase.getDatabase(context).prayerLogDao().getLogsBetween(from, to)
      .filter { it.status == STATUS_PRAYED }
      .groupBy { it.dateString }
      .filterValues { rows -> rows.mapNotNull { typeFromHistory(it.prayerName) }.filter { it.isObligatory }.toSet().size >= 5 }
      .keys

  /** Obligatory prayers marked per date (yyyy-MM-dd → 0..5) in an inclusive range. */
  suspend fun countsBetween(context: Context, from: String, to: String): Map<String, Int> =
    PrayerDatabase.getDatabase(context).prayerLogDao().getLogsBetween(from, to)
      .filter { it.status == STATUS_PRAYED }
      .groupBy { it.dateString }
      .mapValues { (_, rows) -> rows.mapNotNull { typeFromHistory(it.prayerName) }.filter { it.isObligatory }.toSet().size }

  fun observeCompletedOn(context: Context, dateKey: String): kotlinx.coroutines.flow.Flow<Set<PrayerType>> =
    PrayerDatabase.getDatabase(context).prayerLogDao().getLogsForDate(dateKey)
      .let { f -> kotlinx.coroutines.flow.flow { f.collect { list ->
        emit(list.filter { it.status == STATUS_PRAYED }.mapNotNull { typeFromHistory(it.prayerName) }.toSet())
      } } }

  /**
   * The "prayer day" starts at Fajr: before today's Fajr it is still yesterday
   * (so Isha prayed after midnight stays on yesterday, and marks reset at Fajr).
   */
  fun currentPrayerDayKey(context: Context, nowMillis: Long = System.currentTimeMillis()): String {
    val loc = SettingsStore.loadLocation(context)
    val occ = com.example.notification.PrayerPlanner.occurrences(loc, SettingsStore.loadSettings(context), nowMillis, -1, 1)
    val lastFajr = occ.lastOrNull { it.type == PrayerType.FAJR && it.timeMillis <= nowMillis }
    return lastFajr?.dateKey ?: com.example.notification.PrayerPlanner.dateKey(nowMillis, com.example.notification.PrayerPlanner.zone(loc))
  }
}
