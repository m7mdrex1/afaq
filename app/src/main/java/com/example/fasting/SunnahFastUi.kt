package com.example.fasting

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ramadan.Ramadan
import com.example.travel.StepButton
import com.example.travel.SwitchRow
import com.example.ui.components.rememberCountdown
import com.example.ui.theme.SakeenCardBg
import com.example.ui.theme.SakeenCardBorder
import com.example.ui.theme.SakeenGold
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import java.text.SimpleDateFormat
import java.util.Locale

private val FastGold: Color get() = if (com.example.ui.theme.AfaqPalette.light) Color(0xFF9A6B00) else Color(0xFFE9B949)

/** Prayer screen card on a sunnah fasting day: "Monday fast — iftar in hh:mm". */
@Composable
fun SunnahFastCard(is24h: Boolean) {
  val ctx = LocalContext.current
  var tick by remember { mutableIntStateOf(0) }
  var hidden by remember { mutableStateOf(false) }
  val d = remember(tick) { SunnahFast.today(ctx) }
  if (d == null || hidden) return
  val now = System.currentTimeMillis()
  if (now >= d.maghrib) return
  val toIftar = now >= d.fajr
  val left by rememberCountdown(if (toIftar) d.maghrib else d.fajr) { tick++ }
  val fmt = remember(is24h) { SimpleDateFormat(if (is24h) "HH:mm" else "h:mm a", Locale.US) }
  val name = SunnahFast.kindName(Ramadan.localized(ctx), d.kind)
  Surface(
    shape = RoundedCornerShape(18.dp), color = FastGold.copy(alpha = 0.08f),
    border = BorderStroke(1.dp, FastGold.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth().testTag("sunnah_fast_card")
  ) {
    Column(Modifier.padding(14.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.WbTwilight, null, tint = FastGold, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.fast_card_title, name), color = FastGold, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text("${stringResource(R.string.ramadan_iftar)} ${fmt.format(d.maghrib)}", color = TextMuted, fontSize = 12.sp)
      }
      Spacer(Modifier.height(6.dp))
      Row(verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
          Text(stringResource(if (toIftar) R.string.fast_iftar_in else R.string.fast_fajr_in), color = TextMuted, fontSize = 12.sp)
          Text(left, color = TextWhite, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Surface(shape = RoundedCornerShape(12.dp), color = SurfaceChip,
          modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(12.dp)).clickable { SunnahFast.skipToday(ctx); hidden = true }.testTag("fast_skip_today")) {
          Text(stringResource(R.string.fast_not_fasting), color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
        }
      }
    }
  }
}

/** Settings → Fasting: Ramadan link + Mon/Thu + white days + reminders. */
@Composable
fun SunnahFastSettingsCard(onOpenRamadan: () -> Unit) {
  val ctx = LocalContext.current
  var monThu by remember { mutableStateOf(SunnahFast.monThu(ctx)) }
  var white by remember { mutableStateOf(SunnahFast.white(ctx)) }
  var eve by remember { mutableIntStateOf(SunnahFast.eveLead(ctx)) }
  var lead by remember { mutableIntStateOf(SunnahFast.suhoorLead(ctx)) }
  Column {
    Surface(shape = RoundedCornerShape(18.dp), color = SakeenCardBg, border = BorderStroke(1.dp, SakeenCardBorder),
      modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onOpenRamadan).testTag("fast_open_ramadan")) {
      Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.NightsStay, null, tint = FastGold, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
          Text(stringResource(R.string.settings_sec_ramadan_title), color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
          Text(stringResource(R.string.settings_sec_ramadan_sub), color = TextMuted, fontSize = 12.sp)
        }
      }
    }
    Spacer(Modifier.height(12.dp))
    Surface(shape = RoundedCornerShape(18.dp), color = SakeenCardBg, border = BorderStroke(1.dp, SakeenCardBorder), modifier = Modifier.fillMaxWidth()) {
      Column(Modifier.padding(16.dp)) {
        Text(stringResource(R.string.fast_voluntary), color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.fast_skip_note), color = TextMuted, fontSize = 11.sp)
        Spacer(Modifier.height(6.dp))
        SwitchRow(stringResource(R.string.fast_monthu), monThu, "fast_monthu") { monThu = it; SunnahFast.setMonThu(ctx, it) }
        SwitchRow(stringResource(R.string.fast_white), white, "fast_white") { white = it; SunnahFast.setWhite(ctx, it) }
        if (monThu || white) {
          Spacer(Modifier.height(6.dp))
          LeadRow(stringResource(R.string.fast_eve_lead), eve, 15) { eve = (eve + it).coerceIn(0, 180); SunnahFast.setEveLead(ctx, eve) }
          LeadRow(stringResource(R.string.ramadan_suhoor_lead), lead, 15) { lead = (lead + it).coerceIn(15, 120); SunnahFast.setSuhoorLead(ctx, lead) }
          listOf(SunnahFast.Event.EVE to R.string.fast_notify_eve, SunnahFast.Event.SUHOOR to R.string.ramadan_notify_suhoor,
            SunnahFast.Event.IFTAR to R.string.ramadan_notify_iftar).forEach { (ev, label) ->
            var on by remember { mutableStateOf(SunnahFast.enabled(ctx, ev)) }
            SwitchRow(stringResource(label), on, "fast_n_${ev.name}") { on = it; SunnahFast.setEnabled(ctx, ev, it) }
          }
        }
      }
    }
  }
}

@Composable
private fun LeadRow(title: String, value: Int, step: Int, onDelta: (Int) -> Unit) {
  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
    Text(title, color = TextWhite, fontSize = 13.sp, modifier = Modifier.weight(1f))
    StepButton(Icons.Default.Remove, stringResource(R.string.a11y_decrease)) { onDelta(-step) }
    Text(stringResource(R.string.ramadan_minutes, value), color = SakeenGold, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp))
    StepButton(Icons.Default.Add, stringResource(R.string.a11y_increase)) { onDelta(step) }
  }
}

