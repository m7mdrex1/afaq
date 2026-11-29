package com.example.data.calculator

import com.example.data.model.QiblaInfo
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object QiblaCalculator {
  const val KAABA_LAT = 21.4225
  const val KAABA_LNG = 39.8262
  private const val EARTH_RADIUS_KM = 6371.0

  /**
   * Calculates true bearing (0..360 degrees) from user coordinates to the Kaaba in Mecca.
   */
  fun calculateBearing(lat: Double, lng: Double): Float {
    val phi1 = Math.toRadians(lat)
    val phi2 = Math.toRadians(KAABA_LAT)
    val deltaLambda = Math.toRadians(KAABA_LNG - lng)

    val y = sin(deltaLambda)
    val x = cos(phi1) * kotlin.math.tan(phi2) - sin(phi1) * cos(deltaLambda)
    val initialBearing = Math.toDegrees(atan2(y, x))

    return ((initialBearing + 360.0) % 360.0).toFloat()
  }

  /**
   * Calculates great-circle distance in kilometers to the Kaaba.
   */
  fun calculateDistance(lat: Double, lng: Double): Double {
    val phi1 = Math.toRadians(lat)
    val phi2 = Math.toRadians(KAABA_LAT)
    val deltaPhi = Math.toRadians(KAABA_LAT - lat)
    val deltaLambda = Math.toRadians(KAABA_LNG - lng)

    val a = sin(deltaPhi / 2.0) * sin(deltaPhi / 2.0) +
        cos(phi1) * cos(phi2) *
        sin(deltaLambda / 2.0) * sin(deltaLambda / 2.0)
    val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
    return EARTH_RADIUS_KM * c
  }

  fun getQiblaInfo(userLat: Double, userLng: Double, deviceHeading: Float, accuracy: Int = 3): QiblaInfo {
    val bearing = calculateBearing(userLat, userLng)
    val distance = calculateDistance(userLat, userLng)

    // Relative angle: how much device must rotate clockwise to face Kaaba
    var relative = (bearing - deviceHeading) % 360f
    if (relative < 0) relative += 360f

    // Check if aligned within 3 degrees
    val diff = kotlin.math.abs(if (relative > 180f) 360f - relative else relative)
    val isAligned = diff <= 3.5f

    return QiblaInfo(
      kaabaLatitude = KAABA_LAT,
      kaabaLongitude = KAABA_LNG,
      bearingToKaaba = bearing,
      distanceToKaabaKm = distance,
      deviceHeading = deviceHeading,
      relativeAngle = relative,
      isAligned = isAligned,
      accuracy = accuracy
    )
  }
}
