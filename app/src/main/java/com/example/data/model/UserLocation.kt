package com.example.data.model

data class UserLocation(
  val cityName: String,
  val countryName: String,
  val latitude: Double,
  val longitude: Double,
  val isGps: Boolean = false,
  val timeZoneId: String = "UTC"
) {
  val displayName: String
    get() = if (countryName.isNotBlank()) "$cityName, $countryName" else cityName

  fun localizedCityName(arabic: Boolean): String = localizedLabel(cityName, CITY_LABELS, arabic)
  fun localizedCountryName(arabic: Boolean): String = localizedLabel(countryName, COUNTRY_LABELS, arabic)
  fun localizedDisplayName(arabic: Boolean): String =
    if (countryName.isNotBlank()) "${localizedCityName(arabic)}, ${localizedCountryName(arabic)}"
    else localizedCityName(arabic)

  fun matchesQuery(query: String): Boolean = listOf(cityName, countryName,
    localizedCityName(true), localizedCountryName(true), localizedCityName(false), localizedCountryName(false))
    .any { it.contains(query.trim(), ignoreCase = true) }

  companion object {
    // Display labels only: stored identifiers, coordinates and calculation settings stay stable.
    private val CITY_LABELS = mapOf(
      "Baghdad" to "بغداد", "Basra" to "البصرة", "Erbil" to "أربيل", "Najaf" to "النجف",
      "Karbala" to "كربلاء", "Mosul" to "الموصل", "Mecca" to "مكة المكرمة", "Medina" to "المدينة المنورة",
      "Jerusalem" to "القدس", "Cairo" to "القاهرة", "Istanbul" to "إسطنبول", "Dubai" to "دبي",
      "Riyadh" to "الرياض", "Jakarta" to "جاكرتا", "Kuala Lumpur" to "كوالالمبور", "London" to "لندن",
      "New York" to "نيويورك", "Toronto" to "تورونتو", "Paris" to "باريس", "Karachi" to "كراتشي"
    )
    private val COUNTRY_LABELS = mapOf(
      "Iraq" to "العراق", "Saudi Arabia" to "السعودية", "Palestine" to "فلسطين", "Egypt" to "مصر",
      "Turkey" to "تركيا", "United Arab Emirates" to "الإمارات العربية المتحدة", "Indonesia" to "إندونيسيا",
      "Malaysia" to "ماليزيا", "United Kingdom" to "المملكة المتحدة", "United States" to "الولايات المتحدة",
      "Canada" to "كندا", "France" to "فرنسا", "Pakistan" to "باكستان"
    )
    private fun localizedLabel(value: String, labels: Map<String, String>, arabic: Boolean): String {
      val known = labels.entries.firstOrNull { it.key.equals(value, ignoreCase = true) || it.value == value }
      return known?.let { if (arabic) it.value else it.key } ?: value
    }

    val PRESET_CITIES = listOf(
      UserLocation("Baghdad", "Iraq", 33.34058, 44.40088, timeZoneId = "Asia/Baghdad"),
      UserLocation("Basra", "Iraq", 30.5081, 47.7835, timeZoneId = "Asia/Baghdad"),
      UserLocation("Erbil", "Iraq", 36.1901, 44.0091, timeZoneId = "Asia/Baghdad"),
      UserLocation("Najaf", "Iraq", 32.0000, 44.3333, timeZoneId = "Asia/Baghdad"),
      UserLocation("Karbala", "Iraq", 32.6160, 44.0249, timeZoneId = "Asia/Baghdad"),
      UserLocation("Mosul", "Iraq", 36.3400, 43.1300, timeZoneId = "Asia/Baghdad"),
      UserLocation("Mecca", "Saudi Arabia", 21.4225, 39.8262, timeZoneId = "Asia/Riyadh"),
      UserLocation("Medina", "Saudi Arabia", 24.5247, 39.5692, timeZoneId = "Asia/Riyadh"),
      UserLocation("Jerusalem", "Palestine", 31.7683, 35.2137, timeZoneId = "Asia/Jerusalem"),
      UserLocation("Cairo", "Egypt", 30.0444, 31.2357, timeZoneId = "Africa/Cairo"),
      UserLocation("Istanbul", "Turkey", 41.0082, 28.9784, timeZoneId = "Europe/Istanbul"),
      UserLocation("Dubai", "United Arab Emirates", 25.2048, 55.2708, timeZoneId = "Asia/Dubai"),
      UserLocation("Riyadh", "Saudi Arabia", 24.7136, 46.6753, timeZoneId = "Asia/Riyadh"),
      UserLocation("Jakarta", "Indonesia", -6.2088, 106.8456, timeZoneId = "Asia/Jakarta"),
      UserLocation("Kuala Lumpur", "Malaysia", 3.1390, 101.6869, timeZoneId = "Asia/Kuala_Lumpur"),
      UserLocation("London", "United Kingdom", 51.5074, -0.1278, timeZoneId = "Europe/London"),
      UserLocation("New York", "United States", 40.7128, -74.0060, timeZoneId = "America/New_York"),
      UserLocation("Toronto", "Canada", 43.6532, -79.3832, timeZoneId = "America/Toronto"),
      UserLocation("Paris", "France", 48.8566, 2.3522, timeZoneId = "Europe/Paris"),
      UserLocation("Karachi", "Pakistan", 24.8607, 67.0011, timeZoneId = "Asia/Karachi")
    )

    val DEFAULT = PRESET_CITIES[0] // Baghdad, Iraq
  }
}
