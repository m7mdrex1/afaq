package com.example.data.model

import java.util.Calendar

enum class PrayerType(
  val englishName: String,
  val arabicName: String,
  val isObligatory: Boolean,
  val fardRakats: Int,
  val sunnahRawatibAr: String,
  val sunnahRawatibEn: String,
  val sunnahTimingNoteAr: String,
  val sunnahTimingNoteEn: String
) {
  FAJR(
    englishName = "Fajr",
    arabicName = "الفجر",
    isObligatory = true,
    fardRakats = 2,
    sunnahRawatibAr = "سنة الفجر: ركعتان قبل الفريضة (خير من الدنيا وما فيها)",
    sunnahRawatibEn = "2 Sunnah Rak'ahs before Fard (Better than the world & all in it)",
    sunnahTimingNoteAr = "السنة أداؤها في أول وقتها بغلس",
    sunnahTimingNoteEn = "Sunnah to pray at early dawn"
  ),
  SUNRISE(
    englishName = "Sunrise & Duha",
    arabicName = "الشروق والضحى",
    isObligatory = false,
    fardRakats = 0,
    sunnahRawatibAr = "صلاة الضحى: ركعتان إلى ٨ ركعات بعد الشروق بـ ١٥ دقيقة",
    sunnahRawatibEn = "Salat Ad-Duha: 2 to 8 Rak'ahs (15 min after sunrise)",
    sunnahTimingNoteAr = "يبدأ وقت صلاة الضحى من ارتفاع الشمس قيد رمح",
    sunnahTimingNoteEn = "Duha begins when sun rises above horizon"
  ),
  DHUHR(
    englishName = "Dhuhr",
    arabicName = "الظهر",
    isObligatory = true,
    fardRakats = 4,
    sunnahRawatibAr = "السنة الراتبة: ٤ ركعات قبل الظهر وركعتان بعدها",
    sunnahRawatibEn = "4 Sunnah Rak'ahs before + 2 Rak'ahs after",
    sunnahTimingNoteAr = "السنة تعجيلها ويستحب الإبراد في شدة الحر",
    sunnahTimingNoteEn = "Sunnah to pray after zawal, delay slightly if intense heat"
  ),
  ASR(
    englishName = "Asr",
    arabicName = "العصر",
    isObligatory = true,
    fardRakats = 4,
    sunnahRawatibAr = "سنة العصر المستحبة: ٤ ركعات قبل الفريضة",
    sunnahRawatibEn = "4 Recommended Sunnah Rak'ahs before Fard",
    sunnahTimingNoteAr = "أول وقت العصر (ظل الشيء مثله) والمحافظة عليها",
    sunnahTimingNoteEn = "Early Asr time (shadow equals length - Standard Sunnah)"
  ),
  MAGHRIB(
    englishName = "Maghrib",
    arabicName = "المغرب",
    isObligatory = true,
    fardRakats = 3,
    sunnahRawatibAr = "السنة الراتبة: ركعتان مؤكدتان بعد الفريضة",
    sunnahRawatibEn = "2 Confirmed Sunnah Rak'ahs after Fard",
    sunnahTimingNoteAr = "السنة تعجيل المغرب بمجرد مغيب قرص الشمس",
    sunnahTimingNoteEn = "Sunnah to hasten prayer right after sunset"
  ),
  ISHA(
    englishName = "Isha & Witr",
    arabicName = "العشاء والوتر",
    isObligatory = true,
    fardRakats = 4,
    sunnahRawatibAr = "الراتبة: ركعتان بعد العشاء + سنة الوتر (١ أو ٣ ركعات)",
    sunnahRawatibEn = "2 Sunnah Rak'ahs after + Salat al-Witr (1 or 3 Rak'ahs)",
    sunnahTimingNoteAr = "السنة تأخيرها قليلاً ما لم يشق على الناس، وختم الليل بالوتر",
    sunnahTimingNoteEn = "Sunnah to conclude the night with Witr"
  )
}

data class PrayerTime(
  val type: PrayerType,
  val time: Calendar,
  val isPassed: Boolean = false,
  val isCurrent: Boolean = false,
  val isNext: Boolean = false
) {
  /**
   * Always Western digits (Locale.US) so the time never mixes Arabic-Indic digits with "AM/PM"
   * on phones whose system language is Arabic. AM/PM is localized: ص / م in Arabic.
   */
  fun formatTime(is24Hour: Boolean, isArabic: Boolean = false): String {
    val hour = if (is24Hour) {
      String.format(java.util.Locale.US, "%02d", time.get(Calendar.HOUR_OF_DAY))
    } else {
      val h = time.get(Calendar.HOUR)
      if (h == 0) "12" else h.toString()
    }
    val min = String.format(java.util.Locale.US, "%02d", time.get(Calendar.MINUTE))
    val isAm = time.get(Calendar.AM_PM) == Calendar.AM
    val amPm = when {
      is24Hour -> ""
      isArabic -> if (isAm) " ص" else " م"
      else -> if (isAm) " AM" else " PM"
    }
    return "$hour:$min$amPm"
  }
}

data class SunnahWindow(
  val nameAr: String,
  val nameEn: String,
  val startTime: String,
  val endTime: String,
  val descriptionAr: String,
  val descriptionEn: String,
  val rakats: String
)

data class PrayerSchedule(
  val gregorianDateFormatted: String,
  val hijriDateFormatted: String,
  val hijriDateFormattedEn: String = "",
  val gregorianDateFormattedEn: String = "",
  val prayers: List<PrayerTime>,
  val currentPrayer: PrayerTime?,
  val nextPrayer: PrayerTime?,
  val timeUntilNextFormatted: String,
  val progressToNext: Float, // 0.0f to 1.0f progress
  val duhaStartTime: String = "",
  val duhaEndTime: String = "",
  val lastThirdOfNightTime: String = "",
  val midnightTime: String = "",
  val isFriday: Boolean = false,
  val isJumaPrayed: Boolean = false,
  /** Epoch millis of the next prayer (0 when the shown day is not today) — drives the live countdown. */
  val nextTargetMillis: Long = 0L
)
