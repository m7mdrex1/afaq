package com.example.ui.components

import com.example.R

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.TextButton

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness3
import androidx.compose.material.icons.filled.Brightness5
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PrayerTime
import com.example.data.model.PrayerType
import com.example.ui.theme.SakeenAmber
import com.example.ui.theme.SakeenBlue
import com.example.ui.theme.SakeenBlueContainer
import com.example.ui.theme.SakeenCardBg
import com.example.ui.theme.SakeenCardBorder
import com.example.ui.theme.SakeenCoral
import com.example.ui.theme.SakeenGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun PrayerTimeCard(
  prayer: PrayerTime,
  is24Hour: Boolean,
  isArabic: Boolean,
  isNotificationEnabled: Boolean,
  isFriday: Boolean = false,
  remainingTimeFormatted: String = "",
  /** Live countdown: template containing [COUNTDOWN_MARK] + a lambda read only by the digits. */
  remainingTimeTemplate: String = "",
  remainingTime: () -> String = { "" },
  showEnglishTranslation: Boolean = false,
  onToggleNotification: () -> Unit,
  modifier: Modifier = Modifier,
  /** Marked as prayed today (resets at Fajr). */
  isPrayed: Boolean = false,
  /** null = no check box (e.g. Sunrise). */
  onTogglePrayed: (() -> Unit)? = null,
  /** Small extra label under the name (e.g. traveler mode "Qasr: 2 rak'as"). */
  badge: String? = null,
  isExcused: Boolean = false,
  excusedMode: Boolean = false,
  onFindMosques: (() -> Unit)? = null
) {
  val strike = if (isPrayed && !isExcused) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
  val prayedAlpha by androidx.compose.animation.core.animateFloatAsState(if (isPrayed && !isExcused) 0.55f else 1f, label = "prayedAlpha")
  // The check box is active only once the prayer's time has come.
  val canMark = onTogglePrayed != null && prayer.time.timeInMillis <= System.currentTimeMillis()
  val checkBox: @Composable () -> Unit = {
    if (onTogglePrayed != null) {
      IconButton(
        onClick = { if (canMark) onTogglePrayed() },
        enabled = canMark,
        modifier = Modifier.size(48.dp).testTag("prayed_toggle_${prayer.type.name.lowercase()}")
      ) {
        // pop + cross-fade when marked
        val pop = remember { androidx.compose.animation.core.Animatable(1f) }
        var lastPrayed by remember { mutableStateOf(isPrayed) }
        androidx.compose.runtime.LaunchedEffect(isPrayed) {
          if (isPrayed && !lastPrayed) {
            pop.snapTo(0.6f)
            pop.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.42f, stiffness = 500f))
          }
          lastPrayed = isPrayed
        }
        androidx.compose.animation.Crossfade(targetState = isPrayed, animationSpec = androidx.compose.animation.core.tween(160), label = "check") { done ->
          Icon(
            imageVector = if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = stringResource(if (isExcused || excusedMode) R.string.women_mark_excused else R.string.prayer_prayed),
            tint = when {
              done && isExcused -> com.example.ui.theme.RestPink
              done -> Color(0xFF10B981)
              canMark -> (if (prayer.isNext || prayer.isCurrent) Color.White else com.example.ui.theme.TextWhite).copy(alpha = 0.85f)
              else -> (if (prayer.isNext || prayer.isCurrent) Color.White else com.example.ui.theme.TextWhite).copy(alpha = 0.25f)
            },
            modifier = Modifier.size(24.dp)
              .background(if (isExcused) Color(0xFF0E131F) else Color.Transparent, CircleShape)
              .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
          )
        }
      }
    }
  }
  // Narrow phones (e.g. 320–360dp wide, or big 'display size'): tighter time text.
  val narrow = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 380
  val width = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
  val stacked = width < 350 || (width < 420 && androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.1f)

  var isExpanded by remember { mutableStateOf(false) }
  val isHighlighted = prayer.isNext || prayer.isCurrent
  val isFridayDhuhr = isFriday && prayer.type == PrayerType.DHUHR

  // When the next prayer changes, the old card fades back to normal while the new one lights up.
  androidx.compose.animation.Crossfade(
    targetState = isHighlighted,
    animationSpec = androidx.compose.animation.core.tween(380, easing = EmphasizedDecelerate),
    label = "prayerHighlight"
  ) { highlighted ->
  if (highlighted) {
    // 1. Featured Active Prayer Card (Solid Soft Blue style from Mockup)
    Card(
      modifier = modifier
        .fillMaxWidth()
        .graphicsLayer { alpha = prayedAlpha }
        .pressScale()
        .clickable { isExpanded = !isExpanded }
        .testTag("prayer_card_${prayer.type.name.lowercase()}"),
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = SakeenBlue),
      elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
      Column(modifier = Modifier.padding(horizontal = if (narrow) 12.dp else 16.dp, vertical = 14.dp)) {
        PrayerCardContent(stacked = stacked,
          minSingleLineWidth = if (isFridayDhuhr) fridayRowWidth(stringResource(R.string.prayer_jum_a_salah), prayer.formatTime(is24Hour, isArabic), narrow, true, onTogglePrayed != null) else null,
          name = {
          // Left: Icon + Name + Time Left
          // weight(1f): the name takes the remaining space and shortens with … instead of pushing the time off-screen
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f).padding(end = if (isFridayDhuhr) 4.dp else 8.dp)) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = Color.White.copy(alpha = 0.2f),
              modifier = Modifier.size(if (isFridayDhuhr) 44.dp else 46.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = if (isFridayDhuhr) Icons.Default.Mosque else getPrayerIcon(prayer.type),
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(24.dp)
                )
              }
            }

            Spacer(modifier = Modifier.width(if (isFridayDhuhr || narrow) 8.dp else 10.dp))

            Column {
              Text(
                text = if (isFridayDhuhr) (stringResource(R.string.prayer_jum_a_salah)) else (if (isArabic) prayer.type.arabicName else prayer.type.englishName),
                textDecoration = strike,
                color = Color.White,
                fontSize = if (isFridayDhuhr) 17.sp else 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = if (isFridayDhuhr) 1 else 2,
                softWrap = !isFridayDhuhr,
                lineHeight = 20.sp,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
              )
              if (badge != null) QasrBadge(badge)
              if (remainingTimeTemplate.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                CountdownText(
                  template = remainingTimeTemplate,
                  time = remainingTime,
                  color = Color.White.copy(alpha = 0.85f),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Medium
                )
              } else if (remainingTimeFormatted.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = remainingTimeFormatted,
                  color = Color.White.copy(alpha = 0.85f),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Medium,
                  maxLines = 1
                )
              }
            }
          }

        }, actions = {
          // Time and controls get their own line when larger text needs the room.
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = prayer.formatTime(is24Hour, isArabic),
              textDecoration = strike,
              color = Color.White,
              fontSize = if (narrow) 17.sp else if (isFridayDhuhr) 19.sp else 20.sp,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              softWrap = false
            )

            Spacer(modifier = Modifier.width(if (isFridayDhuhr || narrow) 2.dp else 4.dp))

            checkBox()

            IconButton(
              onClick = onToggleNotification,
              modifier = Modifier
                .size(48.dp)
                .testTag("notification_toggle_${prayer.type.name.lowercase()}")
            ) {
              Icon(
                imageVector = if (isNotificationEnabled) Icons.Default.Notifications else Icons.Default.NotificationsOff,
                contentDescription = stringResource(R.string.a11y_toggle_notification),
                tint = Color.White,
                modifier = Modifier.size(20.dp)
              )
            }
          }
        })

        if (onFindMosques != null) NearbyMosquesButton(prayer.type, Color.White, onFindMosques)

        // Expandable Detail
        AnimatedVisibility(
          visible = isExpanded,
          enter = fadeIn() + expandVertically(),
          exit = fadeOut() + shrinkVertically()
        ) {
          Column(modifier = Modifier.padding(top = 10.dp)) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = Color.Black.copy(alpha = 0.15f),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text(
                  text = prayer.type.sunnahRawatibAr,
                  color = Color.White,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold
                )
                if (showEnglishTranslation) {
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = prayer.type.sunnahRawatibEn,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 11.sp
                  )
                }
              }
            }
          }
        }
      }
    }
  } else {
    // 2. Standard Prayer Row Card (Dark Card style from Mockup)
    Card(
      modifier = modifier
        .fillMaxWidth()
        .graphicsLayer { alpha = prayedAlpha }
        .pressScale()
        .clickable { isExpanded = !isExpanded }
        .testTag("prayer_card_${prayer.type.name.lowercase()}"),
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = SakeenCardBg),
      border = androidx.compose.foundation.BorderStroke(1.dp, SakeenCardBorder)
    ) {
      Column(modifier = Modifier.padding(horizontal = if (narrow) 12.dp else 16.dp, vertical = 13.dp)) {
        PrayerCardContent(stacked = stacked,
          minSingleLineWidth = if (isFridayDhuhr) fridayRowWidth(stringResource(R.string.prayer_jum_a_salah), prayer.formatTime(is24Hour, isArabic), narrow, false, onTogglePrayed != null) else null,
          name = {
          // Left: Icon + Name
          // weight(1f): the name takes the remaining space and shortens with … instead of pushing the time off-screen
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f).padding(end = if (isFridayDhuhr) 4.dp else 8.dp)) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = getPrayerIconBg(prayer.type),
              modifier = Modifier.size(44.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = if (isFridayDhuhr) Icons.Default.Mosque else getPrayerIcon(prayer.type),
                  contentDescription = null,
                  tint = getPrayerIconTint(prayer.type),
                  modifier = Modifier.size(22.dp)
                )
              }
            }

            Spacer(modifier = Modifier.width(if (isFridayDhuhr || narrow) 8.dp else 10.dp))

            Column {
              Text(
                text = if (isFridayDhuhr) (stringResource(R.string.prayer_jum_a_salah)) else (if (isArabic) prayer.type.arabicName else prayer.type.englishName),
                textDecoration = strike,
                color = if (prayer.isPassed) TextMuted else TextWhite,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = if (isFridayDhuhr) 1 else 2,
                softWrap = !isFridayDhuhr,
                lineHeight = 20.sp,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
              )
              if (badge != null) QasrBadge(badge)
              if (showEnglishTranslation) {
                Text(
                  text = prayer.type.englishName,
                  color = TextMuted,
                  fontSize = 11.sp
                )
              }
            }
          }

        }, actions = {
          // Time and controls get their own line when larger text needs the room.
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = prayer.formatTime(is24Hour, isArabic),
              textDecoration = strike,
              maxLines = 1,
              softWrap = false,
              color = if (prayer.isPassed) TextMuted else TextWhite,
              fontSize = if (narrow) 16.sp else 19.sp,
              fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.width(if (isFridayDhuhr || narrow) 2.dp else 4.dp))

            checkBox()

            IconButton(
              onClick = onToggleNotification,
              modifier = Modifier
                .size(48.dp)
                .testTag("notification_toggle_${prayer.type.name.lowercase()}")
            ) {
              Icon(
                imageVector = if (isNotificationEnabled) Icons.Default.Notifications else Icons.Default.NotificationsOff,
                contentDescription = stringResource(R.string.a11y_toggle_notification),
                tint = if (isNotificationEnabled) TextMuted else com.example.ui.theme.IconMuted.copy(alpha = 0.5f),
                modifier = Modifier.size(19.dp)
              )
            }
          }
        })

        if (onFindMosques != null) NearbyMosquesButton(prayer.type, SakeenBlue, onFindMosques)

        // Expandable Detail
        AnimatedVisibility(
          visible = isExpanded,
          enter = fadeIn() + expandVertically(),
          exit = fadeOut() + shrinkVertically()
        ) {
          Column(modifier = Modifier.padding(top = 10.dp)) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = com.example.ui.theme.SurfaceInner,
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text(
                  text = prayer.type.sunnahRawatibAr,
                  color = SakeenBlue,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold
                )
                if (showEnglishTranslation) {
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = prayer.type.sunnahRawatibEn,
                    color = TextMuted,
                    fontSize = 11.sp
                  )
                }
              }
            }
          }
        }
      }
    }
  }
  }
}

@Composable
private fun NearbyMosquesButton(type: PrayerType, color: Color, onClick: () -> Unit) {
  TextButton(
    onClick = onClick,
    modifier = Modifier.heightIn(min = 48.dp).testTag("nearby_mosques_${type.name.lowercase()}")
  ) {
    Icon(Icons.Default.Mosque, contentDescription = null, tint = color, modifier = Modifier.size(17.dp))
    Spacer(Modifier.width(8.dp))
    Text(stringResource(R.string.mosques_nearby), color = color)
  }
}

/** Keep the familiar single row normally; give larger text a full-width name and countdown. */
@Composable
private fun PrayerCardContent(
  stacked: Boolean,
  minSingleLineWidth: Dp? = null,
  name: @Composable RowScope.() -> Unit,
  actions: @Composable () -> Unit
) {
  BoxWithConstraints(Modifier.fillMaxWidth()) {
  if (stacked || (minSingleLineWidth != null && maxWidth < minSingleLineWidth)) {
    Column {
      Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, content = name)
      Spacer(Modifier.height(8.dp))
      Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { actions() }
    }
  } else {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      name()
      actions()
    }
  }
  }
}

/** Measure the real localized label before choosing a row; keep Friday's name intact. */
@Composable
private fun fridayRowWidth(title: String, time: String, narrow: Boolean, highlighted: Boolean, hasCheck: Boolean): Dp {
  val measurer = rememberTextMeasurer()
  val style = LocalTextStyle.current
  val titleWidth = measurer.measure(AnnotatedString(title),
    style.copy(fontSize = 17.sp, fontWeight = if (highlighted) FontWeight.Bold else FontWeight.SemiBold),
    softWrap = false, maxLines = 1).size.width
  val timeWidth = measurer.measure(AnnotatedString(time),
    style.copy(fontSize = if (narrow) (if (highlighted) 17.sp else 16.sp) else 19.sp,
      fontWeight = if (highlighted) FontWeight.ExtraBold else FontWeight.Bold),
    softWrap = false, maxLines = 1).size.width
  return with(LocalDensity.current) { (titleWidth + timeWidth).toDp() } +
    44.dp + 8.dp + 4.dp + 2.dp + 48.dp + (if (hasCheck) 48.dp else 0.dp) + 2.dp
}

private fun getPrayerIcon(type: PrayerType): ImageVector {
  return when (type) {
    PrayerType.FAJR -> Icons.Default.WbTwilight
    PrayerType.SUNRISE -> Icons.Default.WbSunny
    PrayerType.DHUHR -> Icons.Default.Brightness5
    PrayerType.ASR -> Icons.Default.Brightness6
    PrayerType.MAGHRIB -> Icons.Default.WbTwilight
    PrayerType.ISHA -> Icons.Default.Brightness3
  }
}

private fun getPrayerIconTint(type: PrayerType): Color {
  return when (type) {
    PrayerType.FAJR -> Color(0xFF60A5FA)
    PrayerType.SUNRISE -> SakeenAmber
    PrayerType.DHUHR -> SakeenGold
    PrayerType.ASR -> SakeenAmber
    PrayerType.MAGHRIB -> SakeenCoral
    PrayerType.ISHA -> Color(0xFF818CF8)
  }
}

private fun getPrayerIconBg(type: PrayerType): Color {
  return when (type) {
    PrayerType.FAJR -> Color(0x223B82F6)
    PrayerType.SUNRISE -> Color(0x22F59E0B)
    PrayerType.DHUHR -> Color(0x22FBBF24)
    PrayerType.ASR -> Color(0x22F59E0B)
    PrayerType.MAGHRIB -> Color(0x22F97316)
    PrayerType.ISHA -> Color(0x226366F1)
  }
}


@Composable
private fun QasrBadge(text: String) {
  androidx.compose.material3.Surface(
    shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    color = Color(0x3314B8A6),
    modifier = Modifier.padding(top = 3.dp).testTag("qasr_badge")
  ) {
    Text(text, color = Color(0xFF2DD4BF), fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
  }
}
