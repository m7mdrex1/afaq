package com.example.ui.components

import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.annotation.StringRes
import com.example.R

import androidx.compose.ui.res.stringResource

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CalculationSettings
import com.example.data.model.PrayerAlert
import com.example.data.model.PrayerType
import com.example.data.sensor.SunPosition
import com.example.ui.theme.SakeenBlue
import com.example.ui.theme.SakeenCardBg
import com.example.ui.theme.SakeenCardBorder
import com.example.ui.theme.SakeenGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.viewmodel.PrayerViewModel
import com.example.ui.viewmodel.SettingsSection
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

private data class SectionInfo(
  val section: SettingsSection,
  @StringRes val title: Int,
  @StringRes val sub: Int,
  val icon: ImageVector,
  val tint: Color
)

private val sections = listOf(
  SectionInfo(SettingsSection.TIMES, R.string.settings_sec_times_title, R.string.settings_sec_times_sub, Icons.Default.AccessTime, Color(0xFF5B8DEF)),
  SectionInfo(SettingsSection.ADHAN, R.string.settings_sec_adhan_title, R.string.settings_sec_adhan_sub, Icons.Default.VolumeUp, Color(0xFFF59E0B)),
  SectionInfo(SettingsSection.REMINDERS, R.string.settings_sec_reminders_title, R.string.settings_sec_reminders_sub, Icons.Default.NotificationsActive, Color(0xFFEF6F6C)),
  SectionInfo(SettingsSection.QIBLA, R.string.settings_sec_qibla_title, R.string.settings_sec_qibla_sub, Icons.Default.Explore, Color(0xFF10B981)),
  SectionInfo(SettingsSection.ATHKAR, R.string.settings_sec_athkar_title, R.string.settings_sec_athkar_sub, Icons.Default.AutoAwesome, Color(0xFFA78BFA)),
  SectionInfo(SettingsSection.RAMADAN, R.string.settings_sec_ramadan_title, R.string.settings_sec_ramadan_sub, Icons.Default.NightsStay, Color(0xFFE9B949)),
  SectionInfo(SettingsSection.FASTING, R.string.settings_sec_fasting_title, R.string.settings_sec_fasting_sub, Icons.Default.WbTwilight, Color(0xFFE9B949)),
  SectionInfo(SettingsSection.TRAVEL, R.string.settings_sec_travel_title, R.string.settings_sec_travel_sub, Icons.Default.Flight, Color(0xFF2DD4BF)),
  SectionInfo(SettingsSection.DISPLAY, R.string.settings_sec_display_title, R.string.settings_sec_display_sub, Icons.Default.Palette, Color(0xFF2DD4BF)),
  SectionInfo(SettingsSection.WIDGET, R.string.settings_sec_widget_title, R.string.settings_sec_widget_sub, Icons.Default.Widgets, Color(0xFFFBBF24)),
  SectionInfo(SettingsSection.WOMEN, R.string.women_title, R.string.women_settings_sub, Icons.Default.PersonOutline, Color(0xFF94A3B8)),
  SectionInfo(SettingsSection.ABOUT, R.string.settings_sec_about_title, R.string.settings_sec_about_sub, Icons.Default.Info, Color(0xFF94A3B8))
)

@Composable
fun SettingsHeader(section: SettingsSection, onBack: () -> Unit) {
  val info = sections.firstOrNull { it.section == section }
  Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    if (info != null) {
      Surface(
        shape = CircleShape, color = SakeenCardBg, border = BorderStroke(1.dp, SakeenCardBorder),
        modifier = Modifier.minimumInteractiveComponentSize().size(40.dp).clip(CircleShape).clickable(onClick = onBack).testTag("settings_back")
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.a11y_back), tint = TextWhite, modifier = Modifier.size(20.dp))
        }
      }
      Spacer(Modifier.width(12.dp))
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = info?.let { stringResource(it.title) } ?: (stringResource(R.string.settings_settings)),
        color = TextWhite, fontSize = 22.sp, fontWeight = FontWeight.Bold
      )
      if (info != null) Text(
        text = stringResource(info.sub),
        color = TextMuted, fontSize = 12.sp
      )
    }
  }
}

private data class HubGroup(@StringRes val title: Int, val items: List<SettingsSection>)

private val hubGroups = listOf(
  HubGroup(R.string.settings_hub_prayer, listOf(SettingsSection.TIMES, SettingsSection.ADHAN, SettingsSection.REMINDERS)),
  HubGroup(R.string.settings_hub_worship, listOf(SettingsSection.ATHKAR, SettingsSection.FASTING, SettingsSection.RAMADAN, SettingsSection.TRAVEL, SettingsSection.QIBLA)),
  HubGroup(R.string.settings_hub_look, listOf(SettingsSection.DISPLAY, SettingsSection.WIDGET)),
  HubGroup(R.string.settings_hub_general, listOf(SettingsSection.WOMEN, SettingsSection.ABOUT))
)

@Composable
fun SettingsHub(onOpen: (SettingsSection) -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    for (group in hubGroups) {
      Text(
        stringResource(group.title), color = TextMuted, fontSize = 14.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp, start = 4.dp).semantics { heading() }
      )
      Surface(
        shape = RoundedCornerShape(18.dp), color = SakeenCardBg,
        border = BorderStroke(1.dp, SakeenCardBorder)
      ) {
        Column {
          group.items.forEachIndexed { index, id ->
            val info = sections.first { it.section == id }
            if (index > 0) HorizontalDivider(Modifier.padding(start = 62.dp), color = SakeenCardBorder)
            Row(
              modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpen(id) }
                .testTag("settings_section_${id.name.lowercase()}").padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Surface(shape = RoundedCornerShape(10.dp), color = info.tint.copy(alpha = 0.14f)) {
                Icon(info.icon, null, tint = if (com.example.ui.theme.AfaqPalette.light) TextMuted else info.tint, modifier = Modifier.padding(8.dp).size(20.dp))
              }
              Column(Modifier.weight(1f)) {
                Text(stringResource(info.title), color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(stringResource(info.sub), color = TextMuted, fontSize = 12.sp, lineHeight = 17.sp)
              }
              Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = TextMuted, modifier = Modifier.size(18.dp))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CardShell(content: @Composable () -> Unit) {
  Surface(
    shape = RoundedCornerShape(18.dp), color = SakeenCardBg, border = BorderStroke(1.dp, SakeenCardBorder),
    modifier = Modifier.fillMaxWidth()
  ) { Column(modifier = Modifier.padding(16.dp)) { content() } }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, role = Role.Switch, onValueChange = onChange).testTag(tag),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
      Spacer(Modifier.height(2.dp))
      Text(subtitle, color = TextMuted, fontSize = 12.sp, lineHeight = 16.sp)
    }
    Switch(
      checked = checked, onCheckedChange = null,
      colors = SwitchDefaults.colors(
        checkedThumbColor = Color.White, checkedTrackColor = SakeenBlue,
        uncheckedThumbColor = TextMuted, uncheckedTrackColor = com.example.ui.theme.SurfaceAlt
      )
    )
  }
}

@Composable
fun SilentModeCard(settings: CalculationSettings, onToggle: (PrayerAlert, Boolean) -> Unit) {
  CardShell {
    Text(stringResource(R.string.settings_play_adhan_in_silent_mode), color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(4.dp))
    Text(stringResource(R.string.settings_silent_prayers_hint), color = TextMuted, fontSize = 12.sp, lineHeight = 17.sp)
    Spacer(Modifier.height(10.dp))

    for (prayer in PrayerAlert.entries) {
      HorizontalDivider(color = SakeenCardBorder)
      val checked = prayer in settings.adhanInSilentMode
      Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
          .toggleable(checked, role = Role.Switch) { onToggle(prayer, it) }
          .testTag("adhan_silent_${prayer.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(prayerAlertName(prayer), color = TextWhite, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(
          checked = checked, onCheckedChange = null,
          colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White, checkedTrackColor = SakeenBlue,
            uncheckedThumbColor = TextMuted, uncheckedTrackColor = com.example.ui.theme.SurfaceAlt
          )
        )
      }
    }
  }
}

@Composable
internal fun prayerAlertName(prayer: PrayerAlert): String = stringResource(
  when (prayer) {
    PrayerAlert.FAJR -> R.string.notif_prayer_fajr
    PrayerAlert.DHUHR -> R.string.notif_prayer_dhuhr
    PrayerAlert.FRIDAY -> R.string.notif_prayer_jumuah
    PrayerAlert.ASR -> R.string.notif_prayer_asr
    PrayerAlert.MAGHRIB -> R.string.notif_prayer_maghrib
    PrayerAlert.ISHA -> R.string.notif_prayer_isha
  }
)

@Composable
fun AlarmTimingCard(settings: com.example.data.model.CalculationSettings, onUpdate: (com.example.data.model.CalculationSettings) -> Unit) {
  CardShell {
    SwitchRow(
      title = stringResource(R.string.alarm_priority_title),
      subtitle = stringResource(if (settings.prioritizeAlarmTiming) R.string.alarm_priority_on else R.string.alarm_priority_off),
      checked = settings.prioritizeAlarmTiming,
      tag = "alarm_clock_priority"
    ) { onUpdate(settings.copy(prioritizeAlarmTiming = it)) }
  }
}

/**
 * "Match my mosque": the user types the times printed on the mosque / Endowment timetable,
 * and the app derives the per-prayer minute offsets. Offsets are day-independent, so one
 * calibration keeps every future day in line with the official timetable.
 */
@Composable
fun MosqueCalibrationCard(viewModel: PrayerViewModel, isArabic: Boolean) {
  val ctx = LocalContext.current
  val ui by viewModel.uiState.collectAsState()
  val prayers = ui.schedule?.prayers?.filter { it.type.isObligatory } ?: emptyList()
  val input = remember { mutableStateMapOf<PrayerType, String>() }
  CardShell {
    Text(stringResource(R.string.settings_match_your_mosque_timetable), color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(4.dp))
    Text(
      stringResource(R.string.settings_type_the_times_printed_on),
      color = TextMuted, fontSize = 12.sp, lineHeight = 17.sp
    )
    Spacer(Modifier.height(10.dp))
    prayers.forEach { p ->
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(if (isArabic) p.type.arabicName else p.type.englishName, color = TextWhite, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(p.formatTime(ui.settings.is24HourFormat, isArabic), color = TextMuted, fontSize = 13.sp, modifier = Modifier.width(78.dp), textAlign = TextAlign.Center)
        OutlinedTextField(
          value = input[p.type] ?: "",
          onValueChange = { v -> input[p.type] = v.filter { it.isDigit() || it == ':' }.take(5) },
          placeholder = { Text("00:00", color = TextMuted, fontSize = 13.sp) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.width(96.dp).testTag("mosque_time_${p.type.name.lowercase()}"),
          shape = RoundedCornerShape(12.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = TextWhite, unfocusedTextColor = TextWhite,
            focusedBorderColor = SakeenBlue, unfocusedBorderColor = SakeenCardBorder
          )
        )
      }
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Button(
        onClick = {
          var s = ui.settings
          var changed = 0
          prayers.forEach { p ->
            val diff = mosqueDiffMinutes(input[p.type], p.time) ?: return@forEach
            changed++
            s = when (p.type) {
              PrayerType.FAJR -> s.copy(fajrOffsetMinutes = s.fajrOffsetMinutes + diff)
              PrayerType.DHUHR -> s.copy(dhuhrOffsetMinutes = s.dhuhrOffsetMinutes + diff)
              PrayerType.ASR -> s.copy(asrOffsetMinutes = s.asrOffsetMinutes + diff)
              PrayerType.MAGHRIB -> s.copy(maghribOffsetMinutes = s.maghribOffsetMinutes + diff)
              PrayerType.ISHA -> s.copy(ishaOffsetMinutes = s.ishaOffsetMinutes + diff)
              else -> s
            }
          }
          if (changed > 0) {
            viewModel.updateSettings(s)
            input.clear()
          }
          Toast.makeText(ctx, if (changed > 0) ctx.getString(R.string.settings_adjusted_n_prayers, changed) else ctx.getString(R.string.settings_enter_a_time_like_4), Toast.LENGTH_SHORT).show()
        },
        colors = ButtonDefaults.buttonColors(containerColor = SakeenBlue),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(1f).testTag("mosque_apply")
      ) { Text(stringResource(R.string.settings_apply), fontWeight = FontWeight.Bold) }
      OutlinedButton(
        onClick = {
          viewModel.updateSettings(ui.settings.copy(fajrOffsetMinutes = 0, dhuhrOffsetMinutes = 0, asrOffsetMinutes = 0, maghribOffsetMinutes = 0, ishaOffsetMinutes = 0))
        },
        shape = RoundedCornerShape(12.dp)
      ) { Text(stringResource(R.string.settings_reset), color = TextWhite) }
    }
  }
}

/**
 * Minutes to add so [computed] matches the typed mosque time. "h:mm" is read as whichever of
 * h / h+12 is closest to the computed time, so both 12- and 24-hour input work.
 */
internal fun mosqueDiffMinutes(text: String?, computed: Calendar): Int? {
  val t = text?.trim() ?: return null
  val parts = if (':' in t) t.split(':') else if (t.length in 3..4) listOf(t.dropLast(2), t.takeLast(2)) else return null
  val h = parts.getOrNull(0)?.toIntOrNull() ?: return null
  val m = parts.getOrNull(1)?.toIntOrNull() ?: return null
  if (h !in 0..23 || m !in 0..59) return null
  val c = computed.get(Calendar.HOUR_OF_DAY) * 60 + computed.get(Calendar.MINUTE)
  val diff = listOf(h, (h + 12) % 24).map { hh -> hh * 60 + m - c }.minBy { abs(it) }
  return diff.takeIf { abs(it) <= 60 }
}

/** Compass settings: sun calibration (true bearing from astronomy) and reset. */
@Composable
fun QiblaSettingsCard(viewModel: PrayerViewModel, isArabic: Boolean) {
  val ctx = LocalContext.current
  val ui by viewModel.uiState.collectAsState()
  val compass by viewModel.compass.collectAsState()
  // stop on ON_STOP (background / screen off) too, not only when leaving the composition
  androidx.lifecycle.compose.LifecycleStartEffect(Unit) {
    viewModel.startCompass()
    onStopOrDispose { viewModel.stopCompass() }
  }
  val sun = SunPosition.at(System.currentTimeMillis(), ui.location.latitude, ui.location.longitude)
  CardShell {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(Icons.Default.WbSunny, contentDescription = null, tint = SakeenGold, modifier = Modifier.size(22.dp))
      Spacer(Modifier.width(8.dp))
      Text(stringResource(R.string.settings_calibrate_with_the_sun), color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
    Spacer(Modifier.height(6.dp))
    Text(
      stringResource(R.string.settings_most_accurate_the_sun_s),
      color = TextMuted, fontSize = 12.sp, lineHeight = 17.sp
    )
    Spacer(Modifier.height(10.dp))
    Text(
      stringResource(R.string.settings_sun_now, sun.azimuth.roundToInt(), sun.altitude.roundToInt()),
      color = SakeenGold, fontSize = 12.sp
    )
    Text(
      stringResource(R.string.settings_compass_reading, compass.azimuth.roundToInt(), "%+.0f".format(compass.calibrationOffset)),
      color = TextMuted, fontSize = 12.sp
    )
    Spacer(Modifier.height(10.dp))
    Button(
      enabled = sun.altitude >= 2.0,
      onClick = {
        val off = viewModel.calibrateWithSun()
        Toast.makeText(
          ctx,
          if (off != null) ctx.getString(R.string.settings_calibrated_offset, "%+.0f".format(off))
          else ctx.getString(R.string.settings_wait_for_the_compass_then),
          Toast.LENGTH_SHORT
        ).show()
      },
      colors = ButtonDefaults.buttonColors(containerColor = SakeenBlue),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth().testTag("sun_calibrate")
    ) {
      Text(
        if (sun.altitude >= 2.0) (stringResource(R.string.settings_phone_points_at_the_sun))
        else (stringResource(R.string.settings_sun_is_down_daytime_only)),
        fontWeight = FontWeight.Bold
      )
    }
    OutlinedButton(
      onClick = { viewModel.resetCompassCalibration() },
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth()
    ) { Text(stringResource(R.string.settings_reset_calibration), color = TextWhite) }
    Spacer(Modifier.height(10.dp))
    Text(
      stringResource(R.string.settings_if_accuracy_is_low_move),
      color = TextMuted, fontSize = 11.sp
    )
  }
}


/** Asr school (Hanafi / majority) + "automatic by country" for the calculation method. */
@Composable
fun AsrAndAutoCard(viewModel: PrayerViewModel, isArabic: Boolean) {
  val ui by viewModel.uiState.collectAsState()
  val s = ui.settings
  val country = com.example.data.calculator.RegionalDefaults.countryOf(ui.location)
  CardShell {
    Text(stringResource(R.string.settings_asr_time_school), color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      listOf(
        com.example.data.model.JuristicMethod.SHAFI_MALIKI_HANBALI to (stringResource(R.string.settings_standard_n_1_shadow)),
        com.example.data.model.JuristicMethod.HANAFI to (stringResource(R.string.settings_hanafi_n_2_shadow))
      ).forEach { (m, label) ->
        val sel = s.juristicMethod == m
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (sel) SakeenBlue else com.example.ui.theme.SurfaceChip,
          modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
            .clickable { viewModel.updateSettings(s.copy(juristicMethod = m, asrChosenManually = true)) }
            .testTag("asr_${m.name.lowercase()}")
        ) {
          Text(label, color = if (sel) Color.White else TextMuted, fontSize = 13.sp, textAlign = TextAlign.Center,
            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.padding(vertical = 10.dp))
        }
      }
    }
    Spacer(Modifier.height(14.dp))
    SwitchRow(
      title = stringResource(R.string.settings_automatic_for_my_country),
      subtitle = (stringResource(R.string.settings_uses_your_country_s_official)) +
        (country?.let { " ($it)" } ?: ""),
      checked = !s.methodChosenManually, tag = "auto_method_switch"
    ) { auto ->
      val base = s.copy(methodChosenManually = !auto)
      viewModel.updateSettings(if (auto) com.example.data.calculator.RegionalDefaults.apply(base, ui.location) else base)
    }
  }
}


/** Dark (default) / light app theme. */
@Composable
fun ThemeCard(isArabic: Boolean) {
  val ctx = LocalContext.current
  val light = com.example.ui.theme.AfaqPalette.light
  CardShell {
    SwitchRow(
      title = stringResource(R.string.settings_light_theme),
      subtitle = stringResource(R.string.settings_dark_is_the_default),
      checked = light, tag = "light_theme_switch"
    ) {
      com.example.ui.theme.AfaqPalette.light = it
      com.example.data.SettingsStore.setLightTheme(ctx, it)
    }
  }
}
