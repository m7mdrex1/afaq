package com.example.ui.components

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.notification.NotificationStatus
import com.example.ui.theme.SakeenBlue
import com.example.ui.theme.SakeenGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

internal enum class BatteryGuideBrand(val label: String, @StringRes val instructions: Int) {
  TECNO("TECNO / Infinix / itel", R.string.battery_guide_tecno),
  XIAOMI("Xiaomi / Redmi / POCO", R.string.battery_guide_xiaomi),
  SAMSUNG("Samsung", R.string.battery_guide_samsung),
  ONEPLUS("OnePlus", R.string.battery_guide_oneplus),
  OPPO("OPPO", R.string.battery_guide_oppo),
  VIVO("vivo / iQOO", R.string.battery_guide_vivo),
  REALME("realme", R.string.battery_guide_realme),
  HUAWEI("Huawei / HONOR", R.string.battery_guide_huawei),
  ANDROID("Android", R.string.battery_guide_android);

  companion object {
    fun detect(manufacturer: String, brand: String): BatteryGuideBrand {
      val names = (manufacturer + " " + brand).lowercase()
      return when {
        listOf("tecno", "infinix", "itel", "transsion").any { it in names } -> TECNO
        listOf("xiaomi", "redmi", "poco").any { it in names } -> XIAOMI
        "samsung" in names -> SAMSUNG
        "oneplus" in names -> ONEPLUS
        "realme" in names -> REALME
        "oppo" in names -> OPPO
        "vivo" in names || "iqoo" in names -> VIVO
        "huawei" in names || "honor" in names -> HUAWEI
        else -> ANDROID
      }
    }
  }
}

@Composable
internal fun DeviceBatteryGuide(
  status: NotificationStatus,
  onOpenAppSettings: () -> Unit,
  onOpenBatterySettings: () -> Unit
) {
  var brand by rememberSaveable { mutableStateOf(BatteryGuideBrand.detect(Build.MANUFACTURER, Build.BRAND)) }
  var picking by rememberSaveable { mutableStateOf(false) }
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(stringResource(R.string.battery_guide_when_late), color = TextMuted, fontSize = 13.sp, lineHeight = 19.sp)
    if (status.backgroundRestricted) {
      Text(stringResource(R.string.battery_guide_restricted), color = SakeenGold, fontSize = 13.sp)
    }
    if (status.batterySaver) {
      Text(stringResource(R.string.battery_guide_saver_active), color = TextMuted, fontSize = 13.sp)
    }
    Box(Modifier.fillMaxWidth()) {
      OutlinedButton(
        onClick = { picking = true },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("battery_brand")
      ) {
        Text(brand.label, color = TextWhite, modifier = Modifier.weight(1f))
        Icon(Icons.Default.ExpandMore, contentDescription = null, tint = SakeenBlue)
      }
      DropdownMenu(expanded = picking, onDismissRequest = { picking = false }) {
        BatteryGuideBrand.entries.forEach { option ->
          DropdownMenuItem(
            text = { Text(option.label) },
            onClick = { brand = option; picking = false },
            modifier = Modifier.testTag("battery_brand_${option.name.lowercase()}")
          )
        }
      }
    }
    Text(stringResource(brand.instructions), color = TextWhite, fontSize = 13.sp, lineHeight = 20.sp)
    TextButton(onClick = onOpenAppSettings, modifier = Modifier.testTag("battery_open_app_info")) {
      Text(stringResource(R.string.battery_guide_app_info), color = SakeenBlue)
    }
    TextButton(onClick = onOpenBatterySettings) {
      Text(stringResource(R.string.notif_status_open_battery_settings), color = SakeenBlue)
    }
  }
}
