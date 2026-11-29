package com.example.ui.components

import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.R

import androidx.compose.ui.res.stringResource

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.calculator.HijriCalendarHelper
import com.example.ui.theme.SakeenBlue
import com.example.ui.theme.SakeenCardBorder
import com.example.ui.theme.SakeenGold
import com.example.ui.theme.SakeenNavyDeep
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import java.util.Calendar
import java.util.Locale

/**
 * Afaq's own month calendar (replaces the system date picker): every day shows the Gregorian
 * number with the Hijri day under it; the header shows both month names. Swipe-free arrows,
 * "today" shortcut, selected + today highlights, Fridays tinted.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DualCalendarSheet(
  selected: Calendar,
  hijriAdjust: Int,
  isArabic: Boolean,
  onPick: (Calendar) -> Unit,
  onDismiss: () -> Unit
) {
  val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val today = remember { Calendar.getInstance() }
  // months offset from the selected month
  var offset by remember { mutableIntStateOf(0) }
  val month = remember(offset) {
    (selected.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, offset) }
  }
  val loc = if (isArabic) Locale.forLanguageTag("ar-IQ-u-nu-latn") else Locale.US

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = state,
    containerColor = SakeenNavyDeep,
    dragHandle = { Box(Modifier.padding(top = 10.dp).size(40.dp, 4.dp).background(SakeenCardBorder, CircleShape)) }
  ) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
      // header: month names (Gregorian + Hijri span) with arrows
      val first = month.clone() as Calendar
      val last = (month.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH)) }
      val h1 = HijriCalendarHelper.fromGregorian(first, hijriAdjust)
      val h2 = HijriCalendarHelper.fromGregorian(last, hijriAdjust)
      fun hName(h: com.example.data.calculator.HijriDate) = if (isArabic) h.monthNameArabic else h.monthNameEnglish
      val hijriSpan = if (h1.month == h2.month) "${hName(h1)} ${h1.year}"
        else if (h1.year == h2.year) "${hName(h1)} – ${hName(h2)} ${h2.year}"
        else "${hName(h1)} ${h1.year} – ${hName(h2)} ${h2.year}"

      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
        NavArrow(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "prev", stringResource(R.string.a11y_previous_month)) { offset-- }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
          Text(java.text.SimpleDateFormat("MMMM yyyy", loc).format(month.time), color = TextWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold)
          Text("$hijriSpan ${stringResource(R.string.calendar_ah)}", color = SakeenGold, fontSize = 12.sp)
        }
        NavArrow(Icons.AutoMirrored.Filled.KeyboardArrowRight, "next", stringResource(R.string.a11y_next_month)) { offset++ }
      }
      Spacer(Modifier.height(14.dp))

      // weekday names (Saturday-first, as in Iraq)
      val week = listOf(Calendar.SATURDAY, Calendar.SUNDAY, Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY)
      Row(Modifier.fillMaxWidth()) {
        week.forEach { d ->
          val c = Calendar.getInstance().apply { set(Calendar.DAY_OF_WEEK, d) }
          Text(
            java.text.SimpleDateFormat("EEE", loc).format(c.time).take(if (isArabic) 6 else 3),
            color = if (d == Calendar.FRIDAY) SakeenGold else TextMuted, fontSize = 11.sp,
            textAlign = TextAlign.Center, modifier = Modifier.weight(1f), maxLines = 1
          )
        }
      }
      Spacer(Modifier.height(6.dp))

      AnimatedContent(
        targetState = offset,
        transitionSpec = {
          val dir = if (targetState > initialState) 1 else -1
          (slideInHorizontally(tween(220)) { it / 5 * dir } + fadeIn(tween(200))) togetherWith
            (slideOutHorizontally(tween(220)) { -it / 5 * dir } + fadeOut(tween(120)))
        },
        label = "month"
      ) { off ->
        val m = (selected.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, off) }
        val lead = (week.indexOf(m.get(Calendar.DAY_OF_WEEK)))
        val days = m.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = lead + days
        // days of this month with all five prayers marked (green ring + check)
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val keyFmt = remember { java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US) }
        val full by androidx.compose.runtime.produceState(initialValue = emptySet<String>(), off) {
          val from = keyFmt.format(m.time)
          val to = keyFmt.format((m.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, days) }.time)
          value = try {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
              com.example.data.PrayerTracking.fullDaysBetween(ctx, from, to)
            }
          } catch (_: Exception) { emptySet() }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          for (row in 0 until (cells + 6) / 7) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              for (col in 0 until 7) {
                val dayNum = row * 7 + col - lead + 1
                if (dayNum < 1 || dayNum > days) { Spacer(Modifier.weight(1f)); continue }
                val c = (m.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, dayNum) }
                val isSel = sameDay(c, selected)
                val isToday = sameDay(c, today)
                val isFri = c.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
                val h = HijriCalendarHelper.fromGregorian(c, hijriAdjust)
                val allFive = keyFmt.format(c.time) in full
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = when { isSel -> SakeenBlue; allFive -> Color(0x2610B981); isToday -> SakeenBlue.copy(alpha = 0.16f); else -> Color.Transparent },
                  border = when {
                    isSel -> null
                    allFive -> BorderStroke(1.2.dp, Color(0xFF10B981))
                    isToday -> BorderStroke(1.dp, SakeenBlue)
                    else -> null
                  },
                  modifier = Modifier.weight(1f).aspectRatio(0.86f).clip(RoundedCornerShape(12.dp))
                    .clickable { onPick(c) }.testTag("cal_day_$dayNum")
                ) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("$dayNum", color = if (isSel) Color.White else if (isFri) SakeenGold else TextWhite,
                      fontSize = 15.sp, fontWeight = if (isSel || isToday) FontWeight.Bold else FontWeight.Medium)
                    Text(if (allFive) "✓" else "${h.day}",
                      color = when { allFive -> if (isSel) Color.White else Color(0xFF34D399); isSel -> Color.White.copy(alpha = 0.85f); h.day == 1 -> SakeenGold; else -> TextMuted },
                      fontSize = if (allFive) 12.sp else 10.sp, fontWeight = if (allFive || h.day == 1) FontWeight.Bold else FontWeight.Normal)
                  }
                }
              }
            }
          }
        }
      }
      Spacer(Modifier.height(10.dp))
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).background(Color(0x2610B981), RoundedCornerShape(4.dp)).then(Modifier.padding(0.dp)))
        Spacer(Modifier.size(6.dp))
        Text(stringResource(R.string.calendar_all_five_prayers_done), color = TextMuted, fontSize = 11.sp)
      }
      Spacer(Modifier.height(12.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Surface(
          shape = RoundedCornerShape(14.dp), color = SakeenBlue,
          modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable { onPick(Calendar.getInstance()) }.testTag("cal_today")
        ) {
          Text(stringResource(R.string.celebrate_today), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp,
            textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 12.dp))
        }
        Surface(
          shape = RoundedCornerShape(14.dp), color = Color.Transparent, border = BorderStroke(1.dp, SakeenCardBorder),
          modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable(onClick = onDismiss)
        ) {
          Text(stringResource(R.string.calendar_close), color = TextWhite, fontSize = 14.sp,
            textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 12.dp))
        }
      }
    }
  }
}

@Composable
private fun NavArrow(icon: androidx.compose.ui.graphics.vector.ImageVector, tag: String, description: String, onClick: () -> Unit) {
  Surface(shape = CircleShape, color = com.example.ui.theme.SurfaceAlt, modifier = Modifier.minimumInteractiveComponentSize().size(40.dp).clip(CircleShape).clickable(onClick = onClick).testTag("cal_$tag")) {
    Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = description, tint = TextWhite) }
  }
}

private fun sameDay(a: Calendar, b: Calendar) =
  a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
