package com.example.ui.screens

import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.res.stringResource

import android.net.Uri
import com.example.ui.components.PrayerNotificationStatusCard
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import com.example.data.model.HighLatitudeRule
import com.example.data.model.JuristicMethod
import com.example.ui.theme.SakeenAmber
import com.example.ui.theme.SakeenBlue
import com.example.ui.theme.SakeenCardBg
import com.example.ui.theme.SakeenCardBorder
import com.example.ui.theme.SakeenGold
import com.example.ui.theme.SakeenNavyDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.viewmodel.PrayerViewModel
import com.example.ui.viewmodel.SettingsSection

@Composable
fun SettingsScreen(
  viewModel: PrayerViewModel,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val uiState by viewModel.uiState.collectAsState()
  val settings = uiState.settings
  val isArabic = uiState.isArabic
  val notificationStatus by viewModel.notificationStatus.collectAsState()
  val activeSection = uiState.settingsSection
  androidx.activity.compose.BackHandler(enabled = activeSection != SettingsSection.HOME) {
    viewModel.openSettings(SettingsSection.HOME)
  }

  // Re-check status each time the screen is shown (user may return from system settings).
  androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
    viewModel.refreshNotificationStatus()
    onPauseOrDispose { }
  }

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

      viewModel.updateSettings(
        settings.copy(
          adhanSound = AdhanSound.CUSTOM,
          customAdhanUri = uri.toString(),
          customAdhanName = fileName
        )
      )
      Toast.makeText(context, context.getString(R.string.settings_sound_selected, fileName), Toast.LENGTH_SHORT).show()
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(SakeenNavyDark)
  ) {
    // Hub ↔ section: container-transform-like scale + fade; back reverses it.
    val hubScroll = androidx.compose.foundation.lazy.rememberLazyListState()
    val animateSections = com.example.ui.components.rememberAnimationsEnabled()
    androidx.compose.animation.AnimatedContent(
      targetState = activeSection,
      transitionSpec = {
        if (!animateSections) {
          androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
        } else {
          val forward = targetState != SettingsSection.HOME
          val dec = com.example.ui.components.EmphasizedDecelerate
          val acc = com.example.ui.components.EmphasizedAccelerate
          (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(260, delayMillis = 60, easing = dec)) +
            androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(340, easing = dec), initialScale = if (forward) 0.9f else 1.06f)) togetherWith
            (androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120, easing = acc)) +
              androidx.compose.animation.scaleOut(androidx.compose.animation.core.tween(240, easing = acc), targetScale = if (forward) 1.06f else 0.9f)) using
            androidx.compose.animation.SizeTransform(clip = false)
        }
      },
      label = "settingsSection",
      modifier = Modifier.fillMaxSize()
    ) { section ->
    LazyColumn(
      state = if (section == SettingsSection.HOME) hubScroll else androidx.compose.foundation.lazy.rememberLazyListState(),
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding(),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 14.dp)
    ) {
      // Header: hub title, or back arrow + section title
      item {
        com.example.ui.components.SettingsHeader(
          section = section,
          onBack = { viewModel.openSettings(SettingsSection.HOME) }
        )
        Spacer(modifier = Modifier.height(18.dp))
      }

      if (section == SettingsSection.HOME) item {
        com.example.ui.components.SettingsHub(onOpen = { viewModel.openSettings(it) })
      }

      // SECTION 1: Calculation Authority (Featuring ديوان الوقف السني بالعراق)
      if (section == SettingsSection.TIMES) item {
        SectionTitle(
          title = stringResource(R.string.settings_calculation_method),
          subtitle = stringResource(R.string.settings_official_astronomical_angles)
        )

        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = SakeenCardBg),
          border = androidx.compose.foundation.BorderStroke(1.dp, SakeenCardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            CalculationMethod.entries.forEach { method ->
              val isSelected = settings.method == method
              val isIraq = method == CalculationMethod.IRAQ_SUNNI

              Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) Color(0x1F5B8DEF) else Color.Transparent,
                border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, SakeenBlue) else null,
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 3.dp)
                  .clickable {
                    viewModel.updateSettings(settings.copy(method = method, methodChosenManually = true))
                  }
                  .testTag("method_${method.name.lowercase()}")
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  RadioButton(
                    selected = isSelected,
                    onClick = { viewModel.updateSettings(settings.copy(method = method, methodChosenManually = true)) },
                    colors = RadioButtonDefaults.colors(selectedColor = SakeenBlue)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = if (isArabic) method.titleAr else method.titleEn,
                      color = if (isSelected) SakeenBlue else TextWhite,
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                      fontSize = 14.sp
                    )
                    if (isIraq) {
                      Spacer(modifier = Modifier.height(4.dp))
                      Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0x3310B981)
                      ) {
                        Text(
                          text = stringResource(R.string.settings_iraq_official),
                          color = Color(0xFF10B981),
                          fontSize = 10.sp,
                          fontWeight = FontWeight.Bold,
                          maxLines = 1,
                          softWrap = false,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                      }
                    }
                    if (method.descriptionAr.isNotBlank() && isArabic) {
                      Spacer(modifier = Modifier.height(2.dp))
                      Text(
                        text = method.descriptionAr,
                        color = TextMuted,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                      )
                    }
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(20.dp))
      }

      // SECTION 2: Adhan & Notification Sounds
      if (section == SettingsSection.ADHAN) item {
        com.example.ui.components.IqamaSettingsCard(settings, viewModel::updateSettings)
        Spacer(modifier = Modifier.height(20.dp))
      }
      if (section == SettingsSection.ADHAN) item {
        SectionTitle(
          title = stringResource(R.string.settings_adhan_notification_sound),
          subtitle = stringResource(R.string.settings_official_adhan_or_custom_sound)
        )

        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = SakeenCardBg),
          border = androidx.compose.foundation.BorderStroke(1.dp, SakeenCardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            // Option 1: Official Adhan
            val isOfficialSelected = settings.adhanSound == AdhanSound.DEFAULT_ADHAN
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  viewModel.updateSettings(settings.copy(adhanSound = AdhanSound.DEFAULT_ADHAN))
                }
                .padding(vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              RadioButton(
                selected = isOfficialSelected,
                onClick = { viewModel.updateSettings(settings.copy(adhanSound = AdhanSound.DEFAULT_ADHAN)) },
                colors = RadioButtonDefaults.colors(selectedColor = SakeenBlue)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.settings_official_adhan),
                  color = if (isOfficialSelected) SakeenBlue else TextWhite,
                  fontWeight = if (isOfficialSelected) FontWeight.Bold else FontWeight.Normal,
                  fontSize = 14.sp
                )
                Text(
                  text = stringResource(R.string.settings_default_authentic_adhan_audio),
                  color = TextMuted,
                  fontSize = 11.sp
                )
              }

              Surface(
                shape = RoundedCornerShape(8.dp),
                color = com.example.ui.theme.SurfaceAlt,
                modifier = Modifier
                  .clickable {
                    viewModel.playSoundPreview(null)
                  }
                  .padding(4.dp)
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(
                    imageVector = if (uiState.isPlayingTakbir) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = if (uiState.isPlayingTakbir) Color(0xFFEF4444) else SakeenBlue,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = if (uiState.isPlayingTakbir) stringResource(R.string.sheet_stop) else stringResource(R.string.sheet_listen_adhan),
                    color = TextWhite,
                    fontSize = 11.sp
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Option 2: Custom Sound from Device (User request)
            val isCustomSelected = settings.adhanSound == AdhanSound.CUSTOM
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .background(
                  color = if (isCustomSelected) Color(0x1F5B8DEF) else com.example.ui.theme.SurfaceInner,
                  shape = RoundedCornerShape(14.dp)
                )
                .border(
                  width = 1.dp,
                  color = if (isCustomSelected) SakeenBlue else com.example.ui.theme.SurfaceChip,
                  shape = RoundedCornerShape(14.dp)
                )
                .padding(12.dp)
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    viewModel.updateSettings(settings.copy(adhanSound = AdhanSound.CUSTOM))
                  },
                verticalAlignment = Alignment.CenterVertically
              ) {
                RadioButton(
                  selected = isCustomSelected,
                  onClick = { viewModel.updateSettings(settings.copy(adhanSound = AdhanSound.CUSTOM)) },
                  colors = RadioButtonDefaults.colors(selectedColor = SakeenBlue)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = stringResource(R.string.settings_custom_audio_from_phone),
                    color = if (isCustomSelected) SakeenBlue else TextWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                  )
                  Text(
                    text = settings.customAdhanName
                      ?: (stringResource(R.string.settings_no_audio_file_selected_yet)),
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
                        viewModel.playSoundPreview(settings.customAdhanUri)
                      }
                      .padding(2.dp)
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Icon(
                        imageVector = if (uiState.isPlayingTakbir) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = if (uiState.isPlayingTakbir) Color(0xFFEF4444) else SakeenBlue,
                        modifier = Modifier.size(15.dp)
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(
                        text = if (uiState.isPlayingTakbir) stringResource(R.string.sheet_stop) else stringResource(R.string.sheet_test),
                        color = TextWhite,
                        fontSize = 11.sp
                      )
                    }
                  }
                }
              }

              Spacer(modifier = Modifier.height(8.dp))

              // Custom Sound Picker Button
              Button(
                onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                colors = ButtonDefaults.buttonColors(
                  containerColor = com.example.ui.theme.SurfaceChip,
                  contentColor = com.example.ui.theme.TextWhite
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("choose_custom_sound_button")
              ) {
                Text(
                  text = stringResource(R.string.settings_choose_custom_sound_file),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold
                )
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Option 3: Silent / Vibrate Only
            val isSilentSelected = settings.adhanSound == AdhanSound.SILENT
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  viewModel.updateSettings(settings.copy(adhanSound = AdhanSound.SILENT))
                }
                .padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              RadioButton(
                selected = isSilentSelected,
                onClick = { viewModel.updateSettings(settings.copy(adhanSound = AdhanSound.SILENT)) },
                colors = RadioButtonDefaults.colors(selectedColor = SakeenBlue)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.settings_silent_vibrate_only),
                color = if (isSilentSelected) SakeenBlue else TextWhite,
                fontSize = 14.sp
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(20.dp))
      }

      // SECTION 3: Pre-Adhan Reminder ("Did you pray the last prayer?")
      if (section == SettingsSection.REMINDERS) item {
        com.example.ui.components.AlarmTimingCard(settings, viewModel::updateSettings)
        Spacer(modifier = Modifier.height(16.dp))
      }
      if (section == SettingsSection.REMINDERS) item {
        SectionTitle(
          title = stringResource(R.string.settings_pre_adhan_reminder),
          subtitle = stringResource(R.string.settings_interactive_notification_before_adhan)
        )

        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = SakeenCardBg),
          border = androidx.compose.foundation.BorderStroke(1.dp, SakeenCardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.settings_10_minute_pre_adhan_reminder),
                  color = TextWhite,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = stringResource(R.string.settings_reminder_asks_desc),
                  color = TextMuted,
                  fontSize = 12.sp,
                  lineHeight = 16.sp
                )
              }
              Switch(
                checked = settings.preAdhanReminderEnabled,
                onCheckedChange = {
                  viewModel.updateSettings(settings.copy(preAdhanReminderEnabled = it))
                },
                colors = SwitchDefaults.colors(
                  checkedThumbColor = Color.White,
                  checkedTrackColor = SakeenBlue,
                  uncheckedThumbColor = TextMuted,
                  uncheckedTrackColor = com.example.ui.theme.SurfaceAlt
                )
              )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.settings_5_minute_follow_up_reminder),
                  color = TextWhite,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = stringResource(R.string.settings_reminder_retry_desc),
                  color = TextMuted,
                  fontSize = 12.sp
                )
              }
              Switch(
                checked = settings.followUpReminderEnabled,
                onCheckedChange = {
                  viewModel.updateSettings(settings.copy(followUpReminderEnabled = it))
                },
                colors = SwitchDefaults.colors(
                  checkedThumbColor = Color.White,
                  checkedTrackColor = SakeenBlue,
                  uncheckedThumbColor = TextMuted,
                  uncheckedTrackColor = com.example.ui.theme.SurfaceAlt
                )
              )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
              onClick = {
                viewModel.triggerTestJumaNotification()
                Toast.makeText(context, context.getString(R.string.settings_test_notification_sent), Toast.LENGTH_SHORT).show()
              },
              colors = ButtonDefaults.buttonColors(containerColor = SakeenBlue),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("test_interactive_notification_button")
            ) {
              Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.settings_test_interactive_notification_now),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(20.dp))
      }

      // SECTION 4: Athkar Display & Language
      if (section == SettingsSection.ATHKAR || section == SettingsSection.DISPLAY) item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = SakeenCardBg),
          border = androidx.compose.foundation.BorderStroke(1.dp, SakeenCardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            if (section == SettingsSection.ATHKAR) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = stringResource(R.string.settings_show_english_translation_in_athkar),
                    color = TextWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = stringResource(R.string.settings_translation_off_desc),
                    color = TextMuted,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                  )
                }
                Switch(
                  checked = settings.showEnglishTranslation,
                  onCheckedChange = {
                    viewModel.updateSettings(settings.copy(showEnglishTranslation = it))
                  },
                  colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = SakeenBlue,
                    uncheckedThumbColor = TextMuted,
                    uncheckedTrackColor = com.example.ui.theme.SurfaceAlt
                  )
                )
              }
            } else {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = stringResource(R.string.settings_app_language_english),
                    color = TextWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = stringResource(R.string.settings_switch_between_arabic_english),
                    color = TextMuted,
                    fontSize = 12.sp
                  )
                }
                OutlinedButton(
                  onClick = { viewModel.toggleLanguage() },
                  shape = RoundedCornerShape(10.dp)
                ) {
                  Text(text = stringResource(R.string.settings_switch_language_label), fontSize = 12.sp)
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(20.dp))
      }

      // (Asr juristic method removed — the app always uses the standard (majority) Asr.)

      // SECTION 6: Manual Minute Offsets
      if (section == SettingsSection.TIMES) item {
        SectionTitle(
          title = stringResource(R.string.settings_manual_prayer_time_adjustments),
          subtitle = stringResource(R.string.settings_fine_tune_minutes_for_each)
        )

        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = SakeenCardBg),
          border = androidx.compose.foundation.BorderStroke(1.dp, SakeenCardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            PrayerOffsetRow(
              name = stringResource(R.string.settings_fajr),
              minutes = settings.fajrOffsetMinutes,
              onAdjust = { viewModel.updateSettings(settings.copy(fajrOffsetMinutes = settings.fajrOffsetMinutes + it)) }
            )
            PrayerOffsetRow(
              name = stringResource(R.string.settings_dhuhr),
              minutes = settings.dhuhrOffsetMinutes,
              onAdjust = { viewModel.updateSettings(settings.copy(dhuhrOffsetMinutes = settings.dhuhrOffsetMinutes + it)) }
            )
            PrayerOffsetRow(
              name = stringResource(R.string.settings_asr),
              minutes = settings.asrOffsetMinutes,
              onAdjust = { viewModel.updateSettings(settings.copy(asrOffsetMinutes = settings.asrOffsetMinutes + it)) }
            )
            PrayerOffsetRow(
              name = stringResource(R.string.settings_maghrib),
              minutes = settings.maghribOffsetMinutes,
              onAdjust = { viewModel.updateSettings(settings.copy(maghribOffsetMinutes = settings.maghribOffsetMinutes + it)) }
            )
            PrayerOffsetRow(
              name = stringResource(R.string.settings_isha),
              minutes = settings.ishaOffsetMinutes,
              onAdjust = { viewModel.updateSettings(settings.copy(ishaOffsetMinutes = settings.ishaOffsetMinutes + it)) }
            )
          }
        }

        Spacer(modifier = Modifier.height(20.dp))
      }

      // SECTION 7: Time Format & Hijri Date
      if (section == SettingsSection.DISPLAY) item {
        SectionTitle(
          title = stringResource(R.string.settings_time_format_hijri_date),
          subtitle = stringResource(R.string.settings_24_hour_mode_lunar_adjustment)
        )

        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = SakeenCardBg),
          border = androidx.compose.foundation.BorderStroke(1.dp, SakeenCardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            // 24 Hour format toggle
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.settings_24_hour_time_format),
                  color = TextWhite,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = stringResource(R.string.settings_display_time_as_14_30),
                  color = TextMuted,
                  fontSize = 12.sp
                )
              }
              Switch(
                checked = settings.is24HourFormat,
                onCheckedChange = {
                  viewModel.updateSettings(settings.copy(is24HourFormat = it))
                },
                colors = SwitchDefaults.colors(
                  checkedThumbColor = Color.White,
                  checkedTrackColor = SakeenBlue,
                  uncheckedThumbColor = TextMuted,
                  uncheckedTrackColor = com.example.ui.theme.SurfaceAlt
                )
              )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hijri adjustment
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text(
                  text = stringResource(R.string.settings_hijri_date_adjustment),
                  color = TextWhite,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.SemiBold
                )
                Text(
                  text = stringResource(R.string.settings_match_local_moon_sighting),
                  color = TextMuted,
                  fontSize = 12.sp
                )
              }

              Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                  shape = CircleShape,
                  color = com.example.ui.theme.SurfaceAlt,
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .clickable {
                      if (settings.hijriAdjustmentDays > -2) {
                        viewModel.updateSettings(settings.copy(hijriAdjustmentDays = settings.hijriAdjustmentDays - 1))
                      }
                    }
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.a11y_decrease), tint = TextWhite, modifier = Modifier.size(16.dp))
                  }
                }

                Text(
                  text = stringResource(R.string.settings_days_offset, "${if (settings.hijriAdjustmentDays > 0) "+" else ""}${settings.hijriAdjustmentDays}"),
                  color = SakeenGold,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 10.dp)
                )

                Surface(
                  shape = CircleShape,
                  color = com.example.ui.theme.SurfaceAlt,
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .clickable {
                      if (settings.hijriAdjustmentDays < 2) {
                        viewModel.updateSettings(settings.copy(hijriAdjustmentDays = settings.hijriAdjustmentDays + 1))
                      }
                    }
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.a11y_increase), tint = TextWhite, modifier = Modifier.size(16.dp))
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(20.dp))
      }

      // SECTION 8: status / widget / qibla / about
      if (section == SettingsSection.WOMEN) item {
        com.example.ui.components.WomenModeSettingsCard(viewModel)
        Spacer(modifier = Modifier.height(16.dp))
      }
      if (section == SettingsSection.REMINDERS) item {
        PrayerNotificationStatusCard(
          status = notificationStatus,
          isArabic = isArabic,
          is24Hour = settings.is24HourFormat,
          onOpenNotificationSettings = { viewModel.openNotificationSettings() },
          onOpenExactAlarmSettings = { viewModel.openExactAlarmSettings() },
          onOpenBatterySettings = viewModel::requestIgnoreBatteryOptimization,
          onOpenAppSettings = viewModel::openAppSettings
        )
        Spacer(modifier = Modifier.height(16.dp))
      }
      if (section == SettingsSection.TIMES) item {
        com.example.ui.components.AsrAndAutoCard(viewModel = viewModel, isArabic = isArabic)
        Spacer(modifier = Modifier.height(16.dp))
        com.example.ui.components.MosqueCalibrationCard(viewModel = viewModel, isArabic = isArabic)
        Spacer(modifier = Modifier.height(16.dp))
      }
      if (section == SettingsSection.ADHAN) item {
        com.example.ui.components.SilentModeCard(settings, viewModel::setAdhanInSilentMode)
        Spacer(modifier = Modifier.height(16.dp))
      }
      if (section == SettingsSection.RAMADAN) item {
        com.example.ramadan.RamadanSettingsCard()
        Spacer(modifier = Modifier.height(16.dp))
      }
      if (section == SettingsSection.FASTING) item {
        com.example.fasting.SunnahFastSettingsCard(onOpenRamadan = { viewModel.openSettings(SettingsSection.RAMADAN) })
        Spacer(modifier = Modifier.height(16.dp))
      }
      if (section == SettingsSection.TRAVEL) item {
        com.example.travel.TravelSettingsCard(isArabic = isArabic)
        Spacer(modifier = Modifier.height(16.dp))
      }
      if (section == SettingsSection.DISPLAY) item {
        com.example.ui.components.ThemeCard(isArabic = isArabic)
        Spacer(modifier = Modifier.height(16.dp))
      }
      if (section == SettingsSection.QIBLA) item {
        com.example.ui.components.QiblaSettingsCard(viewModel = viewModel, isArabic = isArabic)
        Spacer(modifier = Modifier.height(16.dp))
      }
      if (section == SettingsSection.WIDGET) item {
        com.example.ui.components.WidgetSettingsCard(isArabic = isArabic)
        Spacer(modifier = Modifier.height(16.dp))
      }
      if (section == SettingsSection.ABOUT) item {
        com.example.ui.components.UpdateCard(isArabic = isArabic)
        Spacer(modifier = Modifier.height(12.dp))
        if (com.example.donate.Donations.isAvailable) {
          com.example.donate.SupportAfaqCard()
          Spacer(modifier = Modifier.height(12.dp))
        }
        androidx.compose.material3.OutlinedButton(
          onClick = {
            try {
              context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse(com.example.PRIVACY_URL)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) { }
          },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("privacy_policy")
        ) { Text(androidx.compose.ui.res.stringResource(com.example.R.string.privacy_policy), color = TextWhite) }
        Spacer(modifier = Modifier.height(16.dp))
      }
      item { Spacer(modifier = Modifier.height(110.dp)) }
    }
    }
  }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
  Column(modifier = Modifier.padding(bottom = 8.dp)) {
    Text(
      text = title,
      color = TextWhite,
      fontSize = 16.sp,
      fontWeight = FontWeight.Bold
    )
    Text(
      text = subtitle,
      color = TextMuted,
      fontSize = 12.sp
    )
  }
}

@Composable
private fun PrayerOffsetRow(
  name: String,
  minutes: Int,
  onAdjust: (Int) -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 5.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = name,
      color = TextWhite,
      fontSize = 14.sp
    )

    Row(verticalAlignment = Alignment.CenterVertically) {
      Surface(
        shape = CircleShape,
        color = com.example.ui.theme.SurfaceAlt,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .size(28.dp)
          .clickable { onAdjust(-1) }
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.a11y_decrease), tint = TextWhite, modifier = Modifier.size(14.dp))
        }
      }

      Text(
        text = stringResource(R.string.sheet_minutes_offset, "${if (minutes > 0) "+" else ""}$minutes"),
        color = if (minutes != 0) SakeenGold else TextMuted,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 12.dp)
      )

      Surface(
        shape = CircleShape,
        color = com.example.ui.theme.SurfaceAlt,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .size(28.dp)
          .clickable { onAdjust(1) }
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(Icons.Default.Add, contentDescription = stringResource(R.string.a11y_increase), tint = TextWhite, modifier = Modifier.size(14.dp))
        }
      }
    }
  }
}
