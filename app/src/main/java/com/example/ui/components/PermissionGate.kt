package com.example.ui.components

import com.example.R

import androidx.compose.ui.res.stringResource

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ui.theme.SakeenBlue
import com.example.ui.viewmodel.PrayerViewModel

/** One thing the app needs that is currently off. */
private data class Need(val titleAr: String, val titleEn: String, val whyAr: String, val whyEn: String, val fix: () -> Unit)

/**
 * Checked every time the app comes to the foreground:
 *  - something required is off → a dialog explains each item with a "Turn on" button;
 *  - the user skips it → a warning banner stays at the top until everything is on.
 */
@Composable
fun PermissionGate(viewModel: PrayerViewModel, isArabic: Boolean, onRequestLocation: () -> Unit, onRequestNotifications: () -> Unit) {
  val ctx = LocalContext.current
  val status by viewModel.notificationStatus.collectAsState()
  var locationOk by remember { mutableStateOf(true) }
  var dismissed by rememberSaveable { mutableStateOf(false) }
  var showDialog by remember { mutableStateOf(false) }

  androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
    viewModel.refreshNotificationStatus()
    locationOk = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
      ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
      !viewModel.uiState.value.location.isGps // a city chosen by hand needs no location permission
    showDialog = false
    onPauseOrDispose { }
  }

  val needs = buildList {
    if (!status.notificationsEnabled) add(Need(
      stringResource(R.string.gate_need_notifications), stringResource(R.string.gate_need_notifications),
      stringResource(R.string.gate_need_notifications_desc), stringResource(R.string.gate_need_notifications_desc),
      { viewModel.openNotificationSettings() }))
    if (status.notificationsEnabled && !status.adhanChannelEnabled) add(Need(
      stringResource(R.string.gate_need_adhan_channel), stringResource(R.string.gate_need_adhan_channel),
      stringResource(R.string.gate_need_adhan_channel_desc), stringResource(R.string.gate_need_adhan_channel_desc),
      { viewModel.openNotificationSettings() }))
    if (!status.exactAlarmsEnabled) add(Need(
      stringResource(R.string.gate_need_exact_alarms), stringResource(R.string.gate_need_exact_alarms),
      stringResource(R.string.gate_need_exact_alarms_desc), stringResource(R.string.gate_need_exact_alarms_desc),
      { viewModel.openExactAlarmSettings() }))
    if (!locationOk) add(Need(
      stringResource(R.string.gate_need_location), stringResource(R.string.gate_need_location),
      stringResource(R.string.gate_need_location_desc), stringResource(R.string.gate_need_location_desc),
      onRequestLocation))
  }
  val problem = needs.isNotEmpty()
  if (problem && !dismissed && !showDialog) showDialog = true

  if (showDialog && problem) {
    AlertDialog(
      onDismissRequest = { dismissed = true; showDialog = false },
      containerColor = com.example.ui.theme.SakeenCardBg,
      icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFF59E0B)) },
      title = { Text(stringResource(R.string.gate_please_turn_these_on), color = com.example.ui.theme.TextWhite, fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            stringResource(R.string.gate_without_them_the_app_can),
            color = com.example.ui.theme.TextMuted, fontSize = 13.sp
          )
          needs.forEach { n ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
              Column(Modifier.weight(1f)) {
                Text(if (isArabic) n.titleAr else n.titleEn, color = com.example.ui.theme.TextWhite, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(if (isArabic) n.whyAr else n.whyEn, color = com.example.ui.theme.TextMuted, fontSize = 12.sp)
              }
              Spacer(Modifier.width(8.dp))
              Button(
                onClick = n.fix, shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SakeenBlue),
                modifier = Modifier.testTag("gate_fix_${n.titleEn.lowercase().replace(' ', '_')}")
              ) { Text(stringResource(R.string.gate_turn_on), fontSize = 12.sp) }
            }
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(onClick = { dismissed = true; showDialog = false }, modifier = Modifier.testTag("gate_skip")) {
          Text(stringResource(R.string.gate_later), color = com.example.ui.theme.TextMuted)
        }
      }
    )
  }

  // Skipped → persistent warning until fixed
  AnimatedVisibility(
    visible = problem && dismissed,
    enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()
  ) {
    Surface(
      color = Color(0xFF3A2A0C),
      border = BorderStroke(1.dp, Color(0xFFF59E0B)),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 14.dp, vertical = 6.dp)
        .clickable { showDialog = true }
        .testTag("gate_banner")
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
        Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
          (stringResource(R.string.gate_turn_on_2)) + needs.joinToString(stringResource(R.string.gate_list_separator)) { if (isArabic) it.titleAr else it.titleEn } +
            (stringResource(R.string.gate_for_accurate_prayer_times)),
          color = Color(0xFFFDE68A), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f)
        )
        Text(stringResource(R.string.gate_fix), color = Color(0xFFF59E0B), fontSize = 12.sp, fontWeight = FontWeight.Bold)
      }
    }
  }
  Spacer(Modifier.height(0.dp))
}
