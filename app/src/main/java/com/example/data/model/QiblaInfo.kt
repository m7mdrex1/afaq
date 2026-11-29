package com.example.data.model

data class QiblaInfo(
  val kaabaLatitude: Double = 21.4225,
  val kaabaLongitude: Double = 39.8262,
  val bearingToKaaba: Float,
  val distanceToKaabaKm: Double,
  val deviceHeading: Float = 0f,
  val relativeAngle: Float = 0f, // (bearingToKaaba - deviceHeading + 360) % 360
  val isAligned: Boolean = false,
  val accuracy: Int = 3 // 0=unreliable, 1=low, 2=medium, 3=high
) {
  val cardinalDirection: String
    get() {
      val directions = arrayOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
      val index = ((bearingToKaaba + 11.25f) / 22.5f).toInt() % 16
      return directions[index]
    }
}
