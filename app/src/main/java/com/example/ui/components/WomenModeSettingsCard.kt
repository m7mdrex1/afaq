package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.*
import com.example.ui.viewmodel.PrayerViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Intentionally discoverable only in Settings: no onboarding prompt, home badge or notification. */
@Composable
fun WomenModeSettingsCard(viewModel: PrayerViewModel) {
  val state by viewModel.uiState.collectAsState()
  WomenModeControls(state.womenModeEnabled, state.restActive, state.restDays, state.restUntil, state.isArabic,
    viewModel::setWomenModeEnabled, viewModel::setRestDays, viewModel::startRestPeriod, viewModel::endRestPeriod)
}

@Composable
internal fun WomenModeControls(
  enabled: Boolean, active: Boolean, days: Int, until: Long, arabic: Boolean,
  onEnabled: (Boolean) -> Unit, onDays: (Int) -> Unit, onStart: () -> Unit, onEnd: () -> Unit
) {
  Surface(shape = RoundedCornerShape(18.dp), color = SakeenCardBg, border = BorderStroke(1.dp, SakeenCardBorder), modifier = Modifier.fillMaxWidth()) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
      Row(Modifier.fillMaxWidth().toggleable(enabled, role = Role.Switch, onValueChange = onEnabled).testTag("women_mode_switch"), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
          Text(stringResource(R.string.women_title), color = RestPink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
          Text(stringResource(R.string.women_optional), color = TextMuted, fontSize = 12.sp, lineHeight = 17.sp)
        }
        Switch(checked = enabled, onCheckedChange = null, colors = SwitchDefaults.colors(checkedTrackColor = SakeenBlue))
      }
      if (enabled) {
        Text(stringResource(R.string.women_description), color = TextWhite, fontSize = 14.sp, lineHeight = 21.sp)
        if (active) {
          Surface(color = RestPink.copy(alpha = 0.10f), shape = RoundedCornerShape(12.dp)) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
              Text(stringResource(R.string.women_active), color = RestPink, fontWeight = FontWeight.Bold, modifier = Modifier.testTag("women_active"))
              val end = SimpleDateFormat("EEE, d MMM · h:mm a", if (arabic) Locale.forLanguageTag("ar-IQ") else Locale.US).format(Date(until))
              Text(stringResource(R.string.women_until, end), color = TextWhite, fontSize = 13.sp, lineHeight = 19.sp)
            }
          }
          OutlinedButton(onClick = onEnd, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("women_end")) {
            Text(stringResource(R.string.women_end), color = TextWhite)
          }
        } else {
          Text(stringResource(R.string.women_duration), color = TextWhite, fontWeight = FontWeight.SemiBold)
          Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = { onDays(days - 1) }, enabled = days > 1, modifier = Modifier.testTag("women_days_less")) {
              Icon(Icons.Default.Remove, stringResource(R.string.a11y_decrease), tint = if (days > 1) SakeenBlue else TextMuted)
            }
            Text(stringResource(R.string.women_days, days.toString()), color = TextWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.testTag("women_days_value"))
            IconButton(onClick = { onDays(days + 1) }, enabled = days < 30, modifier = Modifier.testTag("women_days_more")) {
              Icon(Icons.Default.Add, stringResource(R.string.a11y_increase), tint = if (days < 30) SakeenBlue else TextMuted)
            }
          }
          Button(onClick = onStart, colors = ButtonDefaults.buttonColors(containerColor = SakeenBlue), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("women_start")) {
            Text(stringResource(R.string.women_start), color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold)
          }
        }
        Text(stringResource(R.string.women_privacy), color = TextMuted, fontSize = 12.sp, lineHeight = 18.sp)
      }
    }
  }
}
