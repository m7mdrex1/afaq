package com.example.ui.components

import com.example.R

import androidx.compose.ui.res.stringResource

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class Piece(val angle: Float, val speed: Float, val spin: Float, val color: Color, val w: Float, val h: Float)

/**
 * Plays once when the day's count goes from below 5 to 5 while the screen is open:
 * a confetti burst, a bouncing check medal and a short message. Tap anywhere to dismiss.
 */
@Composable
fun CompletionCelebration(trigger: Int, isArabic: Boolean, onConsumed: () -> Unit = {}) {
  var show by remember { mutableStateOf(false) }
  LaunchedEffect(trigger) {
    if (trigger > 0) { show = true; onConsumed() }
  }
  AnimatedVisibility(visible = show, enter = fadeIn(tween(200)), exit = fadeOut(tween(400))) {
    CelebrationContent(isArabic = isArabic, onDone = { show = false })
  }
}

@Composable
fun CelebrationContent(isArabic: Boolean, onDone: () -> Unit) {
  val progress = remember { Animatable(0f) }
  val medal = remember { Animatable(0f) }
  val pieces = remember {
    val colors = listOf(Color(0xFF10B981), Color(0xFFFBBF24), Color(0xFF5B8DEF), Color(0xFFF472B6), Color(0xFFA78BFA), Color.White)
    List(90) {
      Piece(
        angle = Random.nextFloat() * 2f * PI.toFloat(),
        speed = 0.35f + Random.nextFloat() * 0.75f,
        spin = Random.nextFloat() * 720f - 360f,
        color = colors[it % colors.size],
        w = 6f + Random.nextFloat() * 8f,
        h = 10f + Random.nextFloat() * 10f
      )
    }
  }
  LaunchedEffect(Unit) {
    medal.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
  }
  LaunchedEffect(Unit) {
    progress.animateTo(1f, tween(2600, easing = LinearEasing))
    kotlinx.coroutines.delay(700)
    onDone()
  }
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xB0060A14))
      .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDone)
      .testTag("completion_celebration"),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val t = progress.value
      val c = Offset(size.width / 2f, size.height * 0.42f)
      val reach = size.maxDimension * 0.75f
      pieces.forEach { p ->
        val d = reach * p.speed * (1f - (1f - t) * (1f - t)) // ease-out burst
        val gravity = size.height * 0.55f * t * t
        val pos = Offset(c.x + cos(p.angle) * d, c.y + sin(p.angle) * d + gravity)
        val alpha = (1f - t).coerceIn(0f, 1f)
        rotate(p.spin * t, pos) {
          drawRect(p.color.copy(alpha = alpha), topLeft = Offset(pos.x - p.w / 2, pos.y - p.h / 2), size = Size(p.w, p.h))
        }
      }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
      Box(
        modifier = Modifier
          .size(116.dp)
          .scale(medal.value)
          .background(Color(0xFF10B981), CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(68.dp))
      }
      Spacer(Modifier.height(22.dp))
      Text(
        text = stringResource(R.string.celebrate_masha_allah),
        color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.scale(medal.value)
      )
      Spacer(Modifier.height(8.dp))
      Text(
        text = stringResource(R.string.celebrate_all_five_prayers_done_today),
        color = Color(0xFFD1FAE5), fontSize = 16.sp, textAlign = TextAlign.Center, lineHeight = 24.sp
      )
    }
  }
}

/** Material date picker; returns the chosen day as UTC-midnight millis (what the picker uses). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayPickerDialog(initialMillis: Long, isArabic: Boolean, onPick: (Long?) -> Unit, onDismiss: () -> Unit) {
  val local = Calendar.getInstance().apply { timeInMillis = initialMillis }
  val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
    clear(); set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
  }
  val state = rememberDatePickerState(initialSelectedDateMillis = utc.timeInMillis)
  DatePickerDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
      TextButton(onClick = { onPick(state.selectedDateMillis) }) { Text(stringResource(R.string.celebrate_show)) }
    },
    dismissButton = {
      TextButton(onClick = { onPick(null) }) { Text(stringResource(R.string.celebrate_today)) }
    }
  ) {
    DatePicker(state = state)
  }
}

/**
 * Small reward after marking ONE prayer: a pill pops up from the bottom with a sparkle and a
 * short encouraging line, then floats away (~1.8 s). Tap-through; never blocks the screen.
 */
@Composable
fun PrayedToast(event: com.example.ui.viewmodel.PrayerViewModel.PrayedEvent, count: Int, isArabic: Boolean, modifier: Modifier = Modifier) {
  var seen by remember { mutableStateOf(event.id) }
  var shown by remember { mutableStateOf<com.example.ui.viewmodel.PrayerViewModel.PrayedEvent?>(null) }
  LaunchedEffect(event.id) {
    if (event.id != seen) {
      seen = event.id
      shown = event
      kotlinx.coroutines.delay(1800)
      shown = null
    }
  }
  androidx.compose.animation.AnimatedVisibility(
    visible = shown != null,
    enter = androidx.compose.animation.slideInVertically(spring(dampingRatio = 0.6f, stiffness = 380f)) { it } + fadeIn(tween(150)),
    exit = androidx.compose.animation.slideOutVertically(tween(260)) { -it / 2 } + fadeOut(tween(260)),
    modifier = modifier
  ) {
    val e = shown ?: event
    val name = e.type?.let { if (isArabic) it.arabicName else it.englishName } ?: ""
    val star = remember { Animatable(0f) }
    LaunchedEffect(e.id) { star.snapTo(0f); star.animateTo(1f, tween(700)) }
    androidx.compose.material3.Surface(
      shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
      color = Color(0xFF0F2A22),
      border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x8010B981)),
      shadowElevation = 10.dp
    ) {
      androidx.compose.foundation.layout.Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
      ) {
        Text(
          "✨", fontSize = 18.sp,
          modifier = Modifier.graphicsLayerCompat(rot = star.value * 360f, sc = 0.6f + 0.4f * star.value)
        )
        androidx.compose.foundation.layout.Spacer(Modifier.size(10.dp))
        Column {
          Text(
            stringResource(R.string.celebrate_accept_prayer, name),
            color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold
          )
          Text(
            stringResource(R.string.celebrate_well_done_count, if (e.count > 0) e.count else count),
            color = Color(0xFF6EE7B7), fontSize = 12.sp
          )
        }
      }
    }
  }
}

private fun Modifier.graphicsLayerCompat(rot: Float, sc: Float) =
  this.then(Modifier.scale(sc)).then(Modifier.rotate(rot))
