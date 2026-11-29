package com.example.data.model

/** Prayer choices shared by Adhan and Iqama, with Friday distinct from Dhuhr. */
enum class PrayerAlert(val prayerType: PrayerType, val defaultIqamaMinutes: Int) {
  FAJR(PrayerType.FAJR, 20),
  DHUHR(PrayerType.DHUHR, 15),
  FRIDAY(PrayerType.DHUHR, 15),
  ASR(PrayerType.ASR, 15),
  MAGHRIB(PrayerType.MAGHRIB, 5),
  ISHA(PrayerType.ISHA, 15);

  companion object {
    const val MIN_MINUTES = 1
    const val MAX_MINUTES = 60

    fun forPrayer(type: PrayerType, isFriday: Boolean): PrayerAlert? =
      if (isFriday && type == PrayerType.DHUHR) FRIDAY
      else entries.firstOrNull { it.prayerType == type }
  }
}
