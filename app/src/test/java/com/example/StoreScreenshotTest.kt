package com.example

import android.app.Application
import android.content.Context
import android.os.PowerManager
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.example.data.SettingsStore
import com.example.data.model.UserLocation
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.NavTab
import com.example.ui.viewmodel.PrayerViewModel
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlarmManager

/** Clean screens for the Google Play listing (all permissions granted, no dialogs). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StoreScreenshotTest {
  @get:Rule val rule = createComposeRule()

  private fun shoot(ar: Boolean) {
    val app = ApplicationProvider.getApplicationContext<Application>()
    SettingsStore.saveLocation(app, UserLocation.DEFAULT)
    SettingsStore.setOnboarded(app)
    ShadowAlarmManager.setCanScheduleExactAlarms(true)
    shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS,
      android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION)
    runCatching { shadowOf(app.getSystemService(Context.POWER_SERVICE) as PowerManager).setIgnoringBatteryOptimizations(app.packageName, true) }
    val vm = PrayerViewModel(app)
    rule.mainClock.autoAdvance = false
    rule.setContent { MyApplicationTheme { MainAppScreen(viewModel = vm) } }
    if (vm.uiState.value.isArabic != ar) vm.toggleLanguage()
    val l = if (ar) "ar" else "en"
    for (t in listOf(NavTab.PRAYER, NavTab.QIBLA, NavTab.DUAS, NavTab.SUNNAH, NavTab.TASBIH, NavTab.CALENDAR, NavTab.SETTINGS)) {
      vm.setTab(t); rule.mainClock.advanceTimeBy(2_500)
      rule.onRoot().captureRoboImage("build/store-screens/${l}_${t.name.lowercase()}.png")
    }
    vm.openSettings(com.example.ui.viewmodel.SettingsSection.WIDGET); rule.mainClock.advanceTimeBy(2_500)
    rule.onRoot().captureRoboImage("build/store-screens/${l}_settings_widget.png")
  }

  @Config(sdk = [36], qualifiers = "ar-w393dp-h873dp-xxhdpi") @Test fun arabic() = shoot(true)
  @Config(sdk = [36], qualifiers = "en-w393dp-h873dp-xxhdpi") @Test fun english() = shoot(false)
}
