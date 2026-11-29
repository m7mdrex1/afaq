package com.example.data.sensor

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import android.view.WindowManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.atan2
import kotlin.math.hypot

data class CompassState(
  /** True-north heading, degrees clockwise. */
  val azimuth: Float = 0f,
  /** 0..3 like SensorManager accuracy; 1 or less = needs figure-8 calibration. */
  val accuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_HIGH,
  val isSensorAvailable: Boolean = true,
  val timestamp: Long = System.currentTimeMillis(),
  /** Increments every time the sensor (re)starts — lets the UI snap instead of spinning from a stale value. */
  val session: Int = 0,
  /** False until the first absolute fix of the current session. */
  val fresh: Boolean = false,
  /** Magnetic field disturbed by metal/magnets nearby (needle is held by the gyroscope). */
  val disturbed: Boolean = false,
  val hasGyroscope: Boolean = true,
  /** Heading uncertainty (±degrees) when known (Google fused provider). */
  val errorDegrees: Float = Float.NaN
)

/**
 * Android glue for [CompassFusion]: registers gravity (or accelerometer), magnetometer and
 * gyroscope on a background thread, remaps axes for the screen rotation, adds the magnetic
 * declination (magnetic → true north) and publishes [CompassState].
 */
class CompassSensorManager(private val context: Context) : SensorEventListener {

  private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
  private val gravitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
  private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
  private val magnetometer = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
  private val gyroscope = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

  private val _compassState = MutableStateFlow(CompassState())
  val compassState: StateFlow<CompassState> = _compassState.asStateFlow()

  private val fusion = CompassFusion()
  private var session = 0
  private var usingRawAccel = false
  private var thread: HandlerThread? = null
  private var lastEmitNs = 0L

  @Volatile private var declination = 0f

  fun setLocation(latitude: Double, longitude: Double) {
    try {
      val f = GeomagneticField(latitude.toFloat(), longitude.toFloat(), 0f, System.currentTimeMillis())
      declination = f.declination
      fusion.expectedFieldUt = f.fieldStrength / 1000.0 // nT → µT
      fusion.expectedDipDeg = f.inclination.toDouble()
    } catch (_: Exception) { declination = 0f }
  }

  // ---------------- Google Fused Orientation Provider (primary) ----------------
  // Google's own fusion (same as Google Maps): tracks the magnetometer's hard-iron offset,
  // gyro bias and OEM sensor quirks continuously inside Play services — so the heading does not
  // come back "a bit off" after the app/sensors restart. Our CompassFusion is the fallback
  // (no Play services, or no data within 1.5 s).
  private val fop by lazy {
    try { com.google.android.gms.location.LocationServices.getFusedOrientationProviderClient(context) } catch (_: Throwable) { null }
  }
  private var fopActive = false
  private var fopGotData = false
  private val fopMatrix = FloatArray(9)
  private val fopRemapped = FloatArray(9)
  private val mainHandler = Handler(android.os.Looper.getMainLooper())
  private val fallback = Runnable { if (fopActive && !fopGotData) { stopFop(); startOwnEngine() } }

  private val fopListener = com.google.android.gms.location.DeviceOrientationListener { o ->
    val q = o.attitude
    if (q == null || q.size < 4) return@DeviceOrientationListener
    fopGotData = true
    SensorManager.getRotationMatrixFromVector(fopMatrix, floatArrayOf(q[0], q[1], q[2], q[3]))
    remapMatrix(fopMatrix, fopRemapped)
    val h = headingDegrees(fopRemapped) ?: return@DeviceOrientationListener
    val err = o.headingErrorDegrees
    _compassState.value = CompassState(
      azimuth = h, // attitude is referenced to TRUE (geographic) north — no declination added
      accuracy = when { err <= 8f -> 3; err <= 15f -> 2; else -> 1 },
      isSensorAvailable = true,
      timestamp = System.currentTimeMillis(),
      session = session,
      fresh = true,
      disturbed = false,
      hasGyroscope = true,
      errorDegrees = err
    )
  }

  private fun startFop(): Boolean {
    val client = fop ?: return false
    if (com.google.android.gms.common.GoogleApiAvailability.getInstance()
        .isGooglePlayServicesAvailable(context) != com.google.android.gms.common.ConnectionResult.SUCCESS) return false
    return try {
      fopActive = true; fopGotData = false
      val req = com.google.android.gms.location.DeviceOrientationRequest.Builder(
        com.google.android.gms.location.DeviceOrientationRequest.OUTPUT_PERIOD_DEFAULT
      ).build()
      client.requestOrientationUpdates(req, java.util.concurrent.Executor { mainHandler.post(it) }, fopListener)
        .addOnFailureListener { mainHandler.post { if (fopActive) { stopFop(); startOwnEngine() } } }
      mainHandler.postDelayed(fallback, 1500)
      true
    } catch (_: Throwable) { fopActive = false; false }
  }

  private fun stopFop() {
    mainHandler.removeCallbacks(fallback)
    if (fopActive) try { fop?.removeOrientationUpdates(fopListener) } catch (_: Throwable) {}
    fopActive = false
  }

  private fun remapMatrix(src: FloatArray, dst: FloatArray) {
    val (x, y) = when (displayRotation) {
      Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
      Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
      Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
      else -> { System.arraycopy(src, 0, dst, 0, 9); return }
    }
    if (!SensorManager.remapCoordinateSystem(src, x, y, dst)) System.arraycopy(src, 0, dst, 0, 9)
  }

  fun start() {
    stop()
    readDisplayRotation()
    session++
    _compassState.value = _compassState.value.copy(session = session, fresh = false, isSensorAvailable = true)
    if (!startFop()) startOwnEngine()
  }

  private fun startOwnEngine() {
    val sm = sensorManager
    if (sm == null || magnetometer == null || (gravitySensor == null && accelerometer == null)) {
      _compassState.value = _compassState.value.copy(isSensorAvailable = false, timestamp = System.currentTimeMillis())
      return
    }
    fusion.reset()
    val t = HandlerThread("afaq-compass").also { it.start() }
    thread = t
    val h = Handler(t.looper)
    val rate = SensorManager.SENSOR_DELAY_GAME
    usingRawAccel = gravitySensor == null || !sm.registerListener(this, gravitySensor, rate, h)
    if (usingRawAccel) sm.registerListener(this, accelerometer, rate, h)
    val gyroOk = gyroscope != null && sm.registerListener(this, gyroscope, rate, h)
    fusion.setGyroAvailable(gyroOk)
    val magOk = sm.registerListener(this, magnetometer, rate, h)
    if (!magOk) {
      stop()
      _compassState.value = _compassState.value.copy(isSensorAvailable = false, timestamp = System.currentTimeMillis())
      return
    }
    _compassState.value = _compassState.value.copy(hasGyroscope = gyroOk)
  }

  fun stop() {
    stopFop()
    sensorManager?.unregisterListener(this)
    thread?.quitSafely()
    thread = null
  }

  fun restart() { stop(); start() }

  private val v = FloatArray(3)

  override fun onSensorChanged(event: SensorEvent?) {
    if (event == null || event.values.size < 3) return
    remap(event.values, v)
    val changed = when (event.sensor.type) {
      Sensor.TYPE_GRAVITY -> { fusion.onGravity(v[0], v[1], v[2], lowPass = false); false }
      Sensor.TYPE_ACCELEROMETER -> { fusion.onGravity(v[0], v[1], v[2], lowPass = true); false }
      Sensor.TYPE_GYROSCOPE -> fusion.onGyro(v[0], v[1], v[2], event.timestamp)
      Sensor.TYPE_MAGNETIC_FIELD -> fusion.onMagnetic(v[0], v[1], v[2], event.timestamp)
      else -> false
    }
    if (!changed) return
    // publish at most ~60×/s; the UI interpolates per frame (90/120 Hz screens)
    if (event.timestamp - lastEmitNs < 15_000_000L && event.sensor.type == Sensor.TYPE_GYROSCOPE) return
    lastEmitNs = event.timestamp
    val out = fusion.output()
    val deg = CompassFusion.wrap(out.headingDeg + declination).toFloat()
    _compassState.value = CompassState(
      azimuth = deg,
      accuracy = if (out.quality == CompassFusion.Quality.LOW) 1 else fusion.sensorAccuracy.coerceAtLeast(2),
      isSensorAvailable = true,
      timestamp = System.currentTimeMillis(),
      session = session,
      fresh = out.ready,
      disturbed = out.quality == CompassFusion.Quality.DISTURBED,
      hasGyroscope = _compassState.value.hasGyroscope
    )
  }

  override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
    if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD) fusion.sensorAccuracy = accuracy
  }

  // ---- screen rotation: keep the heading relative to the top of the SCREEN ----
  private var displayRotation = Surface.ROTATION_0

  private fun readDisplayRotation() {
    @Suppress("DEPRECATION")
    displayRotation = try {
      (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation
    } catch (_: Exception) { Surface.ROTATION_0 }
  }

  private fun remap(src: FloatArray, dst: FloatArray) {
    val x = src[0]; val y = src[1]; val z = src[2]
    when (displayRotation) {
      Surface.ROTATION_90 -> { dst[0] = y; dst[1] = -x }
      Surface.ROTATION_180 -> { dst[0] = -x; dst[1] = -y }
      Surface.ROTATION_270 -> { dst[0] = -y; dst[1] = x }
      else -> { dst[0] = x; dst[1] = y }
    }
    dst[2] = z
  }

  companion object {
    /** Unsmoothed heading (degrees from North, clockwise) for a device→world rotation matrix. */
    internal fun headingDegrees(m: FloatArray): Float? {
      val e = (m[1] - m[2]).toDouble()
      val n = (m[4] - m[5]).toDouble()
      if (hypot(e, n) < 1e-3) return null
      return ((Math.toDegrees(atan2(e, n)).toFloat()) + 360f) % 360f
    }
  }
}
