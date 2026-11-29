package com.example

import com.example.data.model.UserLocation
import org.junit.Assert.*
import org.junit.Test

class LocationLabelsTest {
  @Test fun presetLabelsFollowTheAppLanguageWithoutChangingTheSavedLocation() {
    val baghdad = UserLocation.DEFAULT
    assertEquals("بغداد, العراق", baghdad.localizedDisplayName(true))
    assertEquals("Baghdad, Iraq", baghdad.localizedDisplayName(false))
    assertEquals("Baghdad", baghdad.cityName)
    assertEquals(33.34058, baghdad.latitude, 0.0)
    assertTrue(UserLocation.PRESET_CITIES.all { city -> city.localizedCityName(true).any { it in '\u0600'..'\u06ff' } })
  }

  @Test fun citySearchAcceptsEitherLanguageAndCountryNames() {
    assertEquals(listOf(UserLocation.DEFAULT), UserLocation.PRESET_CITIES.filter { it.matchesQuery("بغداد") })
    assertEquals(listOf(UserLocation.DEFAULT), UserLocation.PRESET_CITIES.filter { it.matchesQuery("  BAGHDAD  ") })
    assertEquals(6, UserLocation.PRESET_CITIES.count { it.matchesQuery("العراق") })
    assertEquals(6, UserLocation.PRESET_CITIES.count { it.matchesQuery("Iraq") })
  }

  @Test fun arabicSavedNamesCanSwitchBackAndUnknownGpsLabelsArePreserved() {
    assertEquals("Baghdad, Iraq", UserLocation.DEFAULT.copy(cityName = "بغداد", countryName = "العراق").localizedDisplayName(false))
    val custom = UserLocation.DEFAULT.copy(cityName = "Custom locality", countryName = "", isGps = true)
    assertEquals("Custom locality", custom.localizedDisplayName(true))
    assertEquals("Custom locality", custom.localizedDisplayName(false))
  }
}
