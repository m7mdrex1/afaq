package com.example

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText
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
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the main screens at the real screen specs of several phones (dp size, density),
 * in Arabic and English, and with the user's font size enlarged — the things that actually
 * differ between Poco / Samsung / OnePlus / Nothing for this app's layout.
 * Images: app/build/device-screens/<device>_<screen>.png
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MultiDeviceScreenshotTest {
  @get:Rule val rule = createComposeRule()

  private fun shoot(device: String, fontScale: Float = 1f) {
    val app = ApplicationProvider.getApplicationContext<Application>()
    SettingsStore.saveLocation(app, UserLocation.DEFAULT)
    if (fontScale != 1f) RuntimeEnvironment.setFontScale(fontScale)
    val vm = PrayerViewModel(app)
    val tab = mutableStateOf(NavTab.PRAYER)
    rule.mainClock.autoAdvance = false
    rule.setContent { MyApplicationTheme { MainAppScreen(viewModel = vm) } }
    for (ar in listOf(true, false)) {
      if (vm.uiState.value.isArabic != ar) vm.toggleLanguage()
      for (t in listOf(NavTab.PRAYER, NavTab.DUAS, NavTab.SETTINGS)) {
        vm.setTab(t)
        rule.mainClock.advanceTimeBy(2_000)
        rule.onRoot().captureRoboImage("build/device-screens/${device}_${if (ar) "ar" else "en"}_${t.name.lowercase()}.png")
      }
      if (ar) for (sec in listOf(com.example.ui.viewmodel.SettingsSection.TIMES, com.example.ui.viewmodel.SettingsSection.QIBLA, com.example.ui.viewmodel.SettingsSection.ADHAN, com.example.ui.viewmodel.SettingsSection.WIDGET)) {
        vm.openSettings(sec)
        rule.mainClock.advanceTimeBy(2_000)
        rule.onRoot().captureRoboImage("build/device-screens/${device}_ar_settings_${sec.name.lowercase()}.png")
      }
      vm.setTab(NavTab.PRAYER)
    }
  }

  // Poco X6 Pro: 1220×2712 @ ~3.1x
  @Config(sdk = [36], qualifiers = "ar-w393dp-h873dp-xxhdpi") @Test fun pocoX6Pro() = shoot("poco_x6_pro")
  // Poco X8 Pro with enlarged font / display size (HyperOS default on many units)
  @Config(sdk = [36], qualifiers = "ar-w360dp-h800dp-xxhdpi") @Test fun pocoX8ProLargeFont() = shoot("poco_x8_pro_bigfont", 1.3f)
  // Samsung Galaxy S24 (One UI default 360dp width)
  @Config(sdk = [36], qualifiers = "ar-w360dp-h780dp-xxhdpi") @Test fun samsungS24() = shoot("samsung_s24")
  // Samsung Galaxy A15 (budget, lower density)
  @Config(sdk = [36], qualifiers = "ar-w360dp-h800dp-xhdpi") @Test fun samsungA15() = shoot("samsung_a15")
  // OnePlus 12: 1440×3168
  @Config(sdk = [36], qualifiers = "ar-w412dp-h915dp-xxxhdpi") @Test fun onePlus12() = shoot("oneplus_12")
  // Nothing Phone (2): 1080×2412 @ ~2.6x
  @Config(sdk = [36], qualifiers = "ar-w412dp-h919dp-xxhdpi") @Test fun nothingPhone2() = shoot("nothing_phone_2")
  // Small old phone
  @Config(sdk = [36], qualifiers = "ar-w320dp-h640dp-hdpi") @Test fun smallPhone() = shoot("small_320dp")

  @Config(sdk = [36], qualifiers = "ar-w393dp-h873dp-xxhdpi") @Test fun celebration() {
    rule.setContent {
      MyApplicationTheme { com.example.ui.components.CelebrationContent(isArabic = true, onDone = {}) }
    }
    rule.mainClock.autoAdvance = false
    rule.mainClock.advanceTimeBy(900)
    rule.onRoot().captureRoboImage("build/device-screens/celebration.png")
  }

  @Config(sdk = [36], qualifiers = "ar-w393dp-h873dp-xxhdpi") @Test fun calendarSheet() {
    rule.setContent {
      MyApplicationTheme {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
          com.example.ui.components.DualCalendarSheet(java.util.Calendar.getInstance(), 0, true, {}, {})
        }
      }
    }
    rule.mainClock.advanceTimeBy(1500); rule.waitForIdle()
    com.github.takahirom.roborazzi.captureScreenRoboImage("build/device-screens/calendar_sheet.png")
  }

  @Config(sdk = [36], qualifiers = "ar-w393dp-h873dp-xxhdpi") @Test fun calendarWithFullDays() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val c = java.util.Calendar.getInstance()
    val key = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(c.apply { set(java.util.Calendar.DAY_OF_MONTH, 3) }.time)
    kotlinx.coroutines.runBlocking {
      for (t in com.example.data.model.PrayerType.entries.filter { it.isObligatory }) com.example.data.PrayerTracking.markCompleted(app, t, key)
      org.junit.Assert.assertTrue(key in com.example.data.PrayerTracking.fullDaysBetween(app, key, key))
    }
    rule.setContent {
      MyApplicationTheme {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
          com.example.ui.components.DualCalendarSheet(java.util.Calendar.getInstance(), 0, true, {}, {})
        }
      }
    }
    rule.mainClock.advanceTimeBy(1500); rule.waitForIdle()
    Thread.sleep(500); rule.mainClock.advanceTimeBy(500); rule.waitForIdle()
    com.github.takahirom.roborazzi.captureScreenRoboImage("build/device-screens/calendar_full_days.png")
  }

  @Config(sdk = [36], qualifiers = "ar-w393dp-h873dp-xxhdpi") @Test fun prayedToast() {
    rule.mainClock.autoAdvance = false
    val ev = androidx.compose.runtime.mutableStateOf(com.example.ui.viewmodel.PrayerViewModel.PrayedEvent())
    rule.setContent {
      MyApplicationTheme {
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFF0E131F))) {
          com.example.ui.components.PrayedToast(ev.value, 3, true, androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.BottomCenter).padding(bottom = 24.dp))
        }
      }
    }
    rule.mainClock.advanceTimeBy(100)
    rule.runOnIdle { ev.value = com.example.ui.viewmodel.PrayerViewModel.PrayedEvent(com.example.data.model.PrayerType.ASR, 1); androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications() }
    repeat(40) { rule.mainClock.advanceTimeByFrame() }
    rule.onRoot().captureRoboImage("build/device-screens/prayed_toast.png")
    rule.onNodeWithText("تقبّل الله", substring = true, useUnmergedTree = true).assertExists()
    rule.onRoot().captureRoboImage("build/device-screens/prayed_toast.png")
  }

  @Config(sdk = [36], qualifiers = "ar-w393dp-h873dp-xxhdpi") @Test fun onboardingAndLight() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = PrayerViewModel(app)
    rule.mainClock.autoAdvance = false
    rule.setContent { MyApplicationTheme { MainAppScreen(viewModel = vm) } }
    rule.mainClock.advanceTimeBy(1500)
    rule.onRoot().captureRoboImage("build/device-screens/onboarding_1.png")
    rule.onNodeWithTag("onb_next").performClick(); rule.mainClock.advanceTimeBy(800)
    rule.onRoot().captureRoboImage("build/device-screens/onboarding_2.png")
    rule.onNodeWithTag("onb_next").performClick(); rule.mainClock.advanceTimeBy(800)
    rule.onRoot().captureRoboImage("build/device-screens/onboarding_3.png")
  }

  @Config(sdk = [36], qualifiers = "ar-w393dp-h873dp-xxhdpi") @Test fun lightTheme() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    SettingsStore.saveLocation(app, UserLocation.DEFAULT)
    com.example.ui.theme.AfaqPalette.light = true
    val vm = PrayerViewModel(app)
    rule.mainClock.autoAdvance = false
    rule.setContent { MyApplicationTheme { MainAppScreen(viewModel = vm) } }
    for (t in listOf(NavTab.PRAYER, NavTab.QIBLA, NavTab.DUAS, NavTab.SUNNAH, NavTab.SETTINGS)) {
      vm.setTab(t); rule.mainClock.advanceTimeBy(2000)
      rule.onRoot().captureRoboImage("build/device-screens/light_${t.name.lowercase()}.png")
    }
    for (sec in listOf(com.example.ui.viewmodel.SettingsSection.TIMES, com.example.ui.viewmodel.SettingsSection.WIDGET)) {
      vm.openSettings(sec); rule.mainClock.advanceTimeBy(2000)
      rule.onRoot().captureRoboImage("build/device-screens/light_settings_${sec.name.lowercase()}.png")
    }
    com.example.ui.theme.AfaqPalette.light = false
  }
}
