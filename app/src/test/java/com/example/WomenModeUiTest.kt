package com.example

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PrayerTime
import com.example.data.model.PrayerType
import com.example.notification.PrayerNotifications
import com.example.ui.components.PrayerTimeCard
import com.example.ui.components.WomenModeControls
import com.example.ui.theme.*
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class WomenModeUiTest {
  @get:Rule val rule = createComposeRule()
  private fun controls(ar: Boolean, large: Boolean) {
    val ctx = PrayerNotifications.langContext(ApplicationProvider.getApplicationContext<Context>(), ar)
    val enabled = mutableStateOf(false)
    val active = mutableStateOf(false)
    val days = mutableIntStateOf(7)
    rule.setContent {
      MyApplicationTheme {
        CompositionLocalProvider(LocalContext provides ctx,
          LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
          LocalDensity provides Density(LocalDensity.current.density, if (large) 1.3f else 1f)) {
          Column(Modifier.fillMaxSize().background(SakeenNavyDark).verticalScroll(rememberScrollState()).padding(20.dp)) {
            WomenModeControls(enabled.value, active.value, days.intValue, System.currentTimeMillis() + 7 * 86_400_000L, ar,
              { enabled.value = it }, { days.intValue = it }, { active.value = true }, { active.value = false })
          }
        }
      }
    }
    rule.onNodeWithTag("women_start").assertDoesNotExist()
    rule.onNodeWithTag("women_mode_switch").performClick()
    rule.onNodeWithTag("women_days_more").performScrollTo().performClick().performClick()
    rule.runOnIdle { assertEquals(9, days.intValue) }
    rule.onNodeWithTag("women_start").performScrollTo().assertIsDisplayed()
    rule.onRoot().captureRoboImage("build/women-mode/${if (ar) "ar" else "en"}_setup.png")
    rule.onNodeWithTag("women_start").performClick()
    rule.onNodeWithTag("women_active").performScrollTo().assertIsDisplayed()
    rule.onRoot().captureRoboImage("build/women-mode/${if (ar) "ar" else "en"}_active.png")
    rule.onNodeWithTag("women_end").performScrollTo().performClick()
    rule.onNodeWithTag("women_start").performScrollTo().assertIsDisplayed()
  }
  @Test @Config(qualifiers = "en-w393dp-h873dp-xxhdpi")
  fun arabicOnEnglishPhone() = controls(true, false)
  @Test @Config(qualifiers = "en-w320dp-h640dp-xhdpi")
  fun englishSmallPhoneWithLargeText() = controls(false, true)

  @Test @Config(qualifiers = "ar-w393dp-h873dp-xxhdpi")
  fun pinkCheckIsExcusedAndCanBeUnmarked() {
    val marked = mutableStateOf(false)
    val ctx = PrayerNotifications.langContext(ApplicationProvider.getApplicationContext<Context>(), true)
    rule.setContent {
      MyApplicationTheme {
        CompositionLocalProvider(LocalContext provides ctx, LocalLayoutDirection provides LayoutDirection.Rtl) {
          Column(Modifier.fillMaxSize().background(SakeenNavyDark).padding(20.dp)) {
            PrayerTimeCard(PrayerTime(PrayerType.DHUHR, Calendar.getInstance().apply { add(Calendar.HOUR, -1) }), false, true,
              false, onToggleNotification = {}, isPrayed = marked.value, isExcused = marked.value, excusedMode = true,
              onTogglePrayed = { marked.value = !marked.value })
          }
        }
      }
    }
    rule.onNodeWithTag("prayed_toggle_dhuhr").performClick()
    rule.onNodeWithContentDescription(ctx.getString(R.string.women_mark_excused)).assertExists()
    rule.onRoot().captureRoboImage("build/women-mode/pink_check.png")
    rule.onNodeWithTag("prayed_toggle_dhuhr").performClick()
    rule.runOnIdle { assertEquals(false, marked.value) }
  }
}
