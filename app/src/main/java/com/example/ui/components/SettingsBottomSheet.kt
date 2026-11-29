package com.example.ui.components

import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.res.stringResource

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AdhanSound
import com.example.data.model.CalculationMethod
import com.example.data.model.CalculationSettings
import com.example.data.model.JuristicMethod
import com.example.ui.theme.SakeenBlue
import com.example.ui.theme.SakeenCardBg
import com.example.ui.theme.SakeenCardBorder
import com.example.ui.theme.SakeenGold
import com.example.ui.theme.SakeenNavyDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.notification.TakbirAudioPlayer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
  settings: CalculationSettings,
  onUpdateSettings: (CalculationSettings) -> Unit,
  onTestJumaNotification: () -> Unit = {},
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var isPlayingTestSound by remember { mutableStateOf(false) }

  val audioPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) {
      // Keep long-term read access so the Adhan still plays days later / after reboot,
      // and let the system notification player read it.
      try {
        context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
      } catch (_: Exception) {}
      try {
        context.grantUriPermission("com.android.systemui", uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
      } catch (_: Exception) {}
      val fileName = try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
          val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
          if (nameIndex != -1 && cursor.moveToFirst()) cursor.getString(nameIndex) else null
        }
      } catch (_: Exception) {
        null
      } ?: context.getString(R.string.sheet_custom_audio_file)

      onUpdateSettings(
        settings.copy(
          adhanSound = AdhanSound.CUSTOM,
          customAdhanUri = uri.toString(),
          customAdhanName = fileName
        )
      )
      Toast.makeText(context, context.getString(R.string.settings_sound_selected, fileName), Toast.LENGTH_SHORT).show()
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = SakeenNavyDark,
    contentColor = com.example.ui.theme.TextWhite
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 36.dp)
        .verticalScroll(rememberScrollState())
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          Image(
            painter = painterResource(id = R.drawable.ic_sakeen_logo),
            contentDescription = stringResource(R.string.a11y_app_logo),
            modifier = Modifier
              .size(36.dp)
              .clip(RoundedCornerShape(8.dp))
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = stringResource(R.string.sheet_advanced_settings),
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold,
              color = TextWhite
            )
            Text(
              text = stringResource(R.string.sheet_advanced_settings_sub),
              fontSize = 11.sp,
              color = TextMuted
            )
          }
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Default.Close, contentDescription = stringResource(R.string.a11y_close), tint = TextMuted)
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Section 1: Calculation Authority (Featuring دیوان الوقف السني بالعراق at top!)
      SettingsSectionHeader(title = stringResource(R.string.sheet_calc_authority), subtitle = stringResource(R.string.sheet_calc_authority_sub))
      CalculationMethod.entries.forEach { method ->
        val isSelected = settings.method == method
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onUpdateSettings(settings.copy(method = method)) }
            .padding(vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          RadioButton(
            selected = isSelected,
            onClick = { onUpdateSettings(settings.copy(method = method)) },
            colors = RadioButtonDefaults.colors(selectedColor = SakeenBlue)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = method.titleAr,
              color = if (isSelected) SakeenBlue else TextWhite,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
              fontSize = 14.sp
            )
            Text(
              text = method.titleEn,
              color = TextMuted,
              fontSize = 11.sp
            )
          }
        }
      }

      HorizontalDivider(color = SakeenCardBorder, modifier = Modifier.padding(vertical = 12.dp))

      // Section 2: Adhan & Notification Sound
      SettingsSectionHeader(title = stringResource(R.string.sheet_adhan_sound), subtitle = stringResource(R.string.sheet_adhan_sound_sub))

      // Option 1: Official Adhan
      val isOfficialSelected = settings.adhanSound == AdhanSound.DEFAULT_ADHAN
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable { onUpdateSettings(settings.copy(adhanSound = AdhanSound.DEFAULT_ADHAN)) }
          .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        RadioButton(
          selected = isOfficialSelected,
          onClick = { onUpdateSettings(settings.copy(adhanSound = AdhanSound.DEFAULT_ADHAN)) },
          colors = RadioButtonDefaults.colors(selectedColor = SakeenBlue)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.sheet_official_adhan),
            color = if (isOfficialSelected) SakeenBlue else TextWhite,
            fontWeight = if (isOfficialSelected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 14.sp
          )
          Text(
            text = stringResource(R.string.sheet_official_adhan_desc),
            color = TextMuted,
            fontSize = 11.sp
          )
        }

        Surface(
          shape = RoundedCornerShape(8.dp),
          color = com.example.ui.theme.SurfaceAlt,
          modifier = Modifier
            .clickable {
              if (isPlayingTestSound) {
                TakbirAudioPlayer.stopTakbir()
                isPlayingTestSound = false
              } else {
                isPlayingTestSound = true
                TakbirAudioPlayer.playSound(context, null) {
                  isPlayingTestSound = false
                }
              }
            }
            .padding(4.dp)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = if (isPlayingTestSound) Icons.Default.Stop else Icons.Default.PlayArrow,
              contentDescription = null,
              tint = if (isPlayingTestSound) Color(0xFFEF4444) else SakeenBlue,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = if (isPlayingTestSound) stringResource(R.string.sheet_stop) else stringResource(R.string.sheet_listen_adhan),
              color = TextWhite,
              fontSize = 11.sp
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Option 2: Custom Sound from Device
      val isCustomSelected = settings.adhanSound == AdhanSound.CUSTOM
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            color = if (isCustomSelected) Color(0x1F5B8DEF) else com.example.ui.theme.SurfaceInner,
            shape = RoundedCornerShape(12.dp)
          )
          .border(
            width = 1.dp,
            color = if (isCustomSelected) SakeenBlue else com.example.ui.theme.SurfaceChip,
            shape = RoundedCornerShape(12.dp)
          )
          .padding(10.dp)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onUpdateSettings(settings.copy(adhanSound = AdhanSound.CUSTOM)) },
          verticalAlignment = Alignment.CenterVertically
        ) {
          RadioButton(
            selected = isCustomSelected,
            onClick = { onUpdateSettings(settings.copy(adhanSound = AdhanSound.CUSTOM)) },
            colors = RadioButtonDefaults.colors(selectedColor = SakeenBlue)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.sheet_custom_sound_from_phone),
              color = if (isCustomSelected) SakeenBlue else TextWhite,
              fontWeight = FontWeight.Bold,
              fontSize = 14.sp
            )
            Text(
              text = settings.customAdhanName ?: stringResource(R.string.sheet_no_audio_file_chosen),
              color = if (settings.customAdhanName != null) SakeenGold else TextMuted,
              fontSize = 12.sp,
              fontWeight = if (settings.customAdhanName != null) FontWeight.SemiBold else FontWeight.Normal
            )
          }

          if (settings.customAdhanUri != null) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = com.example.ui.theme.SurfaceAlt,
              modifier = Modifier
                .clickable {
                  if (isPlayingTestSound) {
                    TakbirAudioPlayer.stopTakbir()
                    isPlayingTestSound = false
                  } else {
                    isPlayingTestSound = true
                    TakbirAudioPlayer.playSound(context, settings.customAdhanUri) {
                      isPlayingTestSound = false
                    }
                  }
                }
                .padding(2.dp)
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = if (isPlayingTestSound) Icons.Default.Stop else Icons.Default.PlayArrow,
                  contentDescription = null,
                  tint = if (isPlayingTestSound) Color(0xFFEF4444) else SakeenBlue,
                  modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = if (isPlayingTestSound) stringResource(R.string.sheet_stop) else stringResource(R.string.sheet_test),
                  color = TextWhite,
                  fontSize = 11.sp
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
          onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
          colors = ButtonDefaults.outlinedButtonColors(contentColor = SakeenBlue),
          border = androidx.compose.foundation.BorderStroke(1.dp, SakeenBlue),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.fillMaxWidth().testTag("sheet_pick_audio_button")
        ) {
          Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.sheet_pick_audio_file), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
      }

      HorizontalDivider(color = SakeenCardBorder, modifier = Modifier.padding(vertical = 12.dp))

      // Section 3: English Translation Toggle (Default false: Arabic only)
      SettingsSectionHeader(title = stringResource(R.string.sheet_translation_lang), subtitle = stringResource(R.string.sheet_translation_lang_sub))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable {
            onUpdateSettings(settings.copy(showEnglishTranslation = !settings.showEnglishTranslation))
          }
          .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.sheet_show_english_translation),
            color = TextWhite,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp
          )
          Text(
            text = stringResource(R.string.sheet_show_english_translation_desc),
            color = TextMuted,
            fontSize = 11.sp,
            lineHeight = 15.sp
          )
        }
        Switch(
          checked = settings.showEnglishTranslation,
          onCheckedChange = { onUpdateSettings(settings.copy(showEnglishTranslation = it)) },
          colors = SwitchDefaults.colors(
            checkedThumbColor = SakeenBlue,
            checkedTrackColor = SakeenBlue.copy(alpha = 0.5f)
          ),
          modifier = Modifier.testTag("show_english_switch")
        )
      }

      HorizontalDivider(color = SakeenCardBorder, modifier = Modifier.padding(vertical = 12.dp))

      // Section 4: Pre-Adhan 10-Minute Reminder ("Did you pray the last prayer?")
      SettingsSectionHeader(title = stringResource(R.string.sheet_pre_adhan), subtitle = stringResource(R.string.sheet_pre_adhan_sub))
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = SakeenCardBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, SakeenCardBorder),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.sheet_pre_adhan_title),
                color = SakeenGold,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
              )
              Text(
                text = stringResource(R.string.sheet_pre_adhan_desc),
                color = TextMuted,
                fontSize = 11.sp,
                lineHeight = 15.sp
              )
            }
            Switch(
              checked = settings.preAdhanReminderEnabled,
              onCheckedChange = { onUpdateSettings(settings.copy(preAdhanReminderEnabled = it)) },
              colors = SwitchDefaults.colors(
                checkedThumbColor = SakeenBlue,
                checkedTrackColor = SakeenBlue.copy(alpha = 0.5f)
              ),
              modifier = Modifier.testTag("pre_adhan_switch")
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          OutlinedButton(
            onClick = onTestJumaNotification,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = SakeenBlue),
            border = androidx.compose.foundation.BorderStroke(1.dp, SakeenBlue),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("advanced_test_notification_btn")
          ) {
            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.sheet_test_reminder_now), fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }
        }
      }

      HorizontalDivider(color = SakeenCardBorder, modifier = Modifier.padding(vertical = 12.dp))

      // Section 5: Fine-Tuning Minute Adjustments
      SettingsSectionHeader(title = stringResource(R.string.sheet_minute_adjust), subtitle = stringResource(R.string.sheet_minute_adjust_sub))
      Text(
        text = stringResource(R.string.sheet_minute_adjust_desc),
        color = TextMuted,
        fontSize = 11.sp,
        modifier = Modifier.padding(bottom = 8.dp)
      )

      MinuteStepperRow(title = stringResource(R.string.sheet_adhan_fajr), offset = settings.fajrOffsetMinutes) {
        onUpdateSettings(settings.copy(fajrOffsetMinutes = it))
      }
      MinuteStepperRow(title = stringResource(R.string.sheet_adhan_dhuhr), offset = settings.dhuhrOffsetMinutes) {
        onUpdateSettings(settings.copy(dhuhrOffsetMinutes = it))
      }
      MinuteStepperRow(title = stringResource(R.string.sheet_adhan_asr), offset = settings.asrOffsetMinutes) {
        onUpdateSettings(settings.copy(asrOffsetMinutes = it))
      }
      MinuteStepperRow(title = stringResource(R.string.sheet_adhan_maghrib), offset = settings.maghribOffsetMinutes) {
        onUpdateSettings(settings.copy(maghribOffsetMinutes = it))
      }
      MinuteStepperRow(title = stringResource(R.string.sheet_adhan_isha), offset = settings.ishaOffsetMinutes) {
        onUpdateSettings(settings.copy(ishaOffsetMinutes = it))
      }

      HorizontalDivider(color = SakeenCardBorder, modifier = Modifier.padding(vertical = 12.dp))

      // (Asr juristic method removed — always standard.)

      // Section 7: Time Format
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable { onUpdateSettings(settings.copy(is24HourFormat = !settings.is24HourFormat)) }
          .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(text = stringResource(R.string.sheet_24h), color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
          Text(text = stringResource(R.string.sheet_24h_example), color = TextMuted, fontSize = 11.sp)
        }
        Switch(
          checked = settings.is24HourFormat,
          onCheckedChange = { onUpdateSettings(settings.copy(is24HourFormat = it)) },
          colors = SwitchDefaults.colors(checkedThumbColor = SakeenBlue, checkedTrackColor = SakeenBlue.copy(alpha = 0.5f))
        )
      }
    }
  }
}

@Composable
private fun SettingsSectionHeader(title: String, subtitle: String) {
  Column(modifier = Modifier.padding(bottom = 6.dp)) {
    Text(text = title, color = SakeenGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    Text(text = subtitle, color = TextMuted, fontSize = 11.sp)
  }
}

@Composable
private fun MinuteStepperRow(
  title: String,
  offset: Int,
  onChange: (Int) -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(text = title, color = TextWhite, fontSize = 13.sp)
    Row(verticalAlignment = Alignment.CenterVertically) {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = SakeenCardBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, SakeenCardBorder),
        modifier = Modifier.clickable { onChange((offset - 1).coerceAtLeast(-30)) }.minimumInteractiveComponentSize()
      ) {
        Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.a11y_decrease), tint = TextWhite, modifier = Modifier.size(28.dp).padding(6.dp))
      }
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = stringResource(R.string.sheet_minutes_offset, if (offset > 0) "+$offset" else "$offset"),
        color = if (offset != 0) SakeenBlue else TextWhite,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        modifier = Modifier.width(44.dp),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center
      )
      Spacer(modifier = Modifier.width(10.dp))
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = SakeenCardBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, SakeenCardBorder),
        modifier = Modifier.clickable { onChange((offset + 1).coerceAtMost(30)) }.minimumInteractiveComponentSize()
      ) {
        Icon(Icons.Default.Add, contentDescription = stringResource(R.string.a11y_increase), tint = TextWhite, modifier = Modifier.size(28.dp).padding(6.dp))
      }
    }
  }
}
