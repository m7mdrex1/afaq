package com.example.ui.components

import com.example.R

import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SettingsStore
import com.example.ui.theme.SakeenBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.widget.AfaqWidget

/** Settings → Widget: which dates to show and in which language. Applies to placed widgets immediately. */
@Composable
fun WidgetSettingsCard(isArabic: Boolean, modifier: Modifier = Modifier) {
  val context = LocalContext.current
  var hijriLang by remember { mutableStateOf(SettingsStore.widgetHijriLang(context)) }
  var gregLang by remember { mutableStateOf(SettingsStore.widgetGregorianLang(context)) }
  var digits by remember { mutableStateOf(SettingsStore.widgetDigits(context)) }
  var names by remember { mutableStateOf(SettingsStore.widgetNamesLang(context)) }
  var clockMode by remember { mutableStateOf(SettingsStore.widgetClockMode(context)) }
  var clockSize by remember { mutableStateOf(SettingsStore.widgetClockSize(context)) }
  var clockBold by remember { mutableStateOf(SettingsStore.widgetClockBold(context)) }
  var clockCentered by remember { mutableStateOf(SettingsStore.widgetClockCentered(context)) }
  var sunrise by remember { mutableStateOf(SettingsStore.widgetShowSunrise(context)) }
  var style by remember { mutableStateOf(SettingsStore.widgetStyle(context)) }
  var showHijri by remember { mutableStateOf(SettingsStore.widgetShowHijri(context)) }
  var showGreg by remember { mutableStateOf(SettingsStore.widgetShowGregorian(context)) }
  fun save() {
    SettingsStore.setWidgetOptions(context, hijriLang, gregLang, showHijri, showGreg)
    SettingsStore.setWidgetDigits(context, digits)
    SettingsStore.setWidgetStyle(context, style)
    SettingsStore.setWidgetShowSunrise(context, sunrise)
    SettingsStore.setWidgetNamesLang(context, names)
    SettingsStore.setWidgetClockMode(context, clockMode)
    SettingsStore.setWidgetClockSize(context, clockSize)
    SettingsStore.setWidgetClockBold(context, clockBold)
    SettingsStore.setWidgetClockCentered(context, clockCentered)
    AfaqWidget.requestUpdate(context)
  }

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = com.example.ui.theme.SakeenCardBg),
    border = BorderStroke(1.dp, SakeenBlue.copy(alpha = 0.3f)),
    modifier = modifier.fillMaxWidth()
  ) {
    Column(Modifier.padding(16.dp)) {
      Text(stringResource(R.string.widget_home_screen_widget), color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
      Text(
        stringResource(R.string.widget_clock_dates_and_prayer_times),
        color = TextMuted, fontSize = 11.sp
      )
      Spacer(Modifier.height(10.dp))
      Text(stringResource(R.string.widget_widget_background), color = TextWhite, fontSize = 13.sp)
      Spacer(Modifier.height(6.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(
          Triple("dark", stringResource(R.string.widget_dark), Color(0xFF111725)),
          Triple("glass", stringResource(R.string.widget_glass), Color(0x66111725)),
          Triple("blue", stringResource(R.string.widget_blue), Color(0xFF1E3A8A)),
          Triple("black", stringResource(R.string.widget_black), Color(0xFF000000))
        ).forEach { (key, label, swatch) ->
          val selected = style == key
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = swatch,
            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) SakeenBlue else com.example.ui.theme.SurfaceChip),
            modifier = Modifier.weight(1f).clickable { style = key; save() }
          ) {
            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
              textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.padding(vertical = 10.dp))
          }
        }
      }
      Spacer(Modifier.height(10.dp))
      Text(stringResource(R.string.widget_clock_size), color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
      Spacer(Modifier.height(6.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(
          "standard" to stringResource(R.string.widget_clock_standard),
          "large" to stringResource(R.string.widget_clock_large),
          "extra_large" to stringResource(R.string.widget_clock_extra_large)
        ).forEach { (key, label) ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (clockSize == key) SakeenBlue else com.example.ui.theme.SurfaceChip,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).clickable { clockSize = key; save() }
          ) {
            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
              Text(label, color = if (clockSize == key) Color.White else TextMuted, fontSize = 12.sp,
                fontWeight = if (clockSize == key) FontWeight.Bold else FontWeight.Normal, textAlign = TextAlign.Center)
            }
          }
        }
      }
      ToggleRow(stringResource(R.string.widget_clock_bold), clockBold) { clockBold = it; save() }
      ToggleRow(stringResource(R.string.widget_clock_centered), clockCentered) { clockCentered = it; save() }
      Text(stringResource(R.string.widget_clock_centered_desc), color = TextMuted, fontSize = 11.sp,
        lineHeight = 15.sp, modifier = Modifier.padding(bottom = 8.dp))
      ToggleRow(stringResource(R.string.widget_show_sunrise), sunrise) { sunrise = it; save() }
      ToggleRow(stringResource(R.string.widget_show_hijri_date), showHijri) { showHijri = it; save() }
      ToggleRow(stringResource(R.string.widget_show_gregorian_date), showGreg) { showGreg = it; save() }
      Spacer(Modifier.height(8.dp))
      LangChooser(stringResource(R.string.widget_prayer_names_language), names, isArabic) { names = it; save() }
      Spacer(Modifier.height(10.dp))
      LangChooser(stringResource(R.string.widget_hijri_date_language), hijriLang, isArabic) { hijriLang = it; save() }
      Spacer(Modifier.height(10.dp))
      LangChooser(stringResource(R.string.widget_gregorian_date_language), gregLang, isArabic) { gregLang = it; save() }
      Spacer(Modifier.height(10.dp))
      Text(stringResource(R.string.widget_clock_countdown), color = TextWhite, fontSize = 13.sp)
      Spacer(Modifier.height(6.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(
          "system" to (stringResource(R.string.widget_system_clock_recommended)),
          "app" to (stringResource(R.string.widget_custom_digits))
        ).forEach { (key, label) ->
          val selected = clockMode == key
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (selected) SakeenBlue else com.example.ui.theme.SurfaceChip,
            modifier = Modifier.weight(1f).clickable { clockMode = key; save() }
          ) {
            Text(label, color = if (selected) Color.White else TextMuted, fontSize = 12.sp,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
              textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.padding(vertical = 8.dp))
          }
        }
      }
      Text(
        if (clockMode == "system") (stringResource(R.string.widget_drawn_by_the_phone_itself))
        else (stringResource(R.string.widget_uses_the_digits_below_but)),
        color = TextMuted, fontSize = 11.sp, lineHeight = 15.sp, modifier = Modifier.padding(top = 4.dp)
      )
      Spacer(Modifier.height(10.dp))
      Text(stringResource(R.string.widget_widget_digits), color = TextWhite, fontSize = 13.sp)
      Spacer(Modifier.height(6.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf("en" to (stringResource(R.string.widget_english_123)), "ar" to (stringResource(R.string.widget_arabic))).forEach { (key, label) ->
          val selected = digits == key
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (selected) SakeenBlue else com.example.ui.theme.SurfaceChip,
            modifier = Modifier.weight(1f).clickable { digits = key; save() }
          ) {
            Text(label, color = if (selected) Color.White else TextMuted, fontSize = 12.sp,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
              textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.padding(vertical = 8.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(label, color = TextWhite, fontSize = 13.sp, modifier = Modifier.weight(1f))
    Switch(
      checked = checked, onCheckedChange = onChange,
      colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SakeenBlue,
        uncheckedThumbColor = TextMuted, uncheckedTrackColor = com.example.ui.theme.SurfaceAlt)
    )
  }
}

@Composable
private fun LangChooser(title: String, value: String, isArabic: Boolean, onPick: (String) -> Unit) {
  Text(title, color = TextWhite, fontSize = 13.sp)
  Spacer(Modifier.height(6.dp))
  Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
    listOf(
      "app" to (stringResource(R.string.widget_app_language)),
      "ar" to "العربية",
      "en" to "English"
    ).forEach { (key, label) ->
      val selected = value == key
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) SakeenBlue else com.example.ui.theme.SurfaceChip,
        modifier = Modifier.weight(1f).clickable { onPick(key) }
      ) {
        Text(
          label, color = if (selected) Color.White else TextMuted, fontSize = 12.sp,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
          textAlign = TextAlign.Center, maxLines = 1,
          modifier = Modifier.padding(vertical = 8.dp)
        )
      }
    }
  }
}
