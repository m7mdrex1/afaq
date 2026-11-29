package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.LayoutDirection
import com.example.ui.screens.DailyPrayedCounter
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.NavTab
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** These components must honor their language flag independently of the host activity's locale. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LanguageComponentsTest {
  @get:Rule val rule = createComposeRule()

  private fun exerciseLanguage(initialArabic: Boolean) {
    val arabic = mutableStateOf(initialArabic)
    val count = mutableIntStateOf(0)
    rule.mainClock.autoAdvance = false
    rule.setContent {
      MyApplicationTheme {
        CompositionLocalProvider(LocalLayoutDirection provides if (arabic.value) LayoutDirection.Rtl else LayoutDirection.Ltr) {
          Column {
            DailyPrayedCounter(count.intValue, arabic.value)
            SakeenNavigationBar(NavTab.PRAYER, arabic.value, {})
          }
        }
      }
    }
    for (ar in listOf(initialArabic, !initialArabic, initialArabic)) {
      rule.runOnIdle {
        arabic.value = ar
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
      }
      rule.mainClock.advanceTimeBy(500)
      val labels = if (ar) listOf("مواقيت", "القبلة", "الذكر", "السنة", "الإعدادات")
        else listOf("Prayer", "Qibla", "Athkar", "Sunnah", "Settings")
      labels.forEach { rule.onNodeWithText(it).assertExists() }
      for (done in listOf(0, 3, 5)) {
        rule.runOnIdle {
          count.intValue = done
          androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        }
        rule.mainClock.advanceTimeBy(500)
        val expected = when {
          ar && done == 5 -> "أتممت صلوات اليوم الخمس 🤲"
          done == 5 -> "All five prayers done today 🤲"
          ar -> "صليت $done من 5 صلوات اليوم"
          else -> "$done of 5 prayers today"
        }
        rule.onNodeWithText(expected).assertExists()
      }
    }
  }

  @Test @Config(qualifiers = "en-w393dp-h873dp-xxhdpi")
  fun arabicLabelsOnEnglishHost() = exerciseLanguage(true)

  @Test @Config(qualifiers = "ar-w393dp-h873dp-xxhdpi")
  fun englishLabelsOnArabicHost() = exerciseLanguage(false)
}
