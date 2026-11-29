package com.example.ui.screens

import com.example.R

import androidx.compose.ui.res.stringResource

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SakeenAmber
import com.example.ui.theme.SakeenBlue
import com.example.ui.theme.SakeenCardBg
import com.example.ui.theme.SakeenCardBorder
import com.example.ui.theme.SakeenGold
import com.example.ui.theme.SakeenNavyDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.viewmodel.PrayerUiState
import com.example.ui.viewmodel.PrayerViewModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun QiblaScreen(
  uiState: PrayerUiState,
  viewModel: PrayerViewModel,
  modifier: Modifier = Modifier
) {
  val isArabic = uiState.isArabic
  // Compass has its own high-frequency flow; only this screen observes it.
  val compass by viewModel.compass.collectAsState()
  val qiblaBearing = compass.qiblaInfo.bearingToKaaba
  val deviceAzimuth = compass.azimuth

  // Run the sensor only while this screen is on screen (and the app is visible).
  androidx.lifecycle.compose.LifecycleStartEffect(Unit) {
    viewModel.startCompass()
    onStopOrDispose { viewModel.stopCompass() }
  }

  // Smooth dial, driven per display frame (60/90/120 Hz): each frame moves a fraction of the
  // remaining shortest-path distance toward the latest heading. No animation restarts per
  // sensor sample, no 360° reverse spin, and it is read only in the draw phase.
  val latestHeading = androidx.compose.runtime.rememberUpdatedState(deviceAzimuth)
  val latestSession = androidx.compose.runtime.rememberUpdatedState(compass.session)
  val latestFresh = androidx.compose.runtime.rememberUpdatedState(compass.fresh)
  val dialAngle = remember { androidx.compose.runtime.mutableFloatStateOf(-deviceAzimuth) }
  LaunchedEffect(Unit) {
    var lastNanos = 0L
    var snappedSession = -1
    var waitingSince = 0L
    while (true) {
      androidx.compose.runtime.withFrameNanos { now ->
        val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1e9f).coerceIn(0.001f, 0.1f)
        lastNanos = now
        if (!latestFresh.value) {                              // sensor warming up: hold still…
          if (waitingSince == 0L) waitingSince = now
          if (now - waitingSince < 600_000_000L) return@withFrameNanos // …but never longer than 0.6 s
        } else waitingSince = 0L
        if (snappedSession != latestSession.value) {
          // First fresh heading after (re)opening: jump straight there — no spin from a stale angle.
          snappedSession = latestSession.value
          dialAngle.floatValue = -latestHeading.value
          return@withFrameNanos
        }
        val current = dialAngle.floatValue
        val delta = ((-latestHeading.value - current) % 360f + 540f) % 360f - 180f
        if (kotlin.math.abs(delta) > 0.2f) { // ignore sub-0.2° noise: no visible shimmer
          val follow = 1f - kotlin.math.exp(-dt / 0.09f) // ~90 ms time constant
          dialAngle.floatValue = current + delta * follow
        }
      }
    }
  }

  // Relative heading difference to Kaaba (-180 to +180)
  val headingDiff = ((qiblaBearing - deviceAzimuth + 540f) % 360f) - 180f
  val isAligned = abs(headingDiff) <= 4.0f

  val indicatorColor by animateColorAsState(
    targetValue = if (isAligned) Color(0xFF10B981) else SakeenBlue,
    animationSpec = tween(200),
    label = "qiblaIndicatorColor"
  )

  var showManualSlider by remember { mutableStateOf(false) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(SakeenNavyDark)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(top = 4.dp, bottom = 100.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // 1. Header with Settings Gear
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Spacer(modifier = Modifier.size(36.dp))

        Text(
          text = stringResource(R.string.qibla_qibla_direction),
          color = TextWhite,
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.size(36.dp))
      }

      Spacer(modifier = Modifier.height(14.dp))

      // 2. Real-Time Guidance Banner: Instant clarity on how to find Qibla!
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isAligned) Color(0x2A10B981) else com.example.ui.theme.SurfaceInner,
        border = androidx.compose.foundation.BorderStroke(
          1.2.dp,
          if (isAligned) Color(0xFF10B981) else SakeenCardBorder
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("qibla_guidance_banner")
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center
        ) {
          if (isAligned) {
            Icon(
              imageVector = Icons.Default.CheckCircle,
              contentDescription = null,
              tint = Color(0xFF10B981),
              modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.Start) {
              Text(
                text = stringResource(R.string.qibla_facing_the_kaaba_exactly),
                color = Color(0xFF10B981),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = stringResource(R.string.qibla_perfect_alignment_for_prayer),
                color = Color(0xFF6EE7B7),
                fontSize = 12.sp
              )
            }
          } else if (headingDiff > 0) {
            Icon(
              imageVector = Icons.Default.RotateRight,
              contentDescription = null,
              tint = SakeenGold,
              modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.Start) {
              Text(
                text = stringResource(R.string.qibla_turn_right_by, headingDiff.toInt()),
                color = SakeenGold,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = stringResource(R.string.qibla_rotate_until_indicator_turns_green),
                color = TextMuted,
                fontSize = 11.sp
              )
            }
          } else {
            Icon(
              imageVector = Icons.Default.RotateLeft,
              contentDescription = null,
              tint = SakeenGold,
              modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.Start) {
              Text(
                text = stringResource(R.string.qibla_turn_left_by, abs(headingDiff).toInt()),
                color = SakeenGold,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = stringResource(R.string.qibla_rotate_until_indicator_turns_green),
                color = TextMuted,
                fontSize = 11.sp
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      // 3. Main Interactive Compass Dial
      Box(
        modifier = Modifier
          .size(290.dp)
          .testTag("qibla_compass_dial"),
        contentAlignment = Alignment.Center
      ) {
        // Rotating Compass Dial
        Box(
          modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { rotationZ = dialAngle.value }
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.width / 2f - 10.dp.toPx()

            // Outer dark dial background
            drawCircle(
              color = com.example.ui.theme.SurfaceInner,
              radius = radius
            )
            drawCircle(
              color = if (isAligned) Color(0xFF10B981).copy(alpha = 0.5f) else com.example.ui.theme.SurfaceChip,
              radius = radius,
              style = Stroke(width = if (isAligned) 3.dp.toPx() else 2.dp.toPx())
            )

            // Inner circle ring
            drawCircle(
              color = com.example.ui.theme.SurfaceInner,
              radius = radius * 0.72f
            )

            // Degree tick marks
            for (angle in 0 until 360 step 5) {
              val isMajor = angle % 30 == 0
              val isCardinal = angle % 90 == 0
              val tickLen = when {
                isCardinal -> 14.dp.toPx()
                isMajor -> 10.dp.toPx()
                else -> 5.dp.toPx()
              }
              val tickColor = when {
                angle == 0 -> Color(0xFFEF4444) // North in Red
                isCardinal -> com.example.ui.theme.TextWhite
                isMajor -> Color(0xFF94A3B8)
                else -> Color(0xFF334155)
              }
              val strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx()

              val rad = Math.toRadians(angle.toDouble() - 90.0)
              val startX = (center.x + (radius - tickLen) * cos(rad)).toFloat()
              val startY = (center.y + (radius - tickLen) * sin(rad)).toFloat()
              val endX = (center.x + radius * cos(rad)).toFloat()
              val endY = (center.y + radius * sin(rad)).toFloat()

              drawLine(
                color = tickColor,
                start = Offset(startX, startY),
                end = Offset(endX, endY),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
              )
            }

            // Draw Kaaba Marker directly on the dial ring at qiblaBearing!
            val qiblaRad = Math.toRadians(qiblaBearing.toDouble() - 90.0)
            val kaabaMarkerRadius = radius - 8.dp.toPx()
            val kaabaMarkerX = (center.x + kaabaMarkerRadius * cos(qiblaRad)).toFloat()
            val kaabaMarkerY = (center.y + kaabaMarkerRadius * sin(qiblaRad)).toFloat()

            // Glowing indicator dot on rim
            drawCircle(
              color = if (isAligned) Color(0xFF10B981) else SakeenGold,
              radius = 9.dp.toPx(),
              center = Offset(kaabaMarkerX, kaabaMarkerY)
            )
            drawCircle(
              color = Color.White,
              radius = 4.dp.toPx(),
              center = Offset(kaabaMarkerX, kaabaMarkerY)
            )

            // Direct line from center towards the Kaaba bearing
            drawLine(
              color = if (isAligned) Color(0xFF10B981).copy(alpha = 0.8f) else SakeenGold.copy(alpha = 0.5f),
              start = center,
              end = Offset(kaabaMarkerX, kaabaMarkerY),
              strokeWidth = 2.dp.toPx()
            )
          }

          // Cardinal direction letters (N, E, S, W)
          Box(modifier = Modifier.fillMaxSize()) {
            Text(
              text = "N",
              color = Color(0xFFEF4444),
              fontSize = 15.sp,
              fontWeight = FontWeight.ExtraBold,
              modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp)
            )
            Text(
              text = "S",
              color = TextWhite,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
            )
            Text(
              text = "W",
              color = TextWhite,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 18.dp)
            )
            Text(
              text = "E",
              color = TextWhite,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 18.dp)
            )
          }
        }

        // Top pointer indicator arrow (Phone forward direction)
        Canvas(
          modifier = Modifier
            .size(26.dp)
            .align(Alignment.TopCenter)
        ) {
          val path = Path().apply {
            moveTo(size.width / 2f, size.height)
            lineTo(size.width * 0.2f, 0f)
            lineTo(size.width * 0.8f, 0f)
            close()
          }
          drawPath(path, indicatorColor)
        }

        // Center 3D Isometric Kaaba Icon
        KaabaIsometricIcon(
          modifier = Modifier.size(76.dp)
        )
      }

      Spacer(modifier = Modifier.height(20.dp))

      // 4. Degrees and Location Information
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "${qiblaBearing.toInt()}°",
            color = if (isAligned) Color(0xFF10B981) else TextWhite,
            fontSize = 44.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.testTag("qibla_bearing_degrees")
          )
          Text(
            text = stringResource(R.string.qibla_qibla_bearing_from_north),
            color = TextMuted,
            fontSize = 13.sp
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // City Location Chip
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = com.example.ui.theme.SurfaceInner,
        border = androidx.compose.foundation.BorderStroke(1.dp, SakeenCardBorder),
        modifier = Modifier.clickable { viewModel.toggleCitySheet(true) }
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = null,
            tint = SakeenBlue,
            modifier = Modifier.size(15.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = uiState.location.localizedDisplayName(uiState.isArabic),
            color = TextWhite,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
          )
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      // 5. Distance to Kaaba Card
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("kaaba_distance_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SakeenCardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, SakeenCardBorder)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Surface(
            shape = CircleShape,
            color = com.example.ui.theme.SurfaceAlt,
            modifier = Modifier.size(44.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = SakeenBlue,
                modifier = Modifier.size(22.dp)
              )
            }
          }

          Column(horizontalAlignment = Alignment.End) {
            Text(
              text = stringResource(R.string.qibla_distance_to_kaaba),
              color = TextMuted,
              fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = stringResource(R.string.qibla_distance_km, String.format(Locale.US, "%,d", compass.qiblaInfo.distanceToKaabaKm.toInt())),
                color = TextWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(text = "🕋", fontSize = 16.sp)
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // 6. Sensor Calibration & Accuracy Helper Card
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = com.example.ui.theme.SakeenCardBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, SakeenCardBorder),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(text = "🧭", fontSize = 16.sp)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.qibla_compass_sensor_status),
                color = TextWhite,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
              )
            }

            // Real sensor accuracy: HIGH/MEDIUM = good, LOW/UNRELIABLE = needs figure-8 calibration.
            val needsCalibration = compass.isSensorAvailable && !compass.isManualMode &&
              compass.accuracy <= android.hardware.SensorManager.SENSOR_STATUS_ACCURACY_LOW
            val chipColor = when {
              !compass.isSensorAvailable -> Color(0xFFEF4444)
              compass.disturbed -> Color(0xFFEF4444)
              needsCalibration || !compass.fresh -> Color(0xFFF59E0B)
              else -> Color(0xFF10B981)
            }
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = chipColor.copy(alpha = 0.13f)
            ) {
              Text(
                text = when {
                  !compass.isSensorAvailable -> stringResource(R.string.qibla_simulation)
                  !compass.fresh && !compass.isManualMode -> stringResource(R.string.qibla_starting)
                  compass.disturbed -> stringResource(R.string.qibla_magnetic_interference_move_away_from)
                  needsCalibration -> stringResource(R.string.qibla_needs_calibration_figure_8)
                  !compass.errorDegrees.isNaN() -> (stringResource(R.string.qibla_accurate)) + kotlin.math.round(compass.errorDegrees).toInt() + "°"
                  else -> stringResource(R.string.qibla_accurate_2)
                },
                color = chipColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
              )
            }
          }

          Spacer(modifier = Modifier.height(6.dp))

          Text(
            text = stringResource(R.string.qibla_calibration_tip),
            color = TextMuted,
            fontSize = 11.sp,
            lineHeight = 16.sp
          )

          Spacer(modifier = Modifier.height(10.dp))

          // Manual heading slider: ONLY on phones without a compass sensor (fallback), never shown
          // to normal users — on those it could silently override the real sensor.
          if (!compass.isSensorAvailable) {
          // Option to toggle Manual Heading Slider (useful for testing or no-sensor devices)
            val isManual = compass.isManualMode
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.setManualCompassMode(!isManual) },
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = stringResource(R.string.qibla_set_heading_manually_no_compass),
                color = TextWhite,
                fontSize = 12.sp
              )
              Switch(
                checked = isManual,
                onCheckedChange = { viewModel.setManualCompassMode(it) },
                colors = SwitchDefaults.colors(
                  checkedThumbColor = Color.White,
                  checkedTrackColor = SakeenBlue,
                  uncheckedThumbColor = TextMuted,
                  uncheckedTrackColor = com.example.ui.theme.SurfaceAlt
                )
              )
            }
  
            if (isManual) {
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = stringResource(R.string.qibla_heading_degrees, compass.azimuth.toInt()),
                color = SakeenGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
              )
              Slider(
                value = compass.azimuth,
                onValueChange = { viewModel.setManualHeading(it) },
                valueRange = 0f..360f,
                colors = SliderDefaults.colors(
                  thumbColor = SakeenBlue,
                  activeTrackColor = SakeenBlue,
                  inactiveTrackColor = com.example.ui.theme.SurfaceChip
                )
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Clean isometric Kaaba rendering matching the center icon.
 */
@Composable
private fun KaabaIsometricIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f

    // Top face
    val topPath = Path().apply {
      moveTo(cx, cy - h * 0.32f)
      lineTo(cx + w * 0.34f, cy - h * 0.14f)
      lineTo(cx, cy + h * 0.04f)
      lineTo(cx - w * 0.34f, cy - h * 0.14f)
      close()
    }
    drawPath(topPath, Color(0xFF1E2638))

    // Left face
    val leftPath = Path().apply {
      moveTo(cx - w * 0.34f, cy - h * 0.14f)
      lineTo(cx, cy + h * 0.04f)
      lineTo(cx, cy + h * 0.38f)
      lineTo(cx - w * 0.34f, cy + h * 0.20f)
      close()
    }
    drawPath(leftPath, Color(0xFF0F1522))

    // Right face
    val rightPath = Path().apply {
      moveTo(cx, cy + h * 0.04f)
      lineTo(cx + w * 0.34f, cy - h * 0.14f)
      lineTo(cx + w * 0.34f, cy + h * 0.20f)
      lineTo(cx, cy + h * 0.38f)
      close()
    }
    drawPath(rightPath, Color(0xFF0A0F1A))

    // Gold Kiswah band
    val goldLeft = Path().apply {
      moveTo(cx - w * 0.34f, cy - h * 0.07f)
      lineTo(cx, cy + h * 0.11f)
      lineTo(cx, cy + h * 0.15f)
      lineTo(cx - w * 0.34f, cy - h * 0.03f)
      close()
    }
    drawPath(goldLeft, SakeenGold)

    val goldRight = Path().apply {
      moveTo(cx, cy + h * 0.11f)
      lineTo(cx + w * 0.34f, cy - h * 0.07f)
      lineTo(cx + w * 0.34f, cy - h * 0.03f)
      lineTo(cx, cy + h * 0.15f)
      close()
    }
    drawPath(goldRight, SakeenGold)

    // Kaaba Gold Door on right face
    val doorPath = Path().apply {
      moveTo(cx + w * 0.08f, cy + h * 0.14f)
      lineTo(cx + w * 0.20f, cy + h * 0.08f)
      lineTo(cx + w * 0.20f, cy + h * 0.28f)
      lineTo(cx + w * 0.08f, cy + h * 0.34f)
      close()
    }
    drawPath(doorPath, SakeenAmber)
  }
}
