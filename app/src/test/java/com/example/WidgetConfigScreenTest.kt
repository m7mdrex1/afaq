package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.SettingsStore
import com.example.ui.theme.MyApplicationTheme
import com.example.widget.WidgetConfigScreen
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class WidgetConfigScreenTest {
  @get:Rule val rule = createComposeRule()

  private fun checkPinnedAction(arabic: Boolean, fontScale: Float, name: String) {
    val context = ApplicationProvider.getApplicationContext<Context>()
    SettingsStore.setArabic(context, arabic)
    var doneClicks = 0
    rule.setContent {
      MyApplicationTheme {
        CompositionLocalProvider(
          LocalDensity provides Density(LocalDensity.current.density, fontScale),
          LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
          WidgetConfigScreen(isArabic = arabic, onDone = { doneClicks++ })
        }
      }
    }
    val done = rule.onNodeWithTag("widget_config_done")
    val scroll = rule.onNodeWithTag("widget_config_scroll")
    val original = done.assertIsDisplayed().assertHasClickAction().fetchSemanticsNode().boundsInRoot
    done.performClick()
    rule.runOnIdle { assertEquals("Done works without scrolling", 1, doneClicks) }
    rule.onRoot().captureRoboImage("build/widget-editor/${name}_top.png")

    scroll.performTouchInput { swipeUp() }
    done.assertIsDisplayed()
    assertEquals("Button stays fixed after a swipe", original, done.fetchSemanticsNode().boundsInRoot)
    assertTrue("The options actually scrolled", scroll.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value() > 0f)
    rule.onRoot().captureRoboImage("build/widget-editor/${name}_middle.png")

    val lastOption = rule.onNodeWithText(context.getString(R.string.widget_english_123))
    lastOption.performScrollTo().assertIsDisplayed()
    rule.onNodeWithText(context.getString(R.string.widget_config_title)).assertIsNotDisplayed()
    assertTrue("The last option is above the fixed button", lastOption.fetchSemanticsNode().boundsInRoot.bottom <= original.top)
    assertEquals("Button stays fixed at the end of the options", original, done.fetchSemanticsNode().boundsInRoot)
    done.assertIsDisplayed().performClick()
    rule.runOnIdle { assertEquals("Done still works at the end", 2, doneClicks) }
    rule.onRoot().captureRoboImage("build/widget-editor/${name}_bottom.png")
  }

  @Test @Config(qualifiers = "ar-w393dp-h873dp-xxhdpi")
  fun arabicDoneIsPinnedAtEveryScrollPosition() = checkPinnedAction(true, 1f, "ar_phone")

  @Test @Config(qualifiers = "en-w320dp-h640dp-xhdpi")
  fun englishDoneIsPinnedOnASmallPhoneWithLargeText() = checkPinnedAction(false, 1.3f, "en_small_large_text")

  @Test @Config(qualifiers = "ar-w640dp-h360dp-xhdpi")
  fun arabicDoneIsPinnedInAShortLandscapeWindow() = checkPinnedAction(true, 1.3f, "ar_landscape_large_text")
}
