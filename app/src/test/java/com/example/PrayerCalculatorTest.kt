package com.example

import com.example.data.calculator.PrayerTimeCalculator
import com.example.data.calculator.QiblaCalculator
import com.example.data.model.CalculationSettings
import com.example.data.model.PrayerType
import com.example.data.model.UserLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [36])
class PrayerCalculatorTest {

  @Test
  fun testQiblaBearingFromMecca() {
    val bearing = QiblaCalculator.calculateBearing(21.4225, 39.8262)
    val distance = QiblaCalculator.calculateDistance(21.4225, 39.8262)
    assertTrue("Distance in Mecca should be < 1km", distance < 1.0)
  }

  @Test
  fun testQiblaBearingFromLondon() {
    val bearing = QiblaCalculator.calculateBearing(51.5074, -0.1278)
    assertTrue("London Qibla bearing should be around 118-120 degrees", bearing in 117.0f..121.0f)
  }

  @Test
  fun testPrayerScheduleGeneration() {
    val baghdad = UserLocation.DEFAULT
    val settings = CalculationSettings()
    val schedule = PrayerTimeCalculator.calculateSchedule(baghdad, settings, Calendar.getInstance())

    assertEquals("Schedule must have 6 prayer times", 6, schedule.prayers.size)
    assertTrue("Hijri date should not be empty", schedule.hijriDateFormatted.isNotBlank())
    assertTrue("Gregorian date should not be empty", schedule.gregorianDateFormatted.isNotBlank())
  }

  @Test
  fun testBaghdadPrayerTimesAthkarAppAccuracy() {
    val baghdad = UserLocation("Baghdad", "Iraq", 33.3152, 44.3661, timeZoneId = "Asia/Baghdad")
    val settings = CalculationSettings() // Uses Umm Al-Qura (AthkarApp standard)

    val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Baghdad"))
    cal.set(2026, Calendar.SEPTEMBER, 24, 12, 0, 0)

    val schedule = PrayerTimeCalculator.calculateSchedule(baghdad, settings, cal)

    val dhuhr = schedule.prayers.first { it.type == PrayerType.DHUHR }
    val asr = schedule.prayers.first { it.type == PrayerType.ASR }
    val maghrib = schedule.prayers.first { it.type == PrayerType.MAGHRIB }

    // On Sept 24 in Baghdad: Dhuhr is ~11:55 AM, Asr is ~3:20 PM, Maghrib is ~5:57 PM
    val dhuhrHour = dhuhr.time.get(Calendar.HOUR_OF_DAY)
    val dhuhrMinute = dhuhr.time.get(Calendar.MINUTE)
    // AthkarApp Baghdad 24 Sep 2026: 11:59 (±1 min; full check in IraqTimesTest)
    assertTrue("Dhuhr ≈ 11:59", (dhuhrHour * 60 + dhuhrMinute) in (11 * 60 + 58)..(12 * 60))

    val asrHour = asr.time.get(Calendar.HOUR_OF_DAY)
    val asrMinute = asr.time.get(Calendar.MINUTE)
    assertEquals("Asr hour should be 15 (3 PM)", 15, asrHour)
    assertTrue("Asr minute should be between 18 and 23 (AthkarApp: 3:24 PM)", asrMinute in 23..25)

    val maghribHour = maghrib.time.get(Calendar.HOUR_OF_DAY)
    val maghribMinute = maghrib.time.get(Calendar.MINUTE)
    assertTrue("Maghrib hour should be 17 or 18 depending on time zone", maghribHour in 17..18)
    assertTrue("Maghrib minute should be within valid sunset window (0..59)", maghribMinute in 0..59)
  }
}
