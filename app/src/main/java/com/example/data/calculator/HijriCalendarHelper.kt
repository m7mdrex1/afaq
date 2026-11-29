package com.example.data.calculator

import java.util.Calendar

data class HijriDate(
  val day: Int,
  val month: Int, // 1..12
  val year: Int,
  val monthNameEnglish: String,
  val monthNameArabic: String,
  val dayOfWeekArabic: String
) {
  val formattedEnglish: String
    get() = "$day $monthNameEnglish $year AH"

  val formattedArabic: String
    get() = "$day $monthNameArabic $year هـ"
}

object HijriCalendarHelper {

  private val HIJRI_MONTHS_EN = arrayOf(
    "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
    "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Sha'ban",
    "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
  )

  private val HIJRI_MONTHS_AR = arrayOf(
    "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
    "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
    "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
  )

  private val DAYS_OF_WEEK_AR = arrayOf(
    "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
  )

  /**
   * Converts a Gregorian calendar date to Hijri date using Kuwaiti algorithm
   * with manual day adjustment (e.g. -2..+2 days for local moon sighting).
   */
  fun fromGregorian(calendar: Calendar, adjustmentDays: Int = 0): HijriDate {
    val cal = calendar.clone() as Calendar
    if (adjustmentDays != 0) {
      cal.add(Calendar.DAY_OF_YEAR, adjustmentDays)
    }

    val day = cal.get(Calendar.DAY_OF_MONTH)
    val month = cal.get(Calendar.MONTH) // 0-based
    val year = cal.get(Calendar.YEAR)
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1=Sunday..7=Saturday

    // Umm al-Qura (the official tabular-astronomical Hijri calendar) via ICU — exact month
    // lengths (29/30), no approximation drift. Local moon sighting is covered by adjustmentDays.
    val ic = android.icu.util.IslamicCalendar(android.icu.util.TimeZone.getTimeZone("UTC"), android.icu.util.ULocale.US)
    ic.calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
    ic.clear()
    val g = android.icu.util.GregorianCalendar(android.icu.util.TimeZone.getTimeZone("UTC"))
    g.clear(); g.set(year, month, day, 12, 0, 0)
    ic.timeInMillis = g.timeInMillis
    val hijriYear = ic.get(android.icu.util.Calendar.YEAR)
    val hijriMonth = ic.get(android.icu.util.Calendar.MONTH) + 1
    val hijriDay = ic.get(android.icu.util.Calendar.DAY_OF_MONTH)

    val monthIndex = hijriMonth - 1
    val monthEn = HIJRI_MONTHS_EN.getOrElse(monthIndex) { "Hijri" }
    val monthAr = HIJRI_MONTHS_AR.getOrElse(monthIndex) { "هجري" }
    val dayAr = DAYS_OF_WEEK_AR.getOrElse(dayOfWeek - 1) { "" }

    return HijriDate(
      day = hijriDay,
      month = hijriMonth,
      year = hijriYear,
      monthNameEnglish = monthEn,
      monthNameArabic = monthAr,
      dayOfWeekArabic = dayAr
    )
  }
}
