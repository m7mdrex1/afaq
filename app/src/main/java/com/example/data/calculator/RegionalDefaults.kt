package com.example.data.calculator

import com.example.data.model.CalculationMethod
import com.example.data.model.CalculationSettings
import com.example.data.model.HighLatitudeRule
import com.example.data.model.JuristicMethod
import com.example.data.model.UserLocation

/**
 * Picks the officially used calculation method, Asr school and high-latitude rule for the
 * user's country. The country comes from the location's time zone (works offline, for GPS and
 * hand-picked cities alike) — e.g. Asia/Karachi → PK → Karachi + Hanafi.
 * Only applied while the user has not chosen a method by hand.
 */
object RegionalDefaults {

  private val METHOD = mapOf(
    "IQ" to CalculationMethod.IRAQ_SUNNI,
    "SA" to CalculationMethod.MAKKAH,
    "AE" to CalculationMethod.DUBAI, "KW" to CalculationMethod.KUWAIT, "QA" to CalculationMethod.QATAR,
    "BH" to CalculationMethod.BAHRAIN, "OM" to CalculationMethod.GULF_OMAN, "YE" to CalculationMethod.GULF_OMAN,
    "EG" to CalculationMethod.EGYPT, "SD" to CalculationMethod.EGYPT, "SS" to CalculationMethod.EGYPT,
    "ER" to CalculationMethod.EGYPT, "SO" to CalculationMethod.EGYPT, "DJ" to CalculationMethod.EGYPT,
    "JO" to CalculationMethod.JORDAN, "PS" to CalculationMethod.JORDAN, "SY" to CalculationMethod.JORDAN, "LB" to CalculationMethod.JORDAN,
    "TR" to CalculationMethod.TURKEY, "AZ" to CalculationMethod.TURKEY, "BA" to CalculationMethod.TURKEY,
    "XK" to CalculationMethod.TURKEY, "AL" to CalculationMethod.TURKEY, "MK" to CalculationMethod.TURKEY, "CY" to CalculationMethod.TURKEY,
    "MA" to CalculationMethod.MOROCCO, "DZ" to CalculationMethod.ALGERIA,
    "TN" to CalculationMethod.TUNISIA, "LY" to CalculationMethod.TUNISIA, "MR" to CalculationMethod.MOROCCO,
    "MY" to CalculationMethod.MALAYSIA, "ID" to CalculationMethod.INDONESIA,
    "SG" to CalculationMethod.SINGAPORE, "BN" to CalculationMethod.SINGAPORE,
    "PK" to CalculationMethod.KARACHI, "IN" to CalculationMethod.KARACHI, "BD" to CalculationMethod.KARACHI,
    "AF" to CalculationMethod.KARACHI, "NP" to CalculationMethod.KARACHI, "LK" to CalculationMethod.KARACHI, "MV" to CalculationMethod.KARACHI,
    "US" to CalculationMethod.ISNA, "CA" to CalculationMethod.ISNA,
    "GB" to CalculationMethod.MOONSIGHTING, "IE" to CalculationMethod.MOONSIGHTING,
    "FR" to CalculationMethod.FRANCE, "BE" to CalculationMethod.FRANCE, "LU" to CalculationMethod.FRANCE,
    "RU" to CalculationMethod.RUSSIA, "KZ" to CalculationMethod.RUSSIA, "UZ" to CalculationMethod.RUSSIA,
    "TJ" to CalculationMethod.RUSSIA, "KG" to CalculationMethod.RUSSIA, "TM" to CalculationMethod.RUSSIA
  )

  /** Countries where the Hanafi Asr (shadow ×2) is the norm. */
  // (Turkey/Diyanet & the Balkans publish the standard first-shadow Asr — not listed here.)
  private val HANAFI = setOf("PK", "IN", "BD", "AF", "KZ", "UZ", "TJ", "KG", "TM")

  fun countryOf(loc: UserLocation): String? = try {
    android.icu.util.TimeZone.getRegion(loc.timeZoneId).takeIf { it.length == 2 && it != "00" && it != "001" }
  } catch (_: Throwable) { null }

  fun methodFor(country: String?): CalculationMethod = METHOD[country] ?: CalculationMethod.MWL

  /** Settings adjusted to the location's country (unchanged if the user chose by hand). */
  fun apply(settings: CalculationSettings, loc: UserLocation): CalculationSettings {
    val highLat = if (kotlin.math.abs(loc.latitude) >= 48.0) HighLatitudeRule.TWILIGHT_ANGLE else HighLatitudeRule.MIDDLE_OF_NIGHT
    if (settings.methodChosenManually) return settings
    val c = countryOf(loc)
    return settings.copy(
      method = methodFor(c),
      juristicMethod = if (settings.asrChosenManually) settings.juristicMethod
        else if (c in HANAFI) JuristicMethod.HANAFI else JuristicMethod.SHAFI_MALIKI_HANBALI,
      highLatitudeRule = highLat
    )
  }
}
