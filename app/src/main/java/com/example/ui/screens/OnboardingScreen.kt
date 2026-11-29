package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.CitySelectionSheet
import com.example.ui.theme.SakeenBlue
import com.example.ui.theme.SakeenCardBg
import com.example.ui.theme.SakeenCardBorder
import com.example.ui.theme.SakeenEmerald
import com.example.ui.theme.SakeenNavyDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.viewmodel.PrayerViewModel

/**
 * First launch: explains WHY each permission is needed, one at a time
 * (welcome & language → location / city → notifications & exact alarms → Iqama choice).
 */
@Composable
fun OnboardingScreen(
  viewModel: PrayerViewModel,
  onRequestLocation: () -> Unit,
  onRequestNotifications: () -> Unit,
  onFinish: () -> Unit
) {
  val ui by viewModel.uiState.collectAsState()
  val status by viewModel.notificationStatus.collectAsState()
  val isArabic = ui.isArabic
  var step by rememberSaveable { mutableIntStateOf(0) }
  var showCities by remember { mutableStateOf(false) }
  var locationChosen by rememberSaveable { mutableStateOf(false) }
  androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
    viewModel.refreshNotificationStatus()
    onPauseOrDispose { }
  }
  if (ui.location.isGps) locationChosen = true

  Box(Modifier.fillMaxSize().background(SakeenNavyDark).statusBarsPadding().navigationBarsPadding()) {
    Column(Modifier.fillMaxSize().padding(24.dp)) {
      // progress dots
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.align(Alignment.CenterHorizontally)) {
        repeat(4) { i ->
          Box(Modifier.size(width = if (i == step) 22.dp else 8.dp, height = 8.dp).background(if (i <= step) SakeenBlue else SakeenCardBorder, CircleShape))
        }
      }
      Spacer(Modifier.height(24.dp))
      AnimatedContent(
        targetState = step,
        transitionSpec = {
          val d = if (targetState > initialState) 1 else -1
          (slideInHorizontally(tween(260)) { it / 4 * d } + fadeIn(tween(220))) togetherWith
            (slideOutHorizontally(tween(220)) { -it / 4 * d } + fadeOut(tween(160)))
        },
        modifier = Modifier.weight(1f),
        label = "onboarding"
      ) { s ->
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
          when (s) {
            0 -> {
              Spacer(Modifier.height(24.dp))
              Image(painterResource(R.drawable.ic_sakeen_logo), null, Modifier.size(96.dp).clip(RoundedCornerShape(24.dp)))
              Spacer(Modifier.height(20.dp))
              Text(stringResource(R.string.onb_welcome_title), color = TextWhite, fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
              Spacer(Modifier.height(10.dp))
              Text(stringResource(R.string.onb_welcome_body), color = TextMuted, fontSize = 15.sp, textAlign = TextAlign.Center, lineHeight = 22.sp)
              Spacer(Modifier.height(28.dp))
              Text(stringResource(R.string.onb_language), color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
              Spacer(Modifier.height(10.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(true to "العربية", false to "English").forEach { (ar, label) ->
                  val sel = isArabic == ar
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (sel) SakeenBlue else SakeenCardBg,
                    border = BorderStroke(1.dp, if (sel) SakeenBlue else SakeenCardBorder),
                    modifier = Modifier.width(130.dp).clip(RoundedCornerShape(14.dp)).clickable { if (!sel) viewModel.toggleLanguage() }
                  ) { Text(label, color = if (sel) Color.White else TextWhite, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 14.dp)) }
                }
              }
            }
            1 -> {
              StepHeader(Icons.Default.MyLocation, stringResource(R.string.onb_location_title), stringResource(R.string.onb_location_body))
              Spacer(Modifier.height(24.dp))
              Button(
                onClick = onRequestLocation,
                colors = ButtonDefaults.buttonColors(containerColor = SakeenBlue),
                shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(52.dp).testTag("onb_gps")
              ) {
                if (ui.isGpsLoading) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                else { Icon(Icons.Default.MyLocation, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.onb_use_my_location), fontWeight = FontWeight.Bold) }
              }
              Spacer(Modifier.height(10.dp))
              OutlinedButton(onClick = { showCities = true }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Icon(Icons.Default.LocationCity, null, tint = TextWhite); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.onb_choose_city), color = TextWhite)
              }
              if (!locationChosen) {
                Spacer(Modifier.height(14.dp))
                Text(stringResource(R.string.onb_default_city, ui.location.localizedDisplayName(ui.isArabic)), color = TextMuted, fontSize = 12.sp, textAlign = TextAlign.Center)
              }
              if (locationChosen) {
                Spacer(Modifier.height(20.dp))
                Surface(shape = RoundedCornerShape(14.dp), color = SakeenCardBg, border = BorderStroke(1.dp, SakeenEmerald.copy(alpha = 0.5f)), modifier = Modifier.fillMaxWidth()) {
                  Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(Icons.Default.CheckCircle, null, tint = SakeenEmerald, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                      Text(ui.location.localizedDisplayName(ui.isArabic), color = TextWhite, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                      stringResource(R.string.onb_method_for_country) + " " + (if (isArabic) ui.settings.method.titleAr else ui.settings.method.titleEn) +
                        " • " + (if (isArabic) ui.settings.juristicMethod.titleAr else ui.settings.juristicMethod.titleEn),
                      color = TextMuted, fontSize = 12.sp, lineHeight = 17.sp
                    )
                  }
                }
              }
            }
            2 -> {
              StepHeader(Icons.Default.NotificationsActive, stringResource(R.string.onb_notif_title), stringResource(R.string.onb_notif_body))
              Spacer(Modifier.height(24.dp))
              PermissionRow(stringResource(R.string.onb_notifications), status.notificationsEnabled, "onb_notif") { onRequestNotifications() }
              Spacer(Modifier.height(10.dp))
              PermissionRow(stringResource(R.string.onb_exact_alarms), status.exactAlarmsEnabled, "onb_exact") { viewModel.openExactAlarmSettings() }
            }
            else -> {
              StepHeader(Icons.Default.Alarm, stringResource(R.string.iqama_onboarding_title), stringResource(R.string.iqama_onboarding_body))
            }
          }
        }
      }
      if (step == 3) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(
            onClick = { viewModel.updateSettings(ui.settings.copy(iqamaEnabled = true)); onFinish() },
            colors = ButtonDefaults.buttonColors(containerColor = SakeenBlue),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("onb_iqama_enable")
          ) { Text(stringResource(R.string.iqama_onboarding_enable), color = Color.White, fontWeight = FontWeight.Bold) }
          OutlinedButton(
            onClick = { viewModel.updateSettings(ui.settings.copy(iqamaEnabled = false)); onFinish() },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("onb_iqama_disable")
          ) { Text(stringResource(R.string.iqama_onboarding_disable), color = TextWhite) }
        }
      } else Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        if (step in 1..2) OutlinedButton(onClick = { step++ }, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(52.dp)) {
          Text(stringResource(R.string.onb_skip), color = TextMuted)
        }
        Button(
          onClick = { step++ },
          colors = ButtonDefaults.buttonColors(containerColor = SakeenBlue),
          shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(52.dp).testTag("onb_next")
        ) { Text(stringResource(R.string.onb_next), fontWeight = FontWeight.Bold) }
      }
    }
    if (showCities) {
      CitySelectionSheet(
        currentLocation = ui.location,
        isGpsLoading = ui.isGpsLoading,
        onSelectCity = { viewModel.setLocation(it); locationChosen = true; showCities = false },
        onRequestGps = onRequestLocation,
        onDismiss = { showCities = false }
      )
    }
  }
}

@Composable
private fun StepHeader(icon: ImageVector, title: String, body: String) {
  Spacer(Modifier.height(16.dp))
  Box(Modifier.size(84.dp).background(SakeenBlue.copy(alpha = 0.15f), CircleShape), contentAlignment = Alignment.Center) {
    Icon(icon, null, tint = SakeenBlue, modifier = Modifier.size(40.dp))
  }
  Spacer(Modifier.height(18.dp))
  Text(title, color = TextWhite, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
  Spacer(Modifier.height(8.dp))
  Text(body, color = TextMuted, fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 21.sp)
}

@Composable
private fun PermissionRow(title: String, granted: Boolean, tag: String, optional: Boolean = false, onClick: () -> Unit) {
  Surface(shape = RoundedCornerShape(14.dp), color = SakeenCardBg, border = BorderStroke(1.dp, if (granted) SakeenEmerald.copy(alpha = 0.5f) else SakeenCardBorder), modifier = Modifier.fillMaxWidth()) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
      Text(title + if (optional) " " + stringResource(R.string.onb_optional) else "", color = TextWhite, fontSize = 14.sp, modifier = Modifier.weight(1f))
      if (granted) Icon(Icons.Default.CheckCircle, stringResource(R.string.onb_enabled), tint = SakeenEmerald)
      else Button(onClick = onClick, colors = ButtonDefaults.buttonColors(containerColor = SakeenBlue), shape = RoundedCornerShape(10.dp), modifier = Modifier.testTag(tag)) {
        Text(stringResource(R.string.onb_enable), fontSize = 12.sp)
      }
    }
  }
}
