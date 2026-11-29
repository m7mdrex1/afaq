package com.example.travel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.PrayerType
import com.example.ui.theme.SakeenBlue
import com.example.ui.theme.SakeenCardBg
import com.example.ui.theme.SakeenCardBorder
import com.example.ui.theme.SakeenGold
import com.example.ui.theme.SakeenNavyDeep
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import java.text.SimpleDateFormat
import java.util.Locale

/** Teal accent; darker in the light theme so text keeps ≥ 4.5:1 contrast on white. */
val TravelTeal: Color get() = if (com.example.ui.theme.AfaqPalette.light) Color(0xFF0F766E) else Color(0xFF2DD4BF)

@Composable
private fun prayerLabel(t: PrayerType, ar: Boolean) = if (ar) t.arabicName else t.englishName

/** One-tap traveler mode switch with a short bounce + confirmation line. */
@Composable
fun TravelToggleChip(active: Boolean, onToggle: (Boolean) -> Unit) {
  val bg by animateColorAsState(if (active) TravelTeal.copy(alpha = 0.22f) else SakeenCardBg, tween(250), label = "travelBg")
  val fg by animateColorAsState(if (active) TravelTeal else TextMuted, tween(250), label = "travelFg")
  val scale = remember { Animatable(1f) }
  var confirm by remember { mutableStateOf<Boolean?>(null) }
  LaunchedEffect(confirm) {
    if (confirm != null) {
      scale.snapTo(0.9f); scale.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 500f))
      kotlinx.coroutines.delay(1800); confirm = null
    }
  }
  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
    Surface(
      shape = RoundedCornerShape(20.dp), color = bg,
      border = BorderStroke(1.dp, if (active) TravelTeal.copy(alpha = 0.6f) else SakeenCardBorder),
      modifier = Modifier.minimumInteractiveComponentSize().graphicsLayer { scaleX = scale.value; scaleY = scale.value }
        .clip(RoundedCornerShape(20.dp)).clickable(role = androidx.compose.ui.semantics.Role.Switch) { confirm = !active; onToggle(!active) }.testTag("travel_toggle")
    ) {
      Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(if (active) Icons.Default.Flight else Icons.Default.Luggage, null, tint = fg, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.travel_mode), color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        if (active) {
          Spacer(Modifier.width(4.dp))
          Icon(Icons.Default.CheckCircle, null, tint = fg, modifier = Modifier.size(14.dp))
        }
      }
    }
    AnimatedVisibility(visible = confirm != null, enter = fadeIn(), exit = fadeOut()) {
      Text(
        stringResource(if (confirm == true) R.string.travel_turned_on else R.string.travel_turned_off),
        color = TravelTeal, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp)
      )
    }
  }
}

/** Banner while traveling: qasr/jam' note, start date, days left, the two jam' pairs. */
@Composable
fun TravelCard(is24h: Boolean, isArabic: Boolean, onOpen: () -> Unit) {
  val ctx = LocalContext.current
  val start = Travel.startedAt(ctx)
  val days = Travel.days(ctx)
  val left = Travel.remainingDays(start, days, System.currentTimeMillis())
  val dayKey = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR)
  val pairs = remember(dayKey) { try { Travel.jamPairs(ctx) } catch (_: Exception) { emptyList() } }
  val fmt = remember(is24h) { SimpleDateFormat(if (is24h) "HH:mm" else "h:mm a", Locale.US) }
  val dateFmt = remember(isArabic) { SimpleDateFormat("d MMM", Locale.forLanguageTag(if (isArabic) "ar-u-nu-latn" else "en")) }
  Surface(
    shape = RoundedCornerShape(18.dp), color = TravelTeal.copy(alpha = 0.10f),
    border = BorderStroke(1.dp, TravelTeal.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onOpen).testTag("travel_card")
  ) {
    Column(Modifier.padding(14.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Flight, null, tint = TravelTeal, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.travel_banner), color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Icon(Icons.Default.Info, stringResource(R.string.travel_info_title), tint = TextMuted, modifier = Modifier.size(18.dp))
      }
      Spacer(Modifier.height(4.dp))
      val status = stringResource(R.string.travel_started, dateFmt.format(start)) + " · " +
        if (Travel.autoEnd(ctx)) stringResource(R.string.travel_days_left, left) else stringResource(R.string.travel_no_auto_end)
      Text(status, color = TextMuted, fontSize = 12.sp)
      Spacer(Modifier.height(8.dp))
      pairs.forEach { jp ->
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
          Text(stringResource(R.string.travel_pair, prayerLabel(jp.first, isArabic), prayerLabel(jp.second, isArabic)),
            color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
          Text("${fmt.format(jp.firstAt)} – ${fmt.format(jp.secondEnds)}", color = TravelTeal, fontSize = 12.sp)
        }
      }
    }
  }
}

/** Rules of qasr & jam' + travel duas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TravelInfoSheet(is24h: Boolean, isArabic: Boolean, onDismiss: () -> Unit) {
  val ctx = LocalContext.current
  val pairs = remember { try { Travel.jamPairs(ctx) } catch (_: Exception) { emptyList() } }
  val fmt = remember(is24h) { SimpleDateFormat(if (is24h) "HH:mm" else "h:mm a", Locale.US) }
  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = SakeenNavyDeep) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 20.dp).testTag("travel_sheet")) {
      Text(stringResource(R.string.travel_info_title), color = TextWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold)
      Spacer(Modifier.height(10.dp))
      InfoBlock(R.string.travel_info_qasr_h, stringResource(R.string.travel_info_qasr))
      val jamText = buildString {
        append(stringResource(R.string.travel_info_jam))
        pairs.forEach { jp ->
          append("\n\n• ").append(stringResource(R.string.travel_pair, prayerLabel(jp.first, isArabic), prayerLabel(jp.second, isArabic)))
          append("\n  ").append(stringResource(R.string.travel_taqdim_window, fmt.format(jp.firstAt), fmt.format(jp.secondAt)))
          append("\n  ").append(stringResource(R.string.travel_takhir_window, fmt.format(jp.secondAt), fmt.format(jp.secondEnds)))
        }
      }
      InfoBlock(R.string.travel_info_jam_h, jamText)
      InfoBlock(R.string.travel_info_sunnah_h, stringResource(R.string.travel_info_sunnah))
      InfoBlock(R.string.travel_dua_h, stringResource(R.string.travel_dua), gold = true)
      InfoBlock(R.string.travel_dua_return_h, stringResource(R.string.travel_dua_return), gold = true)
    }
  }
}

@Composable
private fun InfoBlock(title: Int, body: String, gold: Boolean = false) {
  Surface(shape = RoundedCornerShape(14.dp), color = SakeenCardBg, border = BorderStroke(1.dp, SakeenCardBorder),
    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
    Column(Modifier.padding(14.dp)) {
      Text(stringResource(title), color = TravelTeal, fontSize = 14.sp, fontWeight = FontWeight.Bold)
      Spacer(Modifier.height(6.dp))
      Text(body, color = if (gold) SakeenGold else TextWhite, fontSize = 13.sp, lineHeight = 21.sp)
    }
  }
}

/** Settings → Travel. */
@Composable
fun TravelSettingsCard(isArabic: Boolean) {
  val ctx = LocalContext.current
  var on by remember { mutableStateOf(Travel.isActive(ctx)) }
  var days by remember { mutableIntStateOf(Travel.days(ctx)) }
  var autoEnd by remember { mutableStateOf(Travel.autoEnd(ctx)) }
  var suggest by remember { mutableStateOf(Travel.suggest(ctx)) }
  var info by remember { mutableStateOf(false) }
  Surface(shape = RoundedCornerShape(18.dp), color = SakeenCardBg, border = BorderStroke(1.dp, SakeenCardBorder), modifier = Modifier.fillMaxWidth()) {
    Column(Modifier.padding(16.dp)) {
      SwitchRow(stringResource(R.string.travel_mode), on, "travel_setting_on") { on = it; Travel.setActive(ctx, it) }
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.weight(1f)) {
          Text(stringResource(R.string.travel_duration), color = TextWhite, fontSize = 13.sp)
          Text(stringResource(if (Travel.isHanafi(ctx)) R.string.travel_duration_hint_hanafi else R.string.travel_duration_hint), color = TextMuted, fontSize = 11.sp)
        }
        StepButton(Icons.Default.Remove, stringResource(R.string.a11y_decrease)) { days = (days - 1).coerceIn(1, 30); Travel.setDays(ctx, days) }
        Text(stringResource(R.string.travel_days_n, days), color = SakeenGold, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp).testTag("travel_days"))
        StepButton(Icons.Default.Add, stringResource(R.string.a11y_increase)) { days = (days + 1).coerceIn(1, 30); Travel.setDays(ctx, days) }
      }
      SwitchRow(stringResource(R.string.travel_auto_end), autoEnd, "travel_auto_end") { autoEnd = it; Travel.setAutoEnd(ctx, it) }
      SwitchRow(stringResource(R.string.travel_auto_detect), suggest, "travel_suggest") { suggest = it; Travel.setSuggest(ctx, it) }
      Spacer(Modifier.height(6.dp))
      Surface(shape = RoundedCornerShape(12.dp), color = SurfaceChip, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { info = true }.testTag("travel_info_btn")) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.Info, null, tint = TravelTeal, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(stringResource(R.string.travel_info_title), color = TextWhite, fontSize = 13.sp)
        }
      }
    }
  }
  if (info) TravelInfoSheet(is24h = com.example.data.SettingsStore.loadSettings(ctx).is24HourFormat, isArabic = isArabic) { info = false }
}

@Composable
internal fun SwitchRow(title: String, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) {
  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
    Text(title, color = TextWhite, fontSize = 13.sp, modifier = Modifier.weight(1f))
    Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.testTag(tag),
      colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SakeenBlue, uncheckedThumbColor = TextMuted, uncheckedTrackColor = SurfaceChip))
  }
}

@Composable
internal fun StepButton(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
  Surface(shape = CircleShape, color = SurfaceChip, modifier = Modifier.minimumInteractiveComponentSize().size(32.dp).clip(CircleShape).clickable(onClick = onClick)) {
    Box(contentAlignment = Alignment.Center) { Icon(icon, desc, tint = TextWhite, modifier = Modifier.size(16.dp)) }
  }
}

