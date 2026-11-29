package com.example.ui.components

import androidx.lifecycle.repeatOnLifecycle

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import kotlinx.coroutines.launch

/** Material "emphasized decelerate" — quick start, gentle landing. */
val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
/** Material 3 "emphasized" (standard approximation) for on-screen movement. */
val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/**
 * false when the user turned animations off (Developer options / Accessibility "Remove animations":
 * ANIMATOR_DURATION_SCALE == 0). Every custom motion in the app checks this and jumps to its end.
 */
@androidx.compose.runtime.Composable
fun rememberAnimationsEnabled(): Boolean {
  val ctx = androidx.compose.ui.platform.LocalContext.current
  return remember {
    try {
      android.provider.Settings.Global.getFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    } catch (_: Exception) { true }
  }
}

/** Marker used to split a localized template around the live time (see [CountdownText]). */
const val COUNTDOWN_MARK = "\u2063"

/**
 * Text with a live countdown inside a localized template (e.g. "متبقي %s"). Only the digits
 * recompose each second (the [time] lambda is read in their own small scope), and each digit
 * that changes rolls up (slide + fade) instead of blinking. Digits are always laid out LTR.
 */
@androidx.compose.runtime.Composable
fun CountdownText(
  template: String,
  time: () -> String,
  color: androidx.compose.ui.graphics.Color,
  fontSize: androidx.compose.ui.unit.TextUnit,
  fontWeight: androidx.compose.ui.text.font.FontWeight? = null,
  modifier: Modifier = Modifier
) {
  val parts = remember(template) { template.split(COUNTDOWN_MARK, limit = 2) }
  val style = androidx.compose.ui.text.TextStyle(color = color, fontSize = fontSize, fontWeight = fontWeight, fontFeatureSettings = "tnum")
  val gap = androidx.compose.ui.unit.Dp(4f)
  androidx.compose.foundation.layout.Row(modifier, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
    val before = parts[0]
    val after = parts.getOrElse(1) { "" }
    if (before.isNotBlank()) {
      androidx.compose.material3.Text(
        before.trim(), style = style, maxLines = 1,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false)
      )
      if (before.endsWith(" ")) androidx.compose.foundation.layout.Spacer(Modifier.width(gap))
    }
    androidx.compose.runtime.CompositionLocalProvider(
      androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
    ) { RollingDigits(time, style) }
    if (after.isNotBlank()) {
      if (after.startsWith(" ")) androidx.compose.foundation.layout.Spacer(Modifier.width(gap))
      androidx.compose.material3.Text(after.trim(), style = style, maxLines = 1, softWrap = false)
    }
  }
}

@androidx.compose.runtime.Composable
private fun RollingDigits(time: () -> String, style: androidx.compose.ui.text.TextStyle) {
  val animate = rememberAnimationsEnabled()
  androidx.compose.foundation.layout.Row {
    val t = time() // the only state read → only this Row recomposes every second
    t.forEachIndexed { i, c ->
      // key by position from the right so "10:00" → "9:59" keeps the seconds' slots stable
      androidx.compose.runtime.key(t.length - i) {
        if (!animate || !c.isDigit()) {
          androidx.compose.material3.Text(c.toString(), style = style, maxLines = 1, softWrap = false)
        } else {
          androidx.compose.animation.AnimatedContent(
            targetState = c,
            transitionSpec = {
              (androidx.compose.animation.slideInVertically(tween(150, easing = EmphasizedDecelerate)) { it / 2 } +
                androidx.compose.animation.fadeIn(tween(150))) togetherWith
                (androidx.compose.animation.slideOutVertically(tween(120, easing = EmphasizedAccelerate)) { -it / 2 } +
                  androidx.compose.animation.fadeOut(tween(120))) using
                androidx.compose.animation.SizeTransform(clip = true)
            },
            label = "digit"
          ) { d -> androidx.compose.material3.Text(d.toString(), style = style, maxLines = 1, softWrap = false) }
        }
      }
    }
  }
}
val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/**
 * One-time entrance for list items: fade + short rise, staggered by [index].
 *
 * - Runs once per item (state is saved, so scrolling back does not replay it).
 * - Animates only in the draw phase (graphicsLayer) → no recomposition per frame, cheap at 120 Hz.
 * - Stagger is capped so long lists never wait.
 */
private val playedOnce = java.util.Collections.synchronizedSet(HashSet<String>())

/** [onceKey]: play only the first time per app process (for content outside lazy lists). */
fun Modifier.enterStagger(index: Int, stepMs: Int = 30, maxSteps: Int = 6, onceKey: String? = null): Modifier = composed {
  val enabled = rememberAnimationsEnabled()
  var played by rememberSaveable { mutableStateOf(!enabled || (onceKey != null && !playedOnce.add(onceKey))) }
  val progress = remember { Animatable(if (played) 1f else 0f) }
  val rise = with(LocalDensity.current) { 14f * density }
  LaunchedEffect(Unit) {
    if (!played) {
      progress.animateTo(
        1f,
        tween(durationMillis = 300, delayMillis = index.coerceIn(0, maxSteps) * stepMs, easing = EmphasizedDecelerate)
      )
      played = true
    }
  }
  graphicsLayer {
    val p = progress.value
    alpha = p
    translationY = (1f - p) * rise
  }
}

/**
 * Press feedback: the element sinks to [pressed] scale while touched and settles back in 120ms.
 * Draw-phase only (graphicsLayer) → no recomposition per frame. Does not consume the click.
 */
fun Modifier.pressScale(pressed: Float = 0.96f): Modifier = composed {
  if (!rememberAnimationsEnabled()) return@composed this
  val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
  val isPressed by interaction.collectIsPressedAsState()
  val scale = androidx.compose.animation.core.animateFloatAsState(
    if (isPressed) pressed else 1f,
    tween(durationMillis = 120, easing = Emphasized),
    label = "pressScale"
  )
  this
    .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
    .androidxPointerPress(interaction)
}

private fun Modifier.androidxPointerPress(source: androidx.compose.foundation.interaction.MutableInteractionSource): Modifier =
  this.then(Modifier.pointerInputPress(source))

private fun Modifier.pointerInputPress(source: androidx.compose.foundation.interaction.MutableInteractionSource): Modifier =
  composed {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    pointerInput(source) {
      awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val press = androidx.compose.foundation.interaction.PressInteraction.Press(down.position)
        scope.launch { source.emit(press) }
        val up = waitForUpOrCancellation()
        scope.launch {
          source.emit(
            if (up != null) androidx.compose.foundation.interaction.PressInteraction.Release(press)
            else androidx.compose.foundation.interaction.PressInteraction.Cancel(press)
          )
        }
      }
    }
  }

/**
 * Live "time left" text. Ticks once per second on its own, so only THIS text recomposes —
 * not the whole screen. Calls [onFinished] when the target is reached (next prayer arrived).
 */
@androidx.compose.runtime.Composable
fun rememberCountdown(targetMillis: Long, onFinished: () -> Unit = {}): androidx.compose.runtime.State<String> {
  val finished = androidx.compose.runtime.rememberUpdatedState(onFinished)
  val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
  val text = androidx.compose.runtime.produceState(format(targetMillis - System.currentTimeMillis()), targetMillis, lifecycle) {
    if (targetMillis <= 0L) { value = ""; return@produceState }
    lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
      while (true) {
        val left = targetMillis - System.currentTimeMillis()
        value = format(left)
        if (left <= 0L) { finished.value(); break }
        kotlinx.coroutines.delay(1000L - System.currentTimeMillis() % 1000L + 5L)
      }
    }
  }
  return text
}

private fun format(ms: Long): String {
  val t = (ms.coerceAtLeast(0L) + 999L) / 1000L
  val h = t / 3600; val m = (t % 3600) / 60; val s = t % 60
  return if (h > 0) String.format(java.util.Locale.US, "%d:%02d:%02d", h, m, s)
  else String.format(java.util.Locale.US, "%02d:%02d", m, s)
}
