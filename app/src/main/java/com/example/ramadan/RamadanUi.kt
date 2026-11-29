package com.example.ramadan

import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.rememberCountdown
import com.example.ui.theme.SakeenBlue
import com.example.ui.theme.SakeenCardBg
import com.example.ui.theme.SakeenCardBorder
import com.example.ui.theme.SakeenEmerald
import com.example.ui.theme.SakeenGold
import com.example.ui.theme.SakeenNavyDeep
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import java.text.SimpleDateFormat
import java.util.Locale

private val RamadanGold = Color(0xFFE9B949)

/** Top card on the Mawaqit page during Ramadan: day N, Imsak & Iftar, live countdown. */
@Composable
fun RamadanCard(is24h: Boolean, onOpen: () -> Unit) {
  val ctx = LocalContext.current
  var tick by remember { mutableIntStateOf(0) }
  val d = remember(tick) { Ramadan.day(ctx) }
  if (!d.active) return
  val now = System.currentTimeMillis()
  val toIftar = now in d.fajr until d.maghrib
  val target = if (toIftar) d.maghrib else if (now < d.imsak) d.imsak else Ramadan.day(ctx, java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_YEAR, 1) }).imsak
  val left by rememberCountdown(target) { tick++ }
  val fmt = remember(is24h) { SimpleDateFormat(if (is24h) "HH:mm" else "h:mm", Locale.US) }

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = Color.Transparent,
    border = BorderStroke(1.dp, RamadanGold.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClick = onOpen).testTag("ramadan_card")
  ) {
    Box(Modifier.background(Brush.linearGradient(listOf(Color(0xFF2B2140), Color(0xFF14233F)))).padding(16.dp)) {
      Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.NightsStay, null, tint = RamadanGold, modifier = Modifier.size(20.dp))
          Spacer(Modifier.width(8.dp))
          Text(stringResource(R.string.ramadan_title), color = RamadanGold, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
          if (d.dayOfRamadan > 0) Text(stringResource(R.string.ramadan_day, d.dayOfRamadan), color = Color.White, fontSize = 13.sp)
        }
        if (d.isLastTen) Text(stringResource(R.string.ramadan_last_ten), color = RamadanGold.copy(alpha = 0.85f), fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
          Column(Modifier.weight(1f)) {
            Text(stringResource(if (toIftar) R.string.ramadan_iftar_in else R.string.ramadan_imsak_in), color = Color(0xFFCBD5E1), fontSize = 12.sp)
            Text(left, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
          }
          Column(horizontalAlignment = Alignment.End) {
            Text("${stringResource(R.string.ramadan_imsak)}  ${fmt.format(d.imsak)}", color = Color(0xFFCBD5E1), fontSize = 13.sp)
            Text("${stringResource(R.string.ramadan_iftar)}  ${fmt.format(d.maghrib)}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
          }
        }
        if (toIftar && d.maghrib - now < 30 * 60_000L) {
          Spacer(Modifier.height(8.dp))
          Text(stringResource(R.string.ramadan_iftar_dua), color = RamadanGold, fontSize = 13.sp, lineHeight = 20.sp)
        }
      }
    }
  }
}

/** Ramadan sheet: day info + the 30-juz daily Quran tracker. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RamadanSheet(onDismiss: () -> Unit) {
  val ctx = LocalContext.current
  var read by remember { mutableStateOf(Ramadan.wird(ctx)) }
  val d = remember { Ramadan.day(ctx) }
  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = SakeenNavyDeep) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 20.dp)) {
      Text(stringResource(R.string.ramadan_wird), color = TextWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold)
      Text(stringResource(R.string.ramadan_wird_done, read.size), color = SakeenEmerald, fontSize = 13.sp)
      Spacer(Modifier.height(12.dp))
      for (row in 0 until 5) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
          for (col in 1..6) {
            val juz = row * 6 + col
            val done = juz in read
            val today = juz == d.dayOfRamadan
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (done) SakeenEmerald else SakeenCardBg,
              border = BorderStroke(if (today) 2.dp else 1.dp, if (today) RamadanGold else SakeenCardBorder),
              modifier = Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(12.dp))
                .clickable { Ramadan.toggleWird(ctx, juz); read = Ramadan.wird(ctx) }.testTag("wird_$juz")
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text("$juz", color = if (done) Color.White else TextWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
              }
            }
          }
        }
      }
    }
  }
}

/** Settings → Ramadan. */
@Composable
fun RamadanSettingsCard() {
  val ctx = LocalContext.current
  var mode by remember { mutableStateOf(Ramadan.mode(ctx)) }
  var imsak by remember { mutableIntStateOf(Ramadan.imsakMinutes(ctx)) }
  var lead by remember { mutableIntStateOf(Ramadan.suhoorLead(ctx)) }
  Surface(shape = RoundedCornerShape(18.dp), color = SakeenCardBg, border = BorderStroke(1.dp, SakeenCardBorder), modifier = Modifier.fillMaxWidth()) {
    Column(Modifier.padding(16.dp)) {
      Text(stringResource(R.string.ramadan_mode), color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
      Spacer(Modifier.height(8.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf("auto" to R.string.ramadan_mode_auto, "on" to R.string.ramadan_mode_on, "off" to R.string.ramadan_mode_off).forEach { (k, label) ->
          val sel = mode == k
          Surface(shape = RoundedCornerShape(12.dp), color = if (sel) SakeenBlue else SurfaceChip,
            modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { mode = k; Ramadan.setMode(ctx, k) }.testTag("ramadan_mode_$k")) {
            Text(stringResource(label), color = if (sel) Color.White else TextMuted, fontSize = 12.sp, textAlign = TextAlign.Center,
              fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.padding(vertical = 10.dp))
          }
        }
      }
      Spacer(Modifier.height(14.dp))
      Stepper(stringResource(R.string.ramadan_imsak_minutes), imsak, 5) { imsak = (imsak + it).coerceIn(0, 30); Ramadan.setImsakMinutes(ctx, imsak) }
      Stepper(stringResource(R.string.ramadan_suhoor_lead), lead, 15) { lead = (lead + it).coerceIn(15, 120); Ramadan.setSuhoorLead(ctx, lead) }
      Spacer(Modifier.height(6.dp))
      listOf(
        Ramadan.Event.SUHOOR to R.string.ramadan_notify_suhoor, Ramadan.Event.IFTAR to R.string.ramadan_notify_iftar,
        Ramadan.Event.TARAWEEH to R.string.ramadan_notify_taraweeh, Ramadan.Event.QIYAM to R.string.ramadan_notify_qiyam
      ).forEach { (ev, label) ->
        var on by remember { mutableStateOf(Ramadan.enabled(ctx, ev)) }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
          Text(stringResource(label), color = TextWhite, fontSize = 13.sp, modifier = Modifier.weight(1f))
          Switch(checked = on, onCheckedChange = { on = it; Ramadan.setEnabled(ctx, ev, it) },
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SakeenBlue, uncheckedThumbColor = TextMuted, uncheckedTrackColor = SurfaceChip))
        }
      }
    }
  }
}

@Composable
private fun Stepper(title: String, value: Int, step: Int, onDelta: (Int) -> Unit) {
  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
    Text(title, color = TextWhite, fontSize = 13.sp, modifier = Modifier.weight(1f))
    Surface(shape = CircleShape, color = SurfaceChip, modifier = Modifier.minimumInteractiveComponentSize().size(32.dp).clip(CircleShape).clickable { onDelta(-step) }) {
      Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Remove, stringResource(R.string.a11y_decrease), tint = TextWhite, modifier = Modifier.size(16.dp)) }
    }
    Text(stringResource(R.string.ramadan_minutes, value), color = SakeenGold, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp))
    Surface(shape = CircleShape, color = SurfaceChip, modifier = Modifier.minimumInteractiveComponentSize().size(32.dp).clip(CircleShape).clickable { onDelta(step) }) {
      Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Add, stringResource(R.string.a11y_increase), tint = TextWhite, modifier = Modifier.size(16.dp)) }
    }
  }
}
