package com.example.ui.components

import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.res.stringResource

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.PrayerSchedule
import com.example.data.model.PrayerType
import com.example.data.model.UserLocation
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldMedium
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary

@Composable
fun IslamicHeaderCard(
  location: UserLocation,
  schedule: PrayerSchedule?,
  isArabic: Boolean,
  onToggleLanguage: () -> Unit,
  onOpenBatteryGuide: () -> Unit,
  onOpenLocationSheet: () -> Unit,
  onOpenSettings: () -> Unit,
  onPreviousDay: () -> Unit,
  onNextDay: () -> Unit,
  onResetToday: () -> Unit,
  modifier: Modifier = Modifier
) {
  val animatedProgress by animateFloatAsState(
    targetValue = schedule?.progressToNext ?: 0.5f,
    animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
    label = "headerProgress"
  )

  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
  ) {
    // Background Mosque artwork
    Image(
      painter = painterResource(id = R.drawable.img_masjid_hero),
      contentDescription = null,
      modifier = Modifier
        .fillMaxWidth()
        .height(310.dp),
      contentScale = ContentScale.Crop
    )

    // Layered atmospheric gradients
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(310.dp)
        .background(
          Brush.verticalGradient(
            colors = listOf(
              Color(0xBB031A14),
              Color(0xDD062920),
              Color(0xFA02120E)
            )
          )
        )
    )

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
      // 1. Top Bar: Location Chip + Quick Actions
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Location Selector Badge
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = Color(0xFF0F382E).copy(alpha = 0.85f),
          border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldLight.copy(alpha = 0.4f)),
          modifier = Modifier
            .clickable { onOpenLocationSheet() }
            .testTag("location_selector_chip")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Default.LocationOn,
              contentDescription = null,
              tint = EmeraldLight,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = location.localizedDisplayName(isArabic),
              color = Color.White,
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "▼",
              color = EmeraldLight,
              fontSize = 9.sp
            )
          }
        }

        // Actions: Language Toggle + Settings
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Surface(
            shape = CircleShape,
            color = Color(0xFF0F382E).copy(alpha = 0.75f),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E5244)),
            modifier = Modifier
              .clickable { onToggleLanguage() }
              .testTag("language_toggle_button")
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = stringResource(R.string.header_switch_language_label),
                color = GoldLight,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }

          Surface(
            shape = CircleShape,
            color = Color(0xFF0F382E).copy(alpha = 0.75f),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E5244)),
            modifier = Modifier
              .clickable { onOpenSettings() }
              .minimumInteractiveComponentSize()
              .testTag("settings_button")
          ) {
            Box(
              modifier = Modifier.padding(8.dp),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = stringResource(R.string.a11y_settings),
                tint = Color.White,
                modifier = Modifier.size(18.dp)
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // 2. Next Prayer Countdown Hero Card
      val nextPrayer = schedule?.nextPrayer
      val nextPrayerName = if (nextPrayer != null) {
        if (schedule.isFriday && nextPrayer.type == PrayerType.DHUHR) {
          stringResource(R.string.header_jum_a_salah)
        } else {
          if (isArabic) nextPrayer.type.arabicName else nextPrayer.type.englishName
        }
      } else {
        stringResource(R.string.header_prayer)
      }

      Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0A261F).copy(alpha = 0.7f),
        border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = GoldLight,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.header_next_prayer, nextPrayerName),
                color = GoldLight,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
              )
            }

            if (nextPrayer != null) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF134237),
                border = androidx.compose.foundation.BorderStroke(0.8.dp, EmeraldLight.copy(alpha = 0.6f))
              ) {
                Text(
                  text = nextPrayer.formatTime(false, isArabic),
                  color = EmeraldLight,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Big Countdown Display
          Text(
            text = schedule?.timeUntilNextFormatted ?: "--",
            color = Color.White,
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
            modifier = Modifier.testTag("countdown_timer_text")
          )

          Spacer(modifier = Modifier.height(10.dp))

          // Animated Smooth Progress Bar
          LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(RoundedCornerShape(3.dp)),
            color = EmeraldLight,
            trackColor = Color(0xFF13362C),
            strokeCap = StrokeCap.Round
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // 3. Date Navigation Row (Gregorian + Hijri)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = onPreviousDay,
          modifier = Modifier.size(48.dp).testTag("prev_day_button")
        ) {
          Icon(
            imageVector = Icons.Default.ChevronLeft,
            contentDescription = stringResource(R.string.a11y_previous_day),
            tint = Color.White.copy(alpha = 0.8f)
          )
        }

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .clickable { onResetToday() }
            .testTag("reset_today_button")
        ) {
          Text(
            text = (if (isArabic) schedule?.hijriDateFormatted else schedule?.hijriDateFormattedEn) ?: "",
            color = GoldLight,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = (if (isArabic) schedule?.gregorianDateFormatted else schedule?.gregorianDateFormattedEn) ?: "",
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 11.sp
          )
        }

        IconButton(
          onClick = onNextDay,
          modifier = Modifier.size(48.dp).testTag("next_day_button")
        ) {
          Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = stringResource(R.string.a11y_next_day),
            tint = Color.White.copy(alpha = 0.8f)
          )
        }
      }
    }
  }
}
