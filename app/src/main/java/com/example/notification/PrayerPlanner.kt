package com.example.notification

import com.example.data.calculator.PrayerTimeCalculator
import com.example.data.model.CalculationSettings
import com.example.data.model.PrayerAlert
import com.example.data.model.PrayerType
import com.example.data.model.UserLocation
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Pure planning logic (no Android framework calls) so it can be unit-tested.
 *
 * All times come from the app's existing [PrayerTimeCalculator]; nothing here re-implements
 * prayer-time math.
 */
object PrayerPlanner {

  const val REMINDER_LEAD_MS = 10 * 60 * 1000L
  const val RETRY_DELAY_MS = 5 * 60 * 1000L

  /** Alarms delivered later than this (phone off, Doze deferral…) are treated as obsolete. */
  const val MAX_LATE_MS = 15 * 60 * 1000L

  /** Tolerance when validating that a fired alarm still matches the freshly computed time. */
  const val MATCH_TOLERANCE_MS = 90 * 1000L
  const val IQAMA_MAX_LATE_MS = 2 * 60 * 1000L

  private val OBLIGATORY = listOf(
    PrayerType.FAJR, PrayerType.DHUHR, PrayerType.ASR, PrayerType.MAGHRIB, PrayerType.ISHA
  )

  /** One concrete prayer on one calendar date (date = the day the prayer belongs to in prayer history). */
  data class Occurrence(val type: PrayerType, val dateKey: String, val timeMillis: Long) {
    val key: String get() = "$dateKey|${type.name}"
  }

  data class IqamaPlan(val prayer: Occurrence, val triggerMillis: Long, val cutoffMillis: Long)

  data class ReminderPlan(
    /** The prayer we ask about ("Did you pray Dhuhr?"). */
    val previous: Occurrence,
    /** The prayer whose Adhan follows; retries must stay strictly before it. */
    val next: Occurrence,
    val triggerMillis: Long
  )

  fun zone(location: UserLocation): TimeZone =
    TimeZone.getTimeZone(location.timeZoneId).takeIf { it.id == location.timeZoneId }
      ?: TimeZone.getDefault()

  fun dateKey(millis: Long, tz: TimeZone): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }.format(millis)

  /**
   * Obligatory prayers from [fromDayOffset] to [toDayOffset] days around [nowMillis], chronological.
   * Isha of day D keeps D as its date even though its reminder fires before Fajr of D+1 — this
   * matches the app's date-keyed prayer history (`prayer_logs.dateString`).
   */
  fun occurrences(
    location: UserLocation,
    settings: CalculationSettings,
    nowMillis: Long,
    fromDayOffset: Int = -1,
    toDayOffset: Int = 2,
    includeSunrise: Boolean = false
  ): List<Occurrence> {
    val tz = zone(location)
    val out = ArrayList<Occurrence>()
    for (offset in fromDayOffset..toDayOffset) {
      val day = Calendar.getInstance(tz).apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_YEAR, offset)
        set(Calendar.HOUR_OF_DAY, 12) // noon avoids DST-edge date shifts
        set(Calendar.MINUTE, 0)
      }
      val key = dateKey(day.timeInMillis, tz)
      val schedule = PrayerTimeCalculator.calculateSchedule(location, settings, day)
      schedule.prayers
        .filter { it.type in OBLIGATORY || (includeSunrise && it.type == PrayerType.SUNRISE) }
        .forEach {
          // The calculator's Calendars can carry stray seconds/ms from "now"; prayer times are
          // minute-precision, so normalise to the whole minute (keeps comparisons deterministic).
          val t = it.time.timeInMillis
          out += Occurrence(it.type, key, t - Math.floorMod(t, 60_000L))
        }
    }
    return out.sortedBy { it.timeMillis }
  }

  /** Next prayer (strictly after now) whose notification is enabled, or null if all are disabled. */
  fun nextAdhan(location: UserLocation, settings: CalculationSettings, nowMillis: Long): Occurrence? =
    occurrences(location, settings, nowMillis, 0, 2).firstOrNull {
      it.timeMillis > nowMillis && (settings.notificationsEnabled[it.type] ?: true)
    }

  fun nextIqama(
    location: UserLocation,
    settings: CalculationSettings,
    afterMillis: Long,
    delivered: Set<String> = emptySet()
  ): IqamaPlan? {
    if (!settings.iqamaEnabled) return null
    val times = occurrences(location, settings, afterMillis, includeSunrise = true)
    for ((prayer, next) in times.zipWithNext()) {
      if (settings.notificationsEnabled[prayer.type] == false || prayer.key in delivered) continue
      val isFriday = com.example.data.PrayerTracking.historyName(prayer.type, prayer.dateKey) == "JUMA"
      val slot = PrayerAlert.forPrayer(prayer.type, isFriday) ?: continue
      val trigger = prayer.timeMillis + settings.iqamaDelay(slot) * 60_000L
      if (trigger > afterMillis && trigger < next.timeMillis) return IqamaPlan(prayer, trigger, next.timeMillis)
    }
    return null
  }

  /** The earliest "did you pray X?" reminder (10 min before the following prayer) still in the future. */
  fun nextReminder(location: UserLocation, settings: CalculationSettings, nowMillis: Long): ReminderPlan? {
    if (!settings.preAdhanReminderEnabled) return null
    val list = occurrences(location, settings, nowMillis, -1, 2)
    for (i in 0 until list.size - 1) {
      val prev = list[i]
      val next = list[i + 1]
      val trigger = next.timeMillis - REMINDER_LEAD_MS
      // Must be after the previous prayer started, and in the future.
      if (trigger > nowMillis && trigger > prev.timeMillis) return ReminderPlan(prev, next, trigger)
    }
    return null
  }

  /** The prayer that follows [previous] (used to re-validate a reminder/retry at fire time). */
  fun followingPrayer(
    location: UserLocation,
    settings: CalculationSettings,
    previous: Occurrence,
    nowMillis: Long
  ): Occurrence? {
    val list = occurrences(location, settings, nowMillis, -2, 2)
    val idx = list.indexOfFirst { it.key == previous.key }
    return if (idx >= 0 && idx + 1 < list.size) list[idx + 1] else null
  }

  /** Fresh time for a given prayer key, or null if not in range. */
  fun freshOccurrence(
    location: UserLocation,
    settings: CalculationSettings,
    key: String,
    nowMillis: Long
  ): Occurrence? = occurrences(location, settings, nowMillis, -2, 2).firstOrNull { it.key == key }

  /** Retry rule: only if `retryTime < nextPrayerTime`. */
  fun retryTimeOrNull(pressedAtMillis: Long, nextPrayerMillis: Long): Long? {
    val retry = pressedAtMillis + RETRY_DELAY_MS
    return if (retry < nextPrayerMillis) retry else null
  }

  /** Next local midnight (+1 min) — a cheap daily safety resync of the whole schedule. */
  fun nextMidnightResync(location: UserLocation, nowMillis: Long): Long =
    Calendar.getInstance(zone(location)).apply {
      timeInMillis = nowMillis
      add(Calendar.DAY_OF_YEAR, 1)
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 1)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
