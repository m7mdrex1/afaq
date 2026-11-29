package com.example

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.NavTab
import com.example.ui.viewmodel.PrayerViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Every nav-bar tap from every tab must land on exactly that tab (no bounce to a neighbour). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-w393dp-h873dp-xxhdpi")
class NavigationTest {
  @get:Rule val rule = createComposeRule()

  @Test fun allTabJumpsLandCorrectly() {
    com.example.data.SettingsStore.setOnboarded(ApplicationProvider.getApplicationContext<Application>())
    val vm = PrayerViewModel(ApplicationProvider.getApplicationContext<Application>())
    rule.mainClock.autoAdvance = false
    rule.setContent { MyApplicationTheme { MainAppScreen(viewModel = vm) } }
    val tabs = listOf(NavTab.PRAYER, NavTab.QIBLA, NavTab.DUAS, NavTab.SUNNAH, NavTab.SETTINGS)
    for (from in tabs) for (to in tabs) {
      rule.onNodeWithTag("nav_tab_${from.name.lowercase()}").performClick()
      rule.mainClock.advanceTimeBy(1500)
      rule.onNodeWithTag("nav_tab_${to.name.lowercase()}").performClick()
      rule.mainClock.advanceTimeBy(1500)
      assertEquals("$from → $to", to, vm.uiState.value.currentTab)
    }
  }

  @Test fun athkarOpensTheTasbihCounterAndReturns() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.SettingsStore.setOnboarded(app)
    val vm = PrayerViewModel(app)
    val before = vm.uiState.value.tasbihTotal
    rule.mainClock.autoAdvance = false
    rule.setContent { MyApplicationTheme { MainAppScreen(viewModel = vm) } }
    rule.onNodeWithTag("nav_tab_duas").performClick()
    rule.mainClock.advanceTimeBy(1500)
    rule.onNodeWithTag("open_tasbih").performClick()
    rule.mainClock.advanceTimeBy(1500)
    assertEquals(NavTab.TASBIH, vm.uiState.value.currentTab)
    rule.onNodeWithTag("tasbih_counter_tap_area").performClick()
    assertEquals(before + 1, vm.uiState.value.tasbihTotal)
    rule.onNodeWithTag("tasbih_back").performClick()
    rule.mainClock.advanceTimeBy(1500)
    assertEquals(NavTab.DUAS, vm.uiState.value.currentTab)
  }
}
