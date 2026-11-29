package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.SettingsStore
import com.example.data.model.UserLocation
import com.example.ui.components.BatteryGuideBrand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DeviceBehaviorTest {
  @Test fun batteryGuideRecognizesVendorsAndSubBrands() {
    val cases = mapOf(
      ("TECNO MOBILE LIMITED" to "TECNO") to BatteryGuideBrand.TECNO,
      ("INFINIX MOBILITY LIMITED" to "Infinix") to BatteryGuideBrand.TECNO,
      ("itel" to "itel") to BatteryGuideBrand.TECNO,
      ("Xiaomi" to "POCO") to BatteryGuideBrand.XIAOMI,
      ("samsung" to "samsung") to BatteryGuideBrand.SAMSUNG,
      ("OnePlus" to "OnePlus") to BatteryGuideBrand.ONEPLUS,
      ("OPPO" to "OPPO") to BatteryGuideBrand.OPPO,
      ("vivo" to "iQOO") to BatteryGuideBrand.VIVO,
      ("OPPO" to "realme") to BatteryGuideBrand.REALME,
      ("HONOR" to "HONOR") to BatteryGuideBrand.HUAWEI,
      ("Google" to "google") to BatteryGuideBrand.ANDROID
    )
    cases.forEach { (names, expected) ->
      assertEquals(expected, BatteryGuideBrand.detect(names.first, names.second))
    }
  }

  @Test fun aCityChosenDuringOnboardingDoesNotSkipTheRemainingSteps() {
    val context: Context = ApplicationProvider.getApplicationContext()
    assertTrue(SettingsStore.needsOnboarding(context))
    SettingsStore.saveLocation(context, UserLocation.DEFAULT)
    assertTrue(SettingsStore.needsOnboarding(context))
    SettingsStore.setOnboarded(context)
    assertFalse(SettingsStore.needsOnboarding(context))
  }
}
