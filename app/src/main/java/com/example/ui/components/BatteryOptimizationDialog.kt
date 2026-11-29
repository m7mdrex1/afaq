package com.example.ui.components

import com.example.R

import androidx.compose.ui.res.stringResource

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
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldMedium
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MidnightDark

@Composable
fun BatteryOptimizationDialog(
  isArabic: Boolean,
  isPlayingTakbir: Boolean,
  onTestTakbir: () -> Unit,
  onRequestOptimization: () -> Unit,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = com.example.ui.theme.SakeenCardBg,
    modifier = Modifier.testTag("battery_optimization_dialog"),
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = GoldLight, modifier = Modifier.size(22.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.battery_takbir_audio_battery_optimization),
            color = GoldLight,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
          )
        }
        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Default.Close, contentDescription = stringResource(R.string.a11y_close), tint = com.example.ui.theme.IconMuted, modifier = Modifier.size(18.dp))
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
      ) {
        Text(
          text = stringResource(R.string.battery_the_app_is_ultra_optimized),
          color = com.example.ui.theme.TextWhite.copy(alpha = 0.85f),
          fontSize = 13.sp,
          lineHeight = 18.sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Test Takbir Button
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (isPlayingTakbir) Color(0xFF852D2D) else Color(0xFF0F382E),
          border = androidx.compose.foundation.BorderStroke(1.dp, if (isPlayingTakbir) Color(0xFFEF4444) else EmeraldLight),
          modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onTestTakbir)
            .testTag("test_takbir_button")
        ) {
          Row(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Icon(
              imageVector = if (isPlayingTakbir) Icons.Default.Stop else Icons.Default.PlayArrow,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (isPlayingTakbir) {
                stringResource(R.string.battery_stop_takbir_audio)
              } else {
                stringResource(R.string.battery_test_takbir_audio_now)
              },
              color = Color.White,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Device specific advice
        DeviceInstructionCard(
          brand = stringResource(R.string.battery_xiaomi_redmi_poco_miui_hyperos),
          steps = listOf(
            stringResource(R.string.battery_xiaomi_step1),
            stringResource(R.string.battery_xiaomi_step2),
            stringResource(R.string.battery_xiaomi_step3)
          )
        )

        Spacer(modifier = Modifier.height(10.dp))

        DeviceInstructionCard(
          brand = stringResource(R.string.battery_samsung_galaxy_one_ui),
          steps = listOf(
            stringResource(R.string.battery_samsung_step1),
            stringResource(R.string.battery_samsung_step2),
            stringResource(R.string.battery_samsung_step3)
          )
        )
      }
    },
    confirmButton = {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = EmeraldMedium,
        modifier = Modifier.clickable(onClick = onRequestOptimization).testTag("battery_exemption_btn")
      ) {
        Text(
          text = stringResource(R.string.battery_allow_background_alarms),
          color = Color.Black,
          fontWeight = FontWeight.Bold,
          fontSize = 13.sp,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.battery_done), color = com.example.ui.theme.TextMuted)
      }
    }
  )
}

@Composable
private fun DeviceInstructionCard(
  brand: String,
  steps: List<String>
) {
  Card(
    shape = RoundedCornerShape(12.dp),
    colors = CardDefaults.cardColors(containerColor = MidnightCard),
    border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.theme.SakeenCardBorder),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = EmeraldLight, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(brand, color = EmeraldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
      }
      Spacer(modifier = Modifier.height(6.dp))
      steps.forEach { step ->
        Text(step, color = com.example.ui.theme.TextWhite.copy(alpha = 0.8f), fontSize = 11.sp, lineHeight = 16.sp)
      }
    }
  }
}
