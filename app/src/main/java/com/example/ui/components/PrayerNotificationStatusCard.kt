package com.example.ui.components

import com.example.R

import androidx.compose.ui.res.stringResource

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notification.NotificationStatus
import com.example.notification.PrayerNotifications
import com.example.ui.theme.SakeenBlue
import com.example.ui.theme.SakeenEmerald
import com.example.ui.theme.SakeenGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * General prayer-notification health (replaces the old mandatory Xiaomi instructions).
 * Manufacturer battery tips are collapsed under optional troubleshooting.
 */
@Composable
fun PrayerNotificationStatusCard(
  status: NotificationStatus,
  isArabic: Boolean,
  is24Hour: Boolean,
  onOpenNotificationSettings: () -> Unit,
  onOpenExactAlarmSettings: () -> Unit,
  onOpenBatterySettings: () -> Unit,
  onOpenAppSettings: () -> Unit,
  modifier: Modifier = Modifier
) {
  var troubleshootingOpen by rememberSaveable { mutableStateOf(false) }

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = com.example.ui.theme.SakeenCardBg),
    border = BorderStroke(1.dp, (if (status.allGood) SakeenEmerald else SakeenGold).copy(alpha = 0.4f)),
    modifier = modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = stringResource(R.string.notif_status_prayer_notification_status),
        color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold
      )
      Spacer(Modifier.height(10.dp))

      if (status.remindersPaused) {
        Text(stringResource(R.string.women_reminders_paused), color = TextMuted, fontSize = 13.sp, lineHeight = 19.sp)
      } else {
      StatusRow(
        ok = status.notificationsEnabled && (!status.adhanExpected || status.adhanChannelEnabled),
        label = stringResource(R.string.notif_status_notifications_enabled),
        fixLabel = stringResource(R.string.notif_status_enable),
        onFix = onOpenNotificationSettings
      )
      StatusRow(
        ok = status.exactAlarmsEnabled,
        label = stringResource(R.string.notif_status_exact_alarms_enabled),
        hint = if (!status.exactAlarmsEnabled) {
          stringResource(R.string.notif_status_without_it_adhan_may_be)
        } else null,
        fixLabel = stringResource(R.string.notif_status_allow),
        onFix = onOpenExactAlarmSettings
      )
      StatusRow(
        ok = status.scheduleActive,
        label = stringResource(R.string.notif_status_prayer_schedule_active),
        hint = if (status.adhanExpected) nextAdhanText(status, isArabic, is24Hour)
          else stringResource(R.string.notif_no_prayers_enabled),
        neutralWhenOff = !status.adhanExpected
      )
      StatusRow(
        ok = status.adhanEnabled,
        label = stringResource(R.string.notif_status_adhan_enabled),
        hint = if (!status.adhanEnabled) {
          stringResource(R.string.notif_status_sound_is_silent_or_all)
        } else null,
        neutralWhenOff = true
      )
      }

      Spacer(Modifier.height(6.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .clickable { troubleshootingOpen = !troubleshootingOpen }
          .testTag("battery_guide_toggle")
          .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = stringResource(R.string.notif_status_notifications_arriving_late_optional),
          color = SakeenBlue, fontSize = 12.sp, fontWeight = FontWeight.Medium,
          modifier = Modifier.weight(1f)
        )
        Icon(
          if (troubleshootingOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
          contentDescription = null, tint = SakeenBlue, modifier = Modifier.size(18.dp)
        )
      }
      AnimatedVisibility(visible = troubleshootingOpen) {
        DeviceBatteryGuide(status, onOpenAppSettings, onOpenBatterySettings)
      }
    }
  }
}

@Composable
private fun StatusRow(
  ok: Boolean,
  label: String,
  hint: String? = null,
  fixLabel: String? = null,
  onFix: (() -> Unit)? = null,
  neutralWhenOff: Boolean = false
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Start
  ) {
    Icon(
      imageVector = if (ok) Icons.Default.CheckCircle else if (neutralWhenOff) Icons.Default.Info else Icons.Default.Warning,
      contentDescription = null,
      tint = when {
        ok -> SakeenEmerald
        neutralWhenOff -> TextMuted
        else -> SakeenGold
      },
      modifier = Modifier.size(18.dp)
    )
    Spacer(Modifier.width(8.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(label, color = TextWhite, fontSize = 13.sp)
      if (hint != null) Text(hint, color = TextMuted, fontSize = 11.sp)
    }
    if (!ok && fixLabel != null && onFix != null) {
      TextButton(onClick = onFix) { Text(fixLabel, color = SakeenBlue, fontSize = 12.sp) }
    }
  }
}

@Composable
private fun nextAdhanText(status: NotificationStatus, isArabic: Boolean, is24Hour: Boolean): String? {
  if (!status.scheduleActive || status.nextAdhanType == null || status.nextAdhanMillis <= 0) return null
  val time = SimpleDateFormat(if (is24Hour) "HH:mm" else "h:mm a", Locale.getDefault()).format(Date(status.nextAdhanMillis))
  val name = PrayerNotifications.prayerName(androidx.compose.ui.platform.LocalContext.current, status.nextAdhanType, isArabic)
  return stringResource(R.string.notif_status_next_adhan, name, time)
}
