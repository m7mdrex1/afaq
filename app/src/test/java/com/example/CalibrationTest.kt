package com.example

import com.example.data.sensor.SunPosition
import com.example.ui.components.mosqueDiffMinutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

class CalibrationTest {
  private fun at(h: Int, m: Int) = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m) }

  @Test fun mosqueTimeParsing() {
    assertEquals(-1, mosqueDiffMinutes("4:27", at(4, 28)))
    assertEquals(2, mosqueDiffMinutes("5:59", at(17, 57)))     // 12-hour input for Maghrib
    assertEquals(2, mosqueDiffMinutes("17:59", at(17, 57)))    // 24-hour input
    assertEquals(-2, mosqueDiffMinutes("1154", at(11, 56)))
    assertEquals(3, mosqueDiffMinutes("12:02", at(11, 59)))
    assertNull(mosqueDiffMinutes("9:00", at(4, 28)))           // absurd → ignored
    assertNull(mosqueDiffMinutes("", at(4, 28)))
  }

  /** Baghdad, 2026-09-26: sun at local noon is due south (~180°) and ~43° high (NOAA). */
  @Test fun sunPositionBaghdad() {
    val c = Calendar.getInstance(TimeZone.getTimeZone("Asia/Baghdad")).apply {
      clear(); set(2026, Calendar.SEPTEMBER, 26, 11, 53)
    }
    val p = SunPosition.at(c.timeInMillis, 33.3152, 44.3661)
    assertTrue("az ${p.azimuth}", abs(p.azimuth - 180.0) < 3.0)
    assertTrue("alt ${p.altitude}", abs(p.altitude - 55.4) < 1.5)
    val morning = SunPosition.at(c.timeInMillis - 4 * 3600_000L, 33.3152, 44.3661)
    assertTrue("morning sun in the east-southeast ${morning.azimuth}", morning.azimuth in 95.0..130.0)
  }
}
