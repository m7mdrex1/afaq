package com.example.data.calculator

import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.SunnahTimes
import com.batoulapps.adhan.data.DateComponents
import com.example.data.model.CalculationSettings
import com.example.data.model.PrayerSchedule
import com.example.data.model.PrayerTime
import com.example.data.model.PrayerType
import com.example.data.model.UserLocation
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object PrayerTimeCalculator {
  var IRAQ_FAJR_ANGLE = 18.0
  var IRAQ_ISHA_ANGLE = 17.0
  var IRAQ_DHUHR_MIN = 5
  var IRAQ_ASR_MIN = 3
  var IRAQ_MAGHRIB_MIN = 2
  /** Per-prayer sub-minute margin (s): Fajr, Dhuhr, Asr, Maghrib, Isha. */
  var IRAQ_SHIFT_SEC = intArrayOf(9, -6, 22, 35, -13)

  /**
   * Official Iraqi timetables are published per city (city centre), and every mosque in the city
   * follows them. A GPS fix in, e.g., Ghazaliya is ~10 km west of Baghdad's centre → the pure
   * astronomical times are ~30 s later, which after minute rounding shows 1 minute off the
   * timetable. So with the Iraq method we compute for the nearest Iraqi city centre (≤ 60 km).
   */
  fun cityTimetableLocation(loc: UserLocation): UserLocation {
    val best = UserLocation.PRESET_CITIES.filter { it.countryName == "Iraq" }
      .minByOrNull { distKm(loc.latitude, loc.longitude, it.latitude, it.longitude) } ?: return loc
    return if (distKm(loc.latitude, loc.longitude, best.latitude, best.longitude) <= 60.0) best else loc
  }

  private fun distKm(a: Double, b: Double, c: Double, d: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(c - a); val dLon = Math.toRadians(d - b)
    val h = Math.sin(dLat / 2).let { it * it } + Math.cos(Math.toRadians(a)) * Math.cos(Math.toRadians(c)) * Math.sin(dLon / 2).let { it * it }
    return 2 * r * Math.asin(Math.sqrt(h))
  }

  fun calculateSchedule(
    location: UserLocation,
    settings: CalculationSettings,
    targetDate: Calendar = Calendar.getInstance(),
    isJumaPrayed: Boolean = false
  ): PrayerSchedule {
    val tz = try {
      TimeZone.getTimeZone(location.timeZoneId)
    } catch (_: Exception) {
      TimeZone.getDefault()
    }

    val cal = targetDate.clone() as Calendar
    cal.timeZone = tz

    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val isFriday = cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY

    val calcLoc = if (settings.method == com.example.data.model.CalculationMethod.IRAQ_SUNNI && location.isGps) cityTimetableLocation(location) else location
    val coordinates = Coordinates(calcLoc.latitude, calcLoc.longitude)
    val dateComponents = DateComponents(year, month, day)

    val params = if (settings.method == com.example.data.model.CalculationMethod.IRAQ_SUNNI) {
      // Iraq (Baghdad, locally approved timetable): Fajr 18°, Isha 17°, fitted to the published
      // Baghdad times (athkarapp.com, Sep–Oct 2026) within ±1 minute — see IraqTimesTest.
      com.batoulapps.adhan.CalculationParameters(IRAQ_FAJR_ANGLE, IRAQ_ISHA_ANGLE)
    } else settings.method.parameters()
    params.madhab = settings.juristicMethod.adhanMadhab
    params.highLatitudeRule = settings.highLatitudeRule.adhanRule

    // Apply official Iraq Sunni Diwan baseline rules + manual adjustments
    val isIraq = settings.method == com.example.data.model.CalculationMethod.IRAQ_SUNNI
    val iraqDhuhrBase = if (isIraq) IRAQ_DHUHR_MIN else 0
    val iraqMaghribBase = if (isIraq) IRAQ_MAGHRIB_MIN else 0
    val iraqAsrBase = if (isIraq) IRAQ_ASR_MIN else 0

    params.adjustments.fajr = settings.fajrOffsetMinutes
    params.adjustments.dhuhr = iraqDhuhrBase + settings.dhuhrOffsetMinutes
    params.adjustments.asr = iraqAsrBase + settings.asrOffsetMinutes
    params.adjustments.maghrib = iraqMaghribBase + settings.maghribOffsetMinutes
    params.adjustments.isha = settings.ishaOffsetMinutes

    val adhanTimes = PrayerTimes(coordinates, dateComponents, params)

    fun dateToCalendar(date: Date): Calendar {
      val c = Calendar.getInstance(tz)
      c.time = date
      return c
    }

    // Iraq timetable: each prayer carries a small fixed "seconds" safety margin before minute
    // rounding (fitted: all 50 reference times of athkarapp.com match exactly — IraqTimesTest).
    // Adhan only takes whole-minute adjustments, so the margin is applied as an equivalent
    // longitude shift (1 s = 1/240°) in a separate computation per prayer.
    fun shifted(sec: Int): PrayerTimes =
      if (!isIraq || sec == 0) adhanTimes
      else PrayerTimes(Coordinates(calcLoc.latitude, calcLoc.longitude - sec / 240.0), dateComponents, params)
    val fajrCal = dateToCalendar(shifted(IRAQ_SHIFT_SEC[0]).fajr)
    val sunriseCal = dateToCalendar(adhanTimes.sunrise)
    val dhuhrCal = dateToCalendar(shifted(IRAQ_SHIFT_SEC[1]).dhuhr)
    val asrCal = dateToCalendar(shifted(IRAQ_SHIFT_SEC[2]).asr)
    val maghribCal = dateToCalendar(shifted(IRAQ_SHIFT_SEC[3]).maghrib)
    val ishaCal = dateToCalendar(shifted(IRAQ_SHIFT_SEC[4]).isha)

    // Sunnah Times: Midnight & Last Third (Tahajjud)
    val sunnahTimes = SunnahTimes(adhanTimes)
    val midnightCal = dateToCalendar(sunnahTimes.middleOfTheNight)
    val lastThirdCal = dateToCalendar(sunnahTimes.lastThirdOfTheNight)

    // Duha window: from 15 min after sunrise until 15 min before Dhuhr
    val duhaStartCal = (sunriseCal.clone() as Calendar).apply { add(Calendar.MINUTE, 15) }
    val duhaEndCal = (dhuhrCal.clone() as Calendar).apply { add(Calendar.MINUTE, -15) }

    fun formatCalTime(c: Calendar): String {
      val hour = if (settings.is24HourFormat) {
        String.format(Locale.US, "%02d", c.get(Calendar.HOUR_OF_DAY))
      } else {
        val h = c.get(Calendar.HOUR)
        if (h == 0) "12" else h.toString()
      }
      val min = String.format(Locale.US, "%02d", c.get(Calendar.MINUTE))
      val amPm = if (settings.is24HourFormat) "" else if (c.get(Calendar.AM_PM) == Calendar.AM) " AM" else " PM"
      return "$hour:$min$amPm"
    }

    val now = Calendar.getInstance(tz)
    val isToday = now.get(Calendar.YEAR) == year &&
        now.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR)

    val prayerListRaw = listOf(
      PrayerType.FAJR to fajrCal,
      PrayerType.SUNRISE to sunriseCal,
      PrayerType.DHUHR to dhuhrCal,
      PrayerType.ASR to asrCal,
      PrayerType.MAGHRIB to maghribCal,
      PrayerType.ISHA to ishaCal
    )

    // Determine current prayer and next prayer
    var currentPrayerIndex = -1
    var nextPrayerIndex = -1

    if (isToday) {
      for (i in prayerListRaw.indices) {
        val pTime = prayerListRaw[i].second
        if (now.before(pTime)) {
          nextPrayerIndex = i
          break
        }
      }

      if (nextPrayerIndex == -1) {
        currentPrayerIndex = 5 // Isha
        nextPrayerIndex = 0    // Tomorrow Fajr
      } else {
        currentPrayerIndex = if (nextPrayerIndex > 0) nextPrayerIndex - 1 else 5
      }
    } else if (now.after(cal)) {
      currentPrayerIndex = 5
      nextPrayerIndex = -1
    } else {
      nextPrayerIndex = 0
      currentPrayerIndex = -1
    }

    val prayers = prayerListRaw.mapIndexed { index, pair ->
      val pCal = pair.second
      val isPassed = isToday && now.after(pCal)
      val isCurrent = isToday && index == currentPrayerIndex
      val isNext = isToday && index == nextPrayerIndex
      PrayerTime(
        type = pair.first,
        time = pCal,
        isPassed = isPassed,
        isCurrent = isCurrent,
        isNext = isNext
      )
    }

    // Time until next prayer
    val timeUntilNext: Long
    var nextTarget = 0L
    val nextPrayerTime: PrayerTime?
    val currentPrayerTime: PrayerTime? = if (currentPrayerIndex in prayers.indices) prayers[currentPrayerIndex] else null

    if (isToday && nextPrayerIndex != -1) {
      nextPrayerTime = prayers[nextPrayerIndex]
      val targetMillis = if (nextPrayerIndex == 0 && now.after(prayers.last().time)) {
        // Next Fajr is tomorrow
        fajrCal.timeInMillis + 24 * 3600 * 1000
      } else {
        nextPrayerTime.time.timeInMillis
      }
      nextTarget = targetMillis
      timeUntilNext = (targetMillis - now.timeInMillis).coerceAtLeast(0L)
    } else {
      nextPrayerTime = prayers.firstOrNull { it.isNext }
      timeUntilNext = 0L
    }

    val hoursLeft = timeUntilNext / 3600000L
    val minutesLeft = (timeUntilNext % 3600000L) / 60000L
    val secondsLeft = (timeUntilNext % 60000L) / 1000L
    val timeUntilFormatted = if (hoursLeft > 0) {
      String.format(Locale.US, "%d:%02d:%02d", hoursLeft, minutesLeft, secondsLeft)
    } else {
      String.format(Locale.US, "%02d:%02d", minutesLeft, secondsLeft)
    }

    var progress = 0.5f
    if (currentPrayerTime != null && nextPrayerTime != null) {
      val start = currentPrayerTime.time.timeInMillis
      val end = nextPrayerTime.time.timeInMillis
      val totalWindow = (end - start).coerceAtLeast(1L)
      val elapsed = (now.timeInMillis - start).coerceAtLeast(0L)
      progress = (elapsed.toFloat() / totalWindow.toFloat()).coerceIn(0f, 1f)
    }

    // Arabic with Western digits ("ar-u-nu-latn") / English — never the phone's mixed default.
    val gregorianDateFormatted = SimpleDateFormat("EEEE، d MMMM yyyy", Locale.forLanguageTag("ar-IQ-u-nu-latn")).format(cal.time)
    val gregorianDateFormattedEn = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US).format(cal.time)

    val hijri = HijriCalendarHelper.fromGregorian(cal, settings.hijriAdjustmentDays)
    val hijriDateFormatted = "${hijri.dayOfWeekArabic}، ${hijri.day} ${hijri.monthNameArabic} ${hijri.year} هـ"
    val hijriDateFormattedEn = SimpleDateFormat("EEEE", Locale.US).format(cal.time) +
      ", ${hijri.day} ${hijri.monthNameEnglish} ${hijri.year} AH"

    return PrayerSchedule(
      gregorianDateFormatted = gregorianDateFormatted,
      hijriDateFormatted = hijriDateFormatted,
      hijriDateFormattedEn = hijriDateFormattedEn,
      gregorianDateFormattedEn = gregorianDateFormattedEn,
      prayers = prayers,
      currentPrayer = currentPrayerTime,
      nextPrayer = nextPrayerTime,
      timeUntilNextFormatted = timeUntilFormatted,
      nextTargetMillis = nextTarget,
      progressToNext = progress,
      duhaStartTime = formatCalTime(duhaStartCal),
      duhaEndTime = formatCalTime(duhaEndCal),
      lastThirdOfNightTime = formatCalTime(lastThirdCal),
      midnightTime = formatCalTime(midnightCal),
      isFriday = isFriday,
      isJumaPrayed = isJumaPrayed
    )
  }
}
