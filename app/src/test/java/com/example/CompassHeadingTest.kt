package com.example

import com.example.data.sensor.CompassSensorManager
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

/**
 * Builds the device→world rotation matrix for a phone whose top/back faces [heading] (deg from
 * North) and which is tilted up from flat by [pitch] degrees (0 = flat, 90 = upright), then checks
 * the computed heading is the same at every tilt.
 */
class CompassHeadingTest {
  private fun matrix(heading: Double, pitch: Double): FloatArray {
    val h = Math.toRadians(heading); val p = Math.toRadians(pitch)
    // forward (horizontal) and right unit vectors in world (E, N, U)
    val fwd = doubleArrayOf(sin(h), cos(h), 0.0)
    val right = doubleArrayOf(cos(h), -sin(h), 0.0)
    val up = doubleArrayOf(0.0, 0.0, 1.0)
    // device axes in world: X = right, Y = fwd·cos p + up·sin p, Z = up·cos p − fwd·sin p
    val y = DoubleArray(3) { fwd[it] * cos(p) + up[it] * sin(p) }
    val z = DoubleArray(3) { up[it] * cos(p) - fwd[it] * sin(p) }
    // row-major R where column j = device axis j in world
    return FloatArray(9) { i ->
      val row = i / 3; val col = i % 3
      (when (col) { 0 -> right[row]; 1 -> y[row]; else -> z[row] }).toFloat()
    }
  }

  private fun near(expected: Double, actual: Float?) {
    val d = ((actual!! - expected) % 360 + 540) % 360 - 180
    assertEquals("expected $expected got $actual", 0.0, d, 0.5)
  }

  @Test fun `same heading flat, tilted and upright`() {
    for (heading in listOf(0.0, 45.0, 90.0, 135.0, 210.0, 293.0, 359.0)) {
      for (pitch in listOf(0.0, 15.0, 30.0, 45.0, 60.0, 75.0, 85.0, 89.0, 90.0)) {
        near(heading, CompassSensorManager.headingDegrees(matrix(heading, pitch)))
      }
    }
  }

  @Test fun `heading changes continuously while tilting - no jump at vertical`() {
    var prev = CompassSensorManager.headingDegrees(matrix(120.0, 0.0))!!
    var p = 0.0
    while (p <= 95.0) {
      val cur = CompassSensorManager.headingDegrees(matrix(120.0, p))!!
      val jump = ((cur - prev) % 360 + 540) % 360 - 180
      assertEquals(0.0, jump.toDouble(), 0.5)
      prev = cur; p += 0.5
    }
  }
}
