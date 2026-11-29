@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SettingsStore
import com.example.ui.components.WidgetSettingsCard
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SakeenBlue
import com.example.ui.theme.SakeenNavyDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

/**
 * Widget editor. Opened by the launcher when a widget is added, and on Android 12+ from the
 * widget's long-press "Edit / Settings" (widgetFeatures=reconfigurable). Changes apply live.
 */
class WidgetConfigActivity : ComponentActivity() {
  override fun attachBaseContext(newBase: android.content.Context) {
    super.attachBaseContext(com.example.ramadan.Ramadan.localized(newBase))
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    com.example.ui.theme.AfaqPalette.light = SettingsStore.lightTheme(this)
    val id = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
      ?: AppWidgetManager.INVALID_APPWIDGET_ID
    val ok = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
    // Placing the widget must succeed even if the user just backs out of the editor.
    setResult(RESULT_OK, ok)
    val ar = SettingsStore.isArabic(this)
    setContent {
      MyApplicationTheme {
        CompositionLocalProvider(LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr) {
          WidgetConfigScreen(isArabic = ar, onDone = {
            AfaqWidget.requestUpdate(this@WidgetConfigActivity)
            finish()
          })
        }
      }
    }
  }
}

@Composable
internal fun WidgetConfigScreen(isArabic: Boolean, onDone: () -> Unit) {
  Column(
    Modifier.fillMaxSize().background(SakeenNavyDark).statusBarsPadding().navigationBarsPadding()
      .semantics { testTagsAsResourceId = true }
  ) {
    Column(
      Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
        .testTag("widget_config_scroll").padding(20.dp)
    ) {
      Text(stringResource(com.example.R.string.widget_config_title), color = TextWhite, fontSize = 22.sp, fontWeight = FontWeight.Bold)
      Text(stringResource(com.example.R.string.widget_config_hint), color = TextMuted, fontSize = 12.sp)
      Spacer(Modifier.height(16.dp))
      WidgetSettingsCard(isArabic = isArabic)
    }
    Button(
      onClick = onDone,
      colors = ButtonDefaults.buttonColors(containerColor = SakeenBlue),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp)
        .fillMaxWidth().heightIn(min = 48.dp).testTag("widget_config_done")
    ) {
      Text(stringResource(com.example.R.string.widget_config_done), fontWeight = FontWeight.Bold)
    }
  }
}
