package com.example

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.SettingsStore
import com.example.ui.components.WidgetSettingsCard
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "en-w393dp-h873dp-xxhdpi")
class WidgetSettingsControlTest {
  @get:Rule val rule = createComposeRule()

  @Test fun clockControlsSaveTheSelectedAppearance() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    SettingsStore.setWidgetClockSize(app, "standard")
    SettingsStore.setWidgetClockBold(app, true)
    SettingsStore.setWidgetClockCentered(app, false)
    rule.setContent {
      MyApplicationTheme {
        Column(Modifier.verticalScroll(rememberScrollState())) { WidgetSettingsCard(isArabic = false) }
      }
    }
    rule.onNodeWithText("Extra large").performScrollTo().performClick()
    assertEquals("extra_large", SettingsStore.widgetClockSize(app))
    rule.onNodeWithText("Bolder clock numbers").performScrollTo().performClick()
    assertFalse(SettingsStore.widgetClockBold(app))
    rule.onNodeWithText("Centered clock, dates above").performScrollTo().performClick()
    assertTrue(SettingsStore.widgetClockCentered(app))
  }
}
