package com.example

import android.app.Application
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import androidx.test.core.app.ActivityScenario
import androidx.lifecycle.ViewModelProvider
import com.example.data.SettingsStore
import com.example.data.model.UserLocation
import com.example.ui.viewmodel.PrayerViewModel
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlarmManager

/** App language must win over the phone language, including after switching back and forth. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
abstract class AppLanguageTest {
  @get:Rule val rule = createEmptyComposeRule()

  private fun checkLanguage(arabic: Boolean) {
    val later = if (arabic) "لاحقاً" else "Later"
    if (rule.onAllNodesWithText(later).fetchSemanticsNodes().isNotEmpty()) {
      rule.onNodeWithText(later).performClick()
      rule.mainClock.advanceTimeBy(500)
    }
    val labels = if (arabic) listOf("مواقيت", "القبلة", "الذكر", "السنة", "الإعدادات")
      else listOf("Prayer", "Qibla", "Athkar", "Sunnah", "Settings")
    labels.forEach { rule.onNodeWithText(it).assertExists() }
    rule.onNodeWithText(if (arabic) "صليت 0 من 5 صلوات اليوم" else "0 of 5 prayers today")
      .assertExists()
    rule.onNodeWithText(if (arabic) "وضع المسافر" else "Traveler mode").assertExists()
  }

  protected fun exerciseLanguage(initialArabic: Boolean, phoneLanguage: String) {
    val app = ApplicationProvider.getApplicationContext<Application>()
    SettingsStore.setArabic(app, initialArabic)
    assertEquals("Saved app language", initialArabic, SettingsStore.isArabic(app))
    SettingsStore.saveLocation(app, UserLocation.DEFAULT)
    SettingsStore.setOnboarded(app)
    ShadowAlarmManager.setCanScheduleExactAlarms(true)
    shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS,
      android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION)
    rule.mainClock.autoAdvance = false
    ActivityScenario.launch(MainActivity::class.java).use { scenario ->
      lateinit var vm: PrayerViewModel
      scenario.onActivity { vm = ViewModelProvider(it)[PrayerViewModel::class.java] }
      assertEquals("Initial app language", initialArabic, vm.uiState.value.isArabic)
      rule.mainClock.advanceTimeBy(1500)
      checkLanguage(initialArabic)
      rule.onRoot().captureRoboImage("build/language-screens/${phoneLanguage}_phone_${if (initialArabic) "ar" else "en"}_app.png")
      repeat(2) { switch ->
        rule.runOnIdle {
          vm.toggleLanguage()
          androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        }
        rule.mainClock.advanceTimeBy(1500)
        checkLanguage(if (switch == 0) !initialArabic else initialArabic)
      }
    }
  }

}

// Separate classes give each native renderer and activity lifecycle its own test process.
@Config(sdk = [36], qualifiers = "en-w393dp-h873dp-xxhdpi")
class ArabicAppLanguageTest : AppLanguageTest() {
  @Test fun arabicAppOnEnglishPhone() = exerciseLanguage(true, "en")
}

@Config(sdk = [36], qualifiers = "ar-w393dp-h873dp-xxhdpi")
class EnglishAppLanguageTest : AppLanguageTest() {
  @Test fun englishAppOnArabicPhone() = exerciseLanguage(false, "ar")
}
