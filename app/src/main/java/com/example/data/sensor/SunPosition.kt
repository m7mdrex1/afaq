package com.example.data.sensor

import kotlin.math.*

/**
 * Solar azimuth / altitude (NOAA general solar position, ±0.5° — plenty for a compass reference).
 * Used for "calibrate with the sun": the sun's true bearing is known exactly from time + location,
 * so pointing the phone at it measures the magnetometer's bias on *this* phone, in *this* place.
 */
object SunPosition {
  data class Pos(val azimuth: Double, val altitude: Double)

  fun at(epochMillis: Long, lat: Double, lng: Double): Pos {
    val jd = epochMillis / 86_400_000.0 + 2440587.5
    val n = jd - 2451545.0
    val g = Math.toRadians((357.529 + 0.98560028 * n).mod(360.0))
    val q = (280.459 + 0.98564736 * n).mod(360.0)
    val l = Math.toRadians((q + 1.915 * sin(g) + 0.020 * sin(2 * g)).mod(360.0))
    val e = Math.toRadians(23.439 - 0.00000036 * n)
    val ra = atan2(cos(e) * sin(l), cos(l))
    val dec = asin(sin(e) * sin(l))
    val gmst = (18.697374558 + 24.06570982441908 * n).mod(24.0)
    val lst = Math.toRadians(((gmst + lng / 15.0) * 15.0).mod(360.0))
    val ha = lst - ra
    val phi = Math.toRadians(lat)
    val alt = asin(sin(phi) * sin(dec) + cos(phi) * cos(dec) * cos(ha))
    val az = atan2(-sin(ha), tan(dec) * cos(phi) - sin(phi) * cos(ha))
    return Pos((Math.toDegrees(az) + 360.0).mod(360.0), Math.toDegrees(alt))
  }
}
