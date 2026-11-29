package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CalculationSettings
import com.example.data.model.PrayerAlert
import com.example.ui.theme.SakeenBlue
import com.example.ui.theme.SakeenCardBg
import com.example.ui.theme.SakeenCardBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun IqamaSettingsCard(settings: CalculationSettings, onUpdate: (CalculationSettings) -> Unit) {
  var editing by rememberSaveable { mutableStateOf<PrayerAlert?>(null) }
  var input by rememberSaveable { mutableStateOf("") }
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = SakeenCardBg,
    border = BorderStroke(1.dp, SakeenCardBorder)
  ) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
          .toggleable(settings.iqamaEnabled, role = Role.Switch) { onUpdate(settings.copy(iqamaEnabled = it)) }
          .testTag("iqama_switch"),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
          Text(stringResource(R.string.iqama_title), color = TextWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
          Text(stringResource(R.string.iqama_settings_description), color = TextMuted, fontSize = 13.sp, lineHeight = 18.sp)
        }
        Switch(settings.iqamaEnabled, onCheckedChange = null, colors = SwitchDefaults.colors(checkedTrackColor = SakeenBlue))
      }
      if (settings.iqamaEnabled) {
        Text(stringResource(R.string.iqama_delay_hint), color = TextMuted, fontSize = 13.sp, lineHeight = 18.sp)
        Column {
          for (prayer in PrayerAlert.entries) {
            HorizontalDivider(color = SakeenCardBorder)
            Row(
              Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .clickable(role = Role.Button) {
                  input = settings.iqamaDelay(prayer).toString()
                  editing = prayer
                }
                .testTag("iqama_delay_${prayer.name.lowercase()}"),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(prayerAlertName(prayer), color = TextWhite, modifier = Modifier.weight(1f).padding(end = 8.dp))
              Text(stringResource(R.string.iqama_minutes, settings.iqamaDelay(prayer)), color = SakeenBlue, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }
    }
  }

  val prayer = editing ?: return
  val minutes = input.toIntOrNull()?.takeIf { it in PrayerAlert.MIN_MINUTES..PrayerAlert.MAX_MINUTES }
  AlertDialog(
    onDismissRequest = { editing = null },
    title = { Text(prayerAlertName(prayer)) },
    text = {
      OutlinedTextField(
        value = input,
        onValueChange = { input = it },
        modifier = Modifier.fillMaxWidth().testTag("iqama_delay_input"),
        label = { Text(stringResource(R.string.iqama_delay_label)) },
        supportingText = { Text(stringResource(R.string.iqama_delay_range, PrayerAlert.MIN_MINUTES, PrayerAlert.MAX_MINUTES)) },
        isError = input.isNotEmpty() && minutes == null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true
      )
    },
    confirmButton = {
      TextButton(
        enabled = minutes != null,
        onClick = {
          if (minutes != null) onUpdate(settings.copy(iqamaDelays = settings.iqamaDelays + (prayer to minutes)))
          editing = null
        },
        modifier = Modifier.testTag("iqama_delay_save")
      ) { Text(stringResource(R.string.iqama_save)) }
    },
    dismissButton = { TextButton(onClick = { editing = null }) { Text(stringResource(R.string.iqama_cancel)) } }
  )
}

