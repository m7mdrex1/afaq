package com.example

import com.example.data.calculator.PrayerTimeCalculator
import com.example.data.model.CalculationSettings
import com.example.data.model.PrayerType
import com.example.data.model.UserLocation
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

/** Reference: athkarapp.com/prayer-times/ar/iraq/baghdad (user-approved source), 22 Sep – 1 Oct 2026. */
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [36])
class IraqTimesTest {
  private val ref = listOf(
    "2026-09-22 4:28 12:00 15:25 18:02 19:17", "2026-09-23 4:28 12:00 15:25 18:01 19:16",
    "2026-09-24 4:29 11:59 15:24 17:59 19:14", "2026-09-25 4:30 11:59 15:23 17:58 19:13",
    "2026-09-26 4:31 11:59 15:22 17:57 19:11", "2026-09-27 4:31 11:58 15:21 17:55 19:10",
    "2026-09-28 4:32 11:58 15:20 17:54 19:09", "2026-09-29 4:33 11:58 15:19 17:52 19:07",
    "2026-09-30 4:33 11:57 15:18 17:51 19:06", "2026-10-01 4:34 11:57 15:17 17:50 19:04"
  )

  @Test fun baghdadMatchesReference() {
    val tz = TimeZone.getTimeZone("Asia/Baghdad")
    val loc = UserLocation("Ghazaliya", "Iraq", 33.335, 44.27, isGps = true, timeZoneId = "Asia/Baghdad")
    val types = listOf(PrayerType.FAJR, PrayerType.DHUHR, PrayerType.ASR, PrayerType.MAGHRIB, PrayerType.ISHA)
    val diffs = mutableListOf<List<Int>>()
    for (row in ref) {
      val p = row.split(" ")
      val (y, m, d) = p[0].split("-").map { it.toInt() }
      val cal = Calendar.getInstance(tz).apply { set(y, m - 1, d, 12, 0, 0) }
      val s = PrayerTimeCalculator.calculateSchedule(loc, CalculationSettings(), cal)
      diffs += types.mapIndexed { i, t ->
        val c = s.prayers.first { it.type == t }.time.apply { timeZone = tz }
        val (h, mm) = p[i + 1].split(":").map { it.toInt() }
        (h * 60 + mm) - (c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE))
      }
    }
    println("IRAQ_DIFFS " + diffs)
    assertTrue("ref − app per prayer must be exact: $diffs", diffs.flatten().all { it == 0 })
  }
}
