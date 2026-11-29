package com.example.ui.screens

import com.example.R

import androidx.compose.ui.res.stringResource

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DhikrItem
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldMedium
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MidnightDark
import com.example.ui.viewmodel.PrayerUiState
import com.example.ui.viewmodel.PrayerViewModel

@Composable
fun TasbihScreen(
  uiState: PrayerUiState,
  viewModel: PrayerViewModel,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  val target = uiState.activeDhikr.targetCount
  val progress = (uiState.tasbihCount.toFloat() / target.toFloat()).coerceIn(0f, 1f)
  val animatedProgress by animateFloatAsState(
    targetValue = progress,
    animationSpec = tween(150),
    label = "tasbihProgress"
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MidnightDark)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(top = 16.dp, bottom = 96.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // Top Controls
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("tasbih_back")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.a11y_back), tint = com.example.ui.theme.TextWhite)
        }
        Column(Modifier.weight(1f).padding(end = 6.dp)) {
          Text(
            text = stringResource(R.string.tasbih_title),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = com.example.ui.theme.TextWhite
          )
          Text(
            text = stringResource(R.string.tasbih_total_today, uiState.tasbihTotal.toString()),
            fontSize = 13.sp,
            color = GoldLight
          )
        }

        Row {
          // Vibration toggle
          IconButton(
            onClick = { viewModel.toggleTasbihVibration() },
            modifier = Modifier
              .size(48.dp)
              .padding(5.dp)
              .background(if (uiState.tasbihVibrationEnabled) EmeraldMedium.copy(alpha = 0.2f) else MidnightCard, CircleShape)
              .border(1.dp, com.example.ui.theme.SakeenCardBorder, CircleShape)
              .testTag("tasbih_vibrate_button")
          ) {
            Icon(
              imageVector = Icons.Default.Vibration,
              contentDescription = stringResource(R.string.a11y_toggle_vibration),
              tint = if (uiState.tasbihVibrationEnabled) EmeraldLight else com.example.ui.theme.IconMuted,
              modifier = Modifier.size(20.dp)
            )
          }

          Spacer(modifier = Modifier.width(8.dp))

          // Reset button
          IconButton(
            onClick = { viewModel.resetTasbih() },
            modifier = Modifier
              .size(48.dp)
              .padding(5.dp)
              .background(MidnightCard, CircleShape)
              .border(1.dp, com.example.ui.theme.SakeenCardBorder, CircleShape)
              .testTag("tasbih_reset_button")
          ) {
            Icon(
              imageVector = Icons.Default.Refresh,
              contentDescription = stringResource(R.string.a11y_reset_counter),
              tint = com.example.ui.theme.TextWhite,
              modifier = Modifier.size(20.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Dhikr Selector Carousel
      LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        items(viewModel.presetDhikrs) { dhikr ->
          val isSelected = dhikr.id == uiState.activeDhikr.id
          Surface(
            modifier = Modifier
              .clickable { viewModel.selectDhikr(dhikr) }
              .testTag("dhikr_chip_${dhikr.id}"),
            shape = RoundedCornerShape(14.dp),
            color = if (isSelected) EmeraldMedium else MidnightCard,
            border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) EmeraldLight else com.example.ui.theme.SakeenCardBorder)
          ) {
            Text(
              text = if (uiState.isArabic) dhikr.arabic else dhikr.transliteration,
              color = if (isSelected) Color.Black else com.example.ui.theme.TextWhite,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
              fontSize = 13.sp,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      // Active Dhikr Arabic Card
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MidnightCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.theme.SakeenCardBorder)
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = uiState.activeDhikr.arabic,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = GoldLight,
            textAlign = TextAlign.Center
          )
          if (!uiState.isArabic || uiState.settings.showEnglishTranslation) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = uiState.activeDhikr.transliteration,
              fontSize = 15.sp,
              fontWeight = FontWeight.SemiBold,
              color = com.example.ui.theme.TextWhite
            )
            Text(
              text = "“${uiState.activeDhikr.translation}”",
              fontSize = 12.sp,
              color = com.example.ui.theme.TextMuted,
              textAlign = TextAlign.Center
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(28.dp))

      // Giant Tappable Tasbih Dial
      Box(
        modifier = Modifier
          .size(260.dp)
          .clip(CircleShape)
          .background(
            Brush.radialGradient(
              colors = listOf(Color(0xFF0F3B30), Color(0xFF071B16))
            )
          )
          .border(2.dp, Color(0xFF1E3A33), CircleShape)
          .clickable { viewModel.incrementTasbih() }
          .testTag("tasbih_counter_tap_area"),
        contentAlignment = Alignment.Center
      ) {
        // Progress Arc Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
          val stroke = 12.dp.toPx()
          val radius = (size.minDimension - stroke) / 2f
          val center = Offset(size.width / 2f, size.height / 2f)

          // Background track
          drawCircle(
            color = Color(0x22FFFFFF),
            radius = radius,
            center = center,
            style = Stroke(width = stroke)
          )

          // Active progress arc
          drawArc(
            brush = Brush.sweepGradient(
              colors = listOf(EmeraldLight, GoldLight, EmeraldLight)
            ),
            startAngle = -90f,
            sweepAngle = animatedProgress * 360f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
          )
        }

        // Counter Numbers inside circle
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "${uiState.tasbihCount}",
            fontSize = 64.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
          )
          Text(
            text = stringResource(R.string.tasbih_of_target, target),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = GoldLight
          )
          Spacer(modifier = Modifier.height(4.dp))
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color(0x3310B981)
          ) {
            Text(
              text = stringResource(R.string.tasbih_lap, (uiState.tasbihLap + 1).toString()),
              color = EmeraldLight,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = stringResource(R.string.tasbih_tap_to_count),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = 0.4f),
            letterSpacing = 1.sp
          )
        }
      }
    }
  }
}
