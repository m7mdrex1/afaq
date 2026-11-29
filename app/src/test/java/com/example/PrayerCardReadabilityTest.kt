package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PrayerTime
import com.example.data.model.PrayerType
import com.example.ui.components.PrayerTimeCard
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.util.Calendar
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Regression: enlarged type must not truncate Friday's name/countdown beside the controls. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PrayerCardReadabilityTest {
  @get:Rule val rule = createComposeRule()

  private fun enlargedFriday(arabic: Boolean, fontScale: Float = 1.3f, cardWidth: Int = 320, highlighted: Boolean = true) {
    val ctx = ApplicationProvider.getApplicationContext<Context>()
    val title = ctx.getString(R.string.prayer_jum_a_salah)
    val countdown = if (arabic) "متبقي 5:19:00" else "5:19:00 left"
    val prayer = PrayerTime(PrayerType.DHUHR, Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 11); set(Calendar.MINUTE, 53) }, isNext = highlighted)
    var bellTaps = 0
    rule.mainClock.autoAdvance = false
    rule.setContent {
      val base = LocalDensity.current
      CompositionLocalProvider(
        LocalDensity provides Density(base.density, fontScale),
        LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr
      ) {
        MyApplicationTheme {
          Box(Modifier.width(cardWidth.dp)) {
            PrayerTimeCard(prayer, false, arabic, true, isFriday = true,
              remainingTimeFormatted = countdown, onToggleNotification = { bellTaps++ }, onTogglePrayed = {})
          }
        }
      }
    }
    rule.mainClock.advanceTimeBy(500)
    for (text in listOfNotNull(title, if (highlighted) countdown else null, prayer.formatTime(false, arabic))) {
      val layouts = mutableListOf<TextLayoutResult>()
      rule.onNodeWithText(text, useUnmergedTree = true).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
      assertTrue("Text layout exists: $text", layouts.isNotEmpty())
      // Check the visible text rather than paragraph width (which can include unused space).
      layouts.forEach { layout ->
        if (text == title) assertEquals("Friday's two words must stay on the same line", 1, layout.lineCount)
        assertFalse("Text must not lose any lines: $text", layout.multiParagraph.didExceedMaxLines)
        assertFalse("Text must not be ellipsized: $text", (0 until layout.lineCount).any { layout.isLineEllipsized(it) })
        assertEquals("Every character stays visible: $text", text.length, layout.getLineEnd(layout.lineCount - 1, visibleEnd = true))
      }
    }
    rule.onRoot().captureRoboImage("build/friday-cards/${if (arabic) "ar" else "en"}_${cardWidth}_${fontScale}_${highlighted}.png")
    rule.onNodeWithTag("notification_toggle_dhuhr").performClick()
    assertEquals("Bell remains independently tappable", 1, bellTaps)
  }

  @Test @Config(qualifiers = "ar-w360dp-h800dp-xhdpi")
  fun arabicFridayAtLargeFont() = enlargedFriday(true)

  @Test @Config(qualifiers = "en-w360dp-h800dp-xhdpi")
  fun englishFridayAtLargeFont() = enlargedFriday(false)

  @Test @Config(qualifiers = "ar-w393dp-h873dp-xxhdpi")
  fun arabicFridaySingleLineAtNormalPhoneSize() = enlargedFriday(true, 1f, 353)

  @Test @Config(qualifiers = "ar-w393dp-h873dp-xxhdpi")
  fun arabicFridaySingleLineWithoutHighlight() = enlargedFriday(true, 1f, 353, false)
}
