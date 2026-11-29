package com.example

import com.example.data.sensor.CompassFusion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Simulated phone in Baghdad (field ≈ 45 µT, dip ≈ 50°) feeding the pure fusion engine. */
class CompassSessionTest {
  private val bH = 29.0; private val bV = 34.5
  private fun fusion(gyro: Boolean = true) = CompassFusion().apply {
    expectedFieldUt = 45.3; expectedDipDeg = 49.9; setGyroAvailable(gyro); repeat(6) { onGravity(0f, 0f, 9.81f, false) }
  }
  private fun mag(f: CompassFusion, h: Double, t: Long, noiseDeg: Double = 0.0, scale: Double = 1.0, rnd: Random = Random(1)) {
    val r = Math.toRadians(h + (rnd.nextDouble() * 2 - 1) * noiseDeg)
    f.onMagnetic((-bH * sin(r) * scale).toFloat(), (bH * cos(r) * scale).toFloat(), (-bV * scale).toFloat(), t)
  }
  private fun d(a: Double, b: Double) = abs(CompassFusion.angDiff(a, b))

  @Test fun `flat phone gives the true magnetic heading`() {
    val f = fusion()
    for (i in 0..200) mag(f, 70.0, i * 20_000_000L)
    assertTrue(f.output().ready)
    assertEquals(70.0, f.output().headingDeg, 0.5)
    assertEquals(CompassFusion.Quality.GOOD, f.output().quality)
  }

  @Test fun `needle is steady despite magnetometer noise`() {
    val f = fusion(); val rnd = Random(7)
    val outs = mutableListOf<Double>()
    for (i in 0..600) {
      val t = i * 10_000_000L
      f.onGyro(0f, 0f, 0f, t)
      if (i % 2 == 0) mag(f, 120.0, t, noiseDeg = 4.0, rnd = rnd)
      if (i > 300) outs += f.output().headingDeg
    }
    val spread = outs.maxOf { it } - outs.minOf { it }
    assertTrue("spread $spread", spread < 1.2)
    assertTrue(d(outs.last(), 120.0) < 1.0)
  }

  @Test fun `fast turn is followed instantly by the gyroscope`() {
    val f = fusion()
    for (i in 0..100) { f.onGyro(0f, 0f, 0f, i * 10_000_000L); mag(f, 0.0, i * 10_000_000L) }
    // turn clockwise 180° in 1 s (≈ π rad/s about -up)
    var worst = 0.0
    for (i in 1..100) {
      val t = (100 + i) * 10_000_000L
      val h = 1.8 * i
      f.onGyro(0f, 0f, (-Math.PI).toFloat(), t)
      mag(f, h, t)
      worst = maxOf(worst, d(f.output().headingDeg, h))
    }
    assertTrue("lag $worst°", worst < 4.0)
  }

  @Test fun `metal nearby does not drag the needle and is reported`() {
    val f = fusion()
    for (i in 0..300) { f.onGyro(0f, 0f, 0f, i * 10_000_000L); mag(f, 40.0, i * 10_000_000L) }
    for (i in 301..500) { // 2 s next to a laptop: strong field pointing elsewhere
      f.onGyro(0f, 0f, 0f, i * 10_000_000L); mag(f, 160.0, i * 10_000_000L, scale = 2.0)
    }
    assertTrue("held ${f.output().headingDeg}", d(f.output().headingDeg, 40.0) < 4.0)
    assertEquals(CompassFusion.Quality.DISTURBED, f.output().quality)
  }

  @Test fun `gyroscope drift is removed by the magnetometer`() {
    val f = fusion()
    val bias = Math.toRadians(2.0).toFloat() // 2°/s bias — a bad gyro
    for (i in 0..3000) { val t = i * 10_000_000L; f.onGyro(0f, 0f, bias, t); if (i % 2 == 0) mag(f, 250.0, t) }
    assertTrue("drifted to ${f.output().headingDeg}", d(f.output().headingDeg, 250.0) < 3.0)
  }

  @Test fun `phones without gyroscope still settle and track`() {
    val f = fusion(gyro = false); val rnd = Random(3)
    for (i in 0..300) mag(f, 300.0, i * 20_000_000L, noiseDeg = 3.0, rnd = rnd)
    assertTrue(d(f.output().headingDeg, 300.0) < 1.5)
    for (i in 301..400) mag(f, 20.0, i * 20_000_000L)
    assertTrue(d(f.output().headingDeg, 20.0) < 2.0)
  }

  @Test fun `upright phone reads the direction of its back`() {
    val f = CompassFusion().apply { expectedFieldUt = 45.3; expectedDipDeg = 49.9; repeat(6) { onGravity(0f, 9.81f, 0f, false) } }
    // upright portrait, back (−Z) facing heading h: device X = east-rotated, device Z = −back
    val h = Math.toRadians(135.0)
    val fx = -bH * sin(h) ; val back = bH * cos(h)
    // world→device: X=(cos h,−sin h,0), Y=up, Z=−(sin h, cos h, 0)
    val mx = (0 * cos(h) + bH * -sin(h)); val my = -bV; val mz = -(0 * sin(h) + bH * cos(h))
    f.onMagnetic(mx.toFloat(), my.toFloat(), mz.toFloat(), 1L)
    assertEquals(135.0, f.output().headingDeg, 0.5)
    assertTrue(fx.isFinite() && back.isFinite())
  }

  @Test fun `reopening with stale gravity samples does not lock a wrong heading`() {
    val f = fusion()
    for (i in 0..200) { f.onGyro(0f, 0f, 0f, i * 10_000_000L); mag(f, 90.0, i * 10_000_000L) }
    f.reset(); f.setGyroAvailable(true)
    // sensor re-registered: first gravity samples are stale (phone "tilted 40°") …
    repeat(4) { f.onGravity(0f, 6.3f, 7.5f, false) }
    // … then correct (flat)
    var t = 3_000_000_000L
    repeat(10) { f.onGravity(0f, 0f, 9.81f, false) }
    for (i in 0..250) { t += 10_000_000L; f.onGyro(0f, 0f, 0f, t); mag(f, 90.0, t) }
    assertTrue("got ${f.output().headingDeg}", d(f.output().headingDeg, 90.0) < 1.5)
  }

  @Test fun `persistent disagreement re-locks instead of staying 30 degrees off`() {
    val f = fusion()
    for (i in 0..300) { f.onGyro(0f, 0f, 0f, i * 10_000_000L); mag(f, 10.0, i * 10_000_000L) }
    // environment changes for good (another room / phone recalibrated): field now 30° different and a bit stronger
    for (i in 301..1300) { f.onGyro(0f, 0f, 0f, i * 10_000_000L); mag(f, 40.0, i * 10_000_000L, scale = 1.5) }
    assertTrue("stuck at ${f.output().headingDeg}", d(f.output().headingDeg, 40.0) < 2.0)
  }
}
