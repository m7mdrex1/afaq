package com.example.data.sensor

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Afaq compass engine (v15) — pure math, no Android, fully unit-tested.
 *
 * Instead of trusting each manufacturer's fused ROTATION_VECTOR (which behaves differently on
 * Xiaomi / Samsung / Oppo… : wrong start after reopening, slow convergence, drift), the app does
 * its own sensor fusion from the three raw sensors every Android phone has, so it behaves the
 * same everywhere:
 *
 *  1. Gravity (tilt) + magnetometer → tilt-compensated ABSOLUTE heading (noisy, disturbed by metal).
 *  2. Gyroscope → heading CHANGE (smooth, instant, not disturbed by metal, but drifts slowly).
 *  3. Complementary filter: the gyro moves the needle; the magnetometer pulls it to the true
 *     direction — fast right after start, gently afterwards, and almost not at all while the
 *     magnetic field is disturbed (field strength / dip angle far from the Earth's expected
 *     values at the user's location). A persistent large error re-snaps quickly.
 *  4. Phones without a gyroscope: adaptive low-pass on the magnetic heading.
 *
 * Heading = horizontal direction of (+Y) + (−Z): the top of the phone when flat, the back of the
 * phone when upright — continuous at every tilt, no gimbal jump.
 */
class CompassFusion {

  enum class Quality { GOOD, LOW, DISTURBED }

  data class Output(val headingDeg: Double, val quality: Quality, val ready: Boolean)

  // expected Earth field at the user's location (µT, degrees). 0 = unknown → broad limits.
  var expectedFieldUt = 0.0
  var expectedDipDeg = Double.NaN

  private val g = DoubleArray(3)
  private var hasGravity = false
  private var hasGyro = false

  private var heading = 0.0
  private var ready = false
  private var firstFixNs = 0L
  private var lastMagNs = 0L
  private var lastGyroNs = 0L
  private var bigErrSinceNs = 0L
  private var untrustedSinceNs = 0L
  private var disturbed = false
  var sensorAccuracy = 3
  /** Learned gyroscope bias about the vertical axis (deg/s) — cheap gyros drift. */
  private var gyroBiasDegS = 0.0

  fun reset() {
    hasGravity = false; ready = false; gravitySamples = 0; gyroBiasDegS = 0.0; firstFixNs = 0L; lastMagNs = 0L; lastGyroNs = 0L
    bigErrSinceNs = 0L; untrustedSinceNs = 0L; disturbed = false
  }

  fun setGyroAvailable(available: Boolean) { hasGyro = available }

  /** Gravity / accelerometer in device axes (already remapped for screen rotation). */
  private var gravitySamples = 0

  fun onGravity(x: Float, y: Float, z: Float, lowPass: Boolean) {
    gravitySamples++
    if (!hasGravity || !lowPass) {
      g[0] = x.toDouble(); g[1] = y.toDouble(); g[2] = z.toDouble(); hasGravity = true
    } else { // raw accelerometer: remove hand shake
      val a = 0.15
      g[0] += (x - g[0]) * a; g[1] += (y - g[1]) * a; g[2] += (z - g[2]) * a
    }
  }

  /** Gyroscope rad/s in device axes. Returns true when the heading changed. */
  fun onGyro(x: Float, y: Float, z: Float, tNs: Long): Boolean {
    if (!hasGravity || !ready) { lastGyroNs = tNs; return false }
    val dt = if (lastGyroNs == 0L) 0.0 else ((tNs - lastGyroNs).coerceIn(0L, 100_000_000L)) / 1e9
    lastGyroNs = tNs
    val gn = norm(g); if (gn < 1e-3) return false
    // rotation rate about the world "up" axis (gravity reading points up): + = counter-clockwise
    val wUp = (x * g[0] + y * g[1] + z * g[2]) / gn
    heading = wrap(heading - (Math.toDegrees(wUp) - gyroBiasDegS) * dt)
    return true
  }

  /** Magnetometer µT in device axes. Returns true when the heading changed. */
  fun onMagnetic(x: Float, y: Float, z: Float, tNs: Long): Boolean {
    // TYPE_GRAVITY restarts its own filter when re-registered: its first samples can be stale
    // (wrong tilt → heading off by tens of degrees on reopen). Wait for a few fresh samples.
    if (!hasGravity || gravitySamples < 6) return false
    val m = doubleArrayOf(x.toDouble(), y.toDouble(), z.toDouble())
    val magHeading = headingFrom(g, m) ?: return false

    // Is this reading trustworthy? (Earth's field has a known strength and dip angle.)
    val field = norm(m)
    val fieldOk = if (expectedFieldUt > 0) abs(field - expectedFieldUt) <= expectedFieldUt * 0.35 else field in 20.0..75.0
    val dip = dipDeg(g, m)
    val dipOk = expectedDipDeg.isNaN() || dip.isNaN() || abs(dip - expectedDipDeg) <= 25.0
    val trusted = fieldOk && dipOk
    if (trusted) untrustedSinceNs = 0L else if (untrustedSinceNs == 0L) untrustedSinceNs = tNs
    disturbed = untrustedSinceNs != 0L && tNs - untrustedSinceNs > 700_000_000L

    if (!ready) {
      heading = magHeading; ready = true; firstFixNs = tNs; lastMagNs = tNs
      return true
    }
    val dt = ((tNs - lastMagNs).coerceIn(1_000_000L, 300_000_000L)) / 1e9
    lastMagNs = tNs
    val err = angDiff(magHeading, heading)
    val sinceStart = tNs - firstFixNs

    val tau: Double = if (hasGyro) {
      if (abs(err) > 20) { if (bigErrSinceNs == 0L) bigErrSinceNs = tNs } else bigErrSinceNs = 0L
      when {
        sinceStart < 2_000_000_000L -> 0.15                       // settle right after opening
        // brief disturbance (passing metal): hold on the gyroscope for up to 3 s
        !trusted && tNs - untrustedSinceNs < 3_000_000_000L -> return true
        // a disagreement that PERSISTS is not "passing metal" — it is the new truth
        // (phone recalibrated, different room, gyro drift): re-lock quickly, never stay wrong
        bigErrSinceNs != 0L && tNs - bigErrSinceNs > 1_500_000_000L -> 0.3
        !trusted -> 1.5
        abs(err) < 5 -> 2.5                                        // still: filter noise hard
        else -> 1.0
      }
    } else {
      // no gyroscope: steady when still, responsive when turning
      val k = ((abs(err) - 1.5) / 12.0).coerceIn(0.0, 1.0)
      val calm = if (trusted) 0.45 else 1.2
      calm + (0.09 - calm) * k
    }
    heading = wrap(heading + err * (1.0 - exp(-dt / tau)))
    if (hasGyro && trusted && sinceStart > 1_200_000_000L) {
      gyroBiasDegS = (gyroBiasDegS + err * 0.12 * dt).coerceIn(-6.0, 6.0)
    }
    return true
  }

  fun output(): Output = Output(
    heading, when {
      disturbed -> Quality.DISTURBED
      sensorAccuracy <= 1 -> Quality.LOW
      else -> Quality.GOOD
    }, ready
  )

  companion object {
    fun wrap(d: Double) = ((d % 360.0) + 360.0) % 360.0
    fun angDiff(a: Double, b: Double) = ((a - b) % 360.0 + 540.0) % 360.0 - 180.0
    private fun norm(v: DoubleArray) = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])

    /**
     * Tilt-compensated heading (degrees from magnetic North, clockwise) of the (+Y)+(−Z)
     * direction. Same math as SensorManager.getRotationMatrix: H = M × G (east), N = G × H.
     */
    fun headingFrom(gv: DoubleArray, mv: DoubleArray): Double? {
      val hx = mv[1] * gv[2] - mv[2] * gv[1]
      val hy = mv[2] * gv[0] - mv[0] * gv[2]
      val hz = mv[0] * gv[1] - mv[1] * gv[0]
      val hn = sqrt(hx * hx + hy * hy + hz * hz)
      val gn = norm(gv)
      if (hn < 0.1 || gn < 0.1) return null
      val ex = hx / hn; val ey = hy / hn; val ez = hz / hn
      val ax = gv[0] / gn; val ay = gv[1] / gn; val az = gv[2] / gn
      val ny = az * ex - ax * ez; val nz = ax * ey - ay * ex
      // world components of device axes: East·Y − East·Z , North·Y − North·Z
      val e = ey - ez
      val n = ny - nz
      if (hypot(e, n) < 1e-3) return null
      return wrap(Math.toDegrees(atan2(e, n)))
    }

    /** Magnetic dip (inclination) in degrees, positive = field points down (northern hemisphere). */
    fun dipDeg(gv: DoubleArray, mv: DoubleArray): Double {
      val gn = norm(gv); val mn = norm(mv)
      if (gn < 0.1 || mn < 0.1) return Double.NaN
      val downDot = -(gv[0] * mv[0] + gv[1] * mv[1] + gv[2] * mv[2]) / (gn * mn)
      return Math.toDegrees(kotlin.math.asin(downDot.coerceIn(-1.0, 1.0)))
    }
  }
}
