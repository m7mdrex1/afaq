package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PrayerTracking
import com.example.data.WomenMode
import com.example.ui.theme.SakeenBlue
import com.example.ui.theme.SakeenCardBg
import com.example.ui.theme.SakeenCardBorder
import com.example.ui.theme.SakeenEmerald
import com.example.ui.theme.SakeenNavyDeep
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Simple weekly / monthly prayer statistics from the prayed marks. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsSheet(isArabic: Boolean, onDismiss: () -> Unit) {
  val ctx = LocalContext.current
  val fmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
  val days = remember {
    val today = fmt.parse(PrayerTracking.currentPrayerDayKey(ctx))!!
    (29 downTo 0).map { back -> Calendar.getInstance().apply { time = today; add(Calendar.DAY_OF_YEAR, -back) } }
  }
  val revision by WomenMode.changes.collectAsState()
  val counts by produceState(initialValue = emptyMap<String, Int>(), revision) {
    value = try {
      kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        PrayerTracking.countsBetween(ctx, "0000-00-00", fmt.format(days.last().time))
      }
    } catch (_: Exception) { emptyMap() }
  }
  fun c(d: Calendar) = counts[fmt.format(d.time)] ?: 0
  val allDays = remember(counts, revision) {
    val from = listOfNotNull(counts.keys.minOrNull(), WomenMode.earliestDay(ctx), fmt.format(days.first().time)).min()
    WomenMode.dateKeys(from, fmt.format(days.last().time))
  }
  val protected = remember(counts, revision) { WomenMode.protectedDays(ctx, allDays.first(), allDays.last()) }
  fun target(d: Calendar) = if (fmt.format(d.time) in protected) c(d) else 5
  val week = days.takeLast(7)
  val weekSum = week.sumOf { c(it) }
  val monthSum = days.sumOf { c(it) }
  val fullMonth = days.count { c(it) >= 5 }
  // streak of complete days ending today (today may still be in progress → start from yesterday if today < 5)
  val streak = WomenMode.streak(allDays, counts, protected)
  val weekTarget = week.sumOf { target(it) }
  val monthTarget = days.sumOf { target(it) }

  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = SakeenNavyDeep) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 20.dp)) {
      Text(stringResource(R.string.stats_title), color = TextWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
      Spacer(Modifier.height(14.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(stringResource(R.string.stats_week), "$weekSum/$weekTarget", if (weekTarget > 0) "${weekSum * 100 / weekTarget}%" else "—", Modifier.weight(1f))
        StatTile(stringResource(R.string.stats_month), "$monthSum/$monthTarget", "$fullMonth " + stringResource(R.string.stats_full_days), Modifier.weight(1f))
        StatTile(stringResource(R.string.stats_streak), "$streak", "🔥", Modifier.weight(1f))
      }
      Spacer(Modifier.height(18.dp))
      Text(stringResource(R.string.stats_week), color = TextMuted, fontSize = 13.sp)
      Spacer(Modifier.height(8.dp))
      Row(Modifier.fillMaxWidth().height(140.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
        week.forEachIndexed { i, d ->
          val n = c(d)
          val grow = remember { Animatable(0f) }
          LaunchedEffect(n) { grow.animateTo(n / 5f, tween(500, delayMillis = i * 50)) }
          Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
            Text(if (fmt.format(d.time) in protected && n == 0) "—" else "$n", color = if (fmt.format(d.time) in protected) com.example.ui.theme.RestPink else if (n >= 5) SakeenEmerald else TextWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().weight(1f, fill = false).height(100.dp), contentAlignment = Alignment.BottomCenter) {
              Box(Modifier.fillMaxWidth().fillMaxHeight().background(SurfaceChip, RoundedCornerShape(8.dp)))
              Box(Modifier.fillMaxWidth().fillMaxHeight(grow.value.coerceAtLeast(0.001f))
                .background(if (n >= 5) SakeenEmerald else SakeenBlue, RoundedCornerShape(8.dp)).testTag("stats_bar_$i"))
            }
            Spacer(Modifier.height(4.dp))
            Text(
              if (isArabic) listOf("أحد", "اثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة", "سبت")[d.get(java.util.Calendar.DAY_OF_WEEK) - 1]
              else SimpleDateFormat("EEE", Locale.US).format(d.time).take(2),
              color = TextMuted, fontSize = 9.sp, maxLines = 1, softWrap = false
            )
          }
        }
      }
      Spacer(Modifier.height(16.dp))
      Text(stringResource(R.string.stats_month), color = TextMuted, fontSize = 13.sp)
      Spacer(Modifier.height(8.dp))
      // 30-day heat strip: one dot per day, brighter = more prayers
      Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
        days.forEach { d ->
          val n = c(d)
          Box(Modifier.weight(1f).height(18.dp).background(
            if (fmt.format(d.time) in protected) com.example.ui.theme.RestPink.copy(alpha = 0.4f) else if (n == 0) SurfaceChip else SakeenEmerald.copy(alpha = 0.25f + 0.15f * n), RoundedCornerShape(4.dp)
          ))
        }
      }
      if (protected.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.women_streak_note), color = TextMuted, fontSize = 12.sp, lineHeight = 17.sp)
      }
    }
  }
}

@Composable
private fun StatTile(title: String, value: String, sub: String, modifier: Modifier) {
  Surface(shape = RoundedCornerShape(16.dp), color = SakeenCardBg, border = BorderStroke(1.dp, SakeenCardBorder), modifier = modifier) {
    Column(Modifier.padding(12.dp)) {
      Text(title, color = TextMuted, fontSize = 11.sp, maxLines = 2, lineHeight = 14.sp)
      Spacer(Modifier.height(6.dp))
      Text(value, color = TextWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
      Text(sub, color = SakeenEmerald, fontSize = 12.sp)
    }
  }
}
