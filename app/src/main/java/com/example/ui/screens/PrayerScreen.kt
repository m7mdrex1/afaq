package com.example.ui.screens

import androidx.compose.ui.res.stringResource

import androidx.compose.runtime.getValue
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import com.example.ui.components.enterStagger
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.PrayerType
import com.example.ui.NearbyMosques
import com.example.ui.components.CitySelectionSheet
import com.example.ui.components.PrayerTimeCard
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.theme.SakeenBlue
import com.example.ui.theme.SakeenCardBg
import com.example.ui.theme.SakeenCardBorder
import com.example.ui.theme.SakeenNavyDark
import com.example.ui.theme.SakeenNavyDeep
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.viewmodel.PrayerUiState
import com.example.ui.viewmodel.PrayerViewModel
import kotlinx.coroutines.launch

@Composable
fun PrayerScreen(
  uiState: PrayerUiState,
  viewModel: PrayerViewModel,
  modifier: Modifier = Modifier
) {
  val isArabic = uiState.isArabic
  val schedule = uiState.schedule
  val prayers = schedule?.prayers ?: emptyList()
  val prayed by viewModel.prayed.collectAsState()
  val excused by viewModel.excused.collectAsState()
  val dayCount by viewModel.dayPrayedCount.collectAsState()
  val dayExcusedCount by viewModel.dayExcusedCount.collectAsState()
  val celebrate by viewModel.celebrate.collectAsState()
  // e.g. after Fajr passes while the app was in the background → new prayer day
  var showRamadan by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
  val ctx = androidx.compose.ui.platform.LocalContext.current
  val snackbar = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val findMosques: () -> Unit = {
    NearbyMosques.open(ctx)?.let { message ->
      snackbar.currentSnackbarData?.dismiss()
      scope.launch { snackbar.showSnackbar(ctx.getString(message)) }
    }
  }
  var traveling by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(com.example.travel.Travel.isActive(ctx)) }
  var showTravelInfo by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
  var showStats by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
  var showPicker by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
  val sel = uiState.selectedDate
  val now = java.util.Calendar.getInstance()
  val isToday = sel.get(java.util.Calendar.YEAR) == now.get(java.util.Calendar.YEAR) &&
    sel.get(java.util.Calendar.DAY_OF_YEAR) == now.get(java.util.Calendar.DAY_OF_YEAR)
  // Live countdown: ticks on its own each second (only the texts using it recompose); when the
  // next prayer arrives, the schedule is refreshed so the highlight moves on.
  val left = com.example.ui.components.rememberCountdown(schedule?.nextTargetMillis ?: 0L) { viewModel.onScreenResumed() }
  androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
    viewModel.onScreenResumed()
    traveling = com.example.travel.Travel.isActive(ctx)
    onPauseOrDispose { }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(SakeenNavyDark)
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding(),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 14.dp)
    ) {
      // 1. Header: greeting + next prayer + city, then the two dates (tap → Afaq calendar)
      item {
        val next = prayers.firstOrNull { it.isNext }
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (hour in 4..11) (stringResource(R.string.prayer_good_morning)) else (stringResource(R.string.prayer_good_evening)),
              color = TextMuted, fontSize = 13.sp
            )
            if (next != null && isToday) {
              val name = if (isArabic) next.type.arabicName else next.type.englishName
              // only the rolling digits recompose each second, not this whole header item
              com.example.ui.components.CountdownText(
                template = stringResource(R.string.prayer_name_in_time, name, com.example.ui.components.COUNTDOWN_MARK),
                time = { left.value },
                color = TextWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("header_next_prayer")
              )
            } else Text(
              text = stringResource(R.string.prayer_prayer_times),
              color = TextWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1,
              modifier = Modifier.testTag("header_next_prayer")
            )
          }
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = com.example.ui.theme.SurfaceInner,
            border = androidx.compose.foundation.BorderStroke(0.8.dp, SakeenCardBorder),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(20.dp))
              .clickable { viewModel.toggleCitySheet(true) }
              .testTag("location_chip")
          ) {
            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.LocationOn, contentDescription = null, tint = SakeenBlue, modifier = Modifier.size(14.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(uiState.location.localizedCityName(isArabic), color = TextWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Dates card: ‹ Hijri (big) / Gregorian (small) › — tap the middle for the calendar
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = SakeenCardBg,
          border = androidx.compose.foundation.BorderStroke(1.dp, SakeenCardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
            IconButton(onClick = { viewModel.changeSelectedDate(-1) }, modifier = Modifier.testTag("prev_day_button")) {
              Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.a11y_previous_day), tint = TextMuted)
            }
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable { showPicker = true }
                .padding(vertical = 4.dp)
                .testTag("open_date_picker")
            ) {
              androidx.compose.animation.AnimatedContent(
                targetState = (if (isArabic) schedule?.hijriDateFormatted else schedule?.hijriDateFormattedEn) ?: "",
                transitionSpec = {
                  (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220)) +
                    androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(220)) { it / 3 }) togetherWith
                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120))
                },
                label = "hijriDate"
              ) { txt ->
                Text(text = txt, color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
              }
              Spacer(modifier = Modifier.height(2.dp))
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = SakeenBlue, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = (if (isArabic) schedule?.gregorianDateFormatted else schedule?.gregorianDateFormattedEn) ?: "",
                  color = TextMuted, fontSize = 12.sp, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
              }
            }
            IconButton(onClick = { viewModel.changeSelectedDate(1) }, modifier = Modifier.testTag("next_day_button")) {
              Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.a11y_next_day), tint = TextMuted)
            }
          }
        }

        androidx.compose.animation.AnimatedVisibility(visible = !isToday) {
          Box(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = SakeenBlue,
              modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .clickable { viewModel.setSelectedDate(null) }
                .testTag("back_to_today")
            ) {
              Text(
                text = stringResource(R.string.prayer_back_to_today),
                color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
      }

      // 1a. Ramadan card (only while Ramadan mode is active)
      item {
        com.example.ramadan.RamadanCard(is24h = uiState.settings.is24HourFormat, onOpen = { showRamadan = true })
      }

      // 1a'. Sunnah fast (Mon/Thu, white days) — live countdown to iftar
      item {
        com.example.fasting.SunnahFastCard(is24h = uiState.settings.is24HourFormat)
        Spacer(modifier = Modifier.height(10.dp))
      }

      // 1a''. Traveler mode: one-tap switch + banner while traveling
      item {
        com.example.travel.TravelToggleChip(active = traveling) { on ->
          com.example.travel.Travel.setActive(ctx, on)
          traveling = on
          viewModel.onScreenResumed()
        }
        androidx.compose.animation.AnimatedVisibility(visible = traveling) {
          Column(Modifier.padding(top = 8.dp)) {
            com.example.travel.TravelCard(is24h = uiState.settings.is24HourFormat, isArabic = isArabic, onOpen = { showTravelInfo = true })
          }
        }
        Spacer(modifier = Modifier.height(10.dp))
      }

      // 1b. Daily prayed counter (the prayer day resets at Fajr)
      item {
        DailyPrayedCounter(count = dayCount, isArabic = isArabic, onClick = { showStats = true }, restActive = uiState.restActive || dayExcusedCount > 0)
        Spacer(modifier = Modifier.height(12.dp))
      }

      // 2. Prayer Cards List (Clean, without green box)
      itemsIndexed(prayers, key = { _, p -> "${sel.get(java.util.Calendar.DAY_OF_YEAR)}-${p.type}" }) { staggerIndex, prayer ->
        Column(modifier = Modifier.enterStagger(staggerIndex)) {
        val remainingTemplate = if (prayer.isNext) {
          stringResource(R.string.prayer_time_left, com.example.ui.components.COUNTDOWN_MARK)
        } else {
          ""
        }

        PrayerTimeCard(
          prayer = prayer,
          is24Hour = uiState.settings.is24HourFormat,
          isArabic = isArabic,
          isNotificationEnabled = uiState.settings.notificationsEnabled[prayer.type] ?: true,
          isFriday = uiState.isFriday,
          remainingTimeTemplate = remainingTemplate,
          remainingTime = { left.value },
          showEnglishTranslation = uiState.settings.showEnglishTranslation,
          onToggleNotification = { viewModel.togglePrayerNotification(prayer.type) },
          isPrayed = prayer.type in prayed,
          isExcused = prayer.type in excused,
          excusedMode = uiState.restActive,
          onTogglePrayed = if (prayer.type.isObligatory) ({ viewModel.togglePrayed(prayer.type) }) else null,
          badge = if (traveling && prayer.type in com.example.travel.Travel.QASR_PRAYERS) stringResource(R.string.travel_qasr_badge) else null,
          onFindMosques = findMosques.takeIf { prayer.type.isObligatory }
        )
        Spacer(modifier = Modifier.height(10.dp))
      }
      }

      // One-time, dismissible "Support Afaq" card (Play build, long-time users only)
      if (com.example.donate.Donations.isAvailable) item { com.example.donate.SupportNudgeCard() }

      // Bottom breathing room for navigation bar
      item {
        Spacer(modifier = Modifier.height(96.dp))
      }
    }

    SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))

    // Modal City Selector Sheet
    if (uiState.isCitySheetOpen) {
      CitySelectionSheet(
        currentLocation = uiState.location,
        isGpsLoading = uiState.isGpsLoading,
        onSelectCity = { viewModel.setLocation(it) },
        onRequestGps = { viewModel.requestGpsLocation() },
        onDismiss = { viewModel.toggleCitySheet(false) }
      )
    }

    if (showRamadan) com.example.ramadan.RamadanSheet { showRamadan = false }
    if (showTravelInfo) com.example.travel.TravelInfoSheet(is24h = uiState.settings.is24HourFormat, isArabic = isArabic) { showTravelInfo = false }
    if (showStats) com.example.ui.components.StatsSheet(isArabic = isArabic, onDismiss = { showStats = false })
    if (showPicker) {
      com.example.ui.components.DualCalendarSheet(
        selected = sel,
        hijriAdjust = uiState.settings.hijriAdjustmentDays,
        isArabic = isArabic,
        onPick = { viewModel.setSelectedDay(it); showPicker = false },
        onDismiss = { showPicker = false }
      )
    }

    // All five prayers done → celebration (only on the 4 → 5 transition, not on app open)
    com.example.ui.components.CompletionCelebration(trigger = celebrate, isArabic = isArabic, onConsumed = { viewModel.consumeCelebration() })
    val prayedEvent by viewModel.prayedEvent.collectAsState()
    com.example.ui.components.PrayedToast(
      event = prayedEvent,
      count = prayed.count { it.isObligatory },
      isArabic = isArabic,
      modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)
    )

    // Modal Settings Sheet
    if (uiState.isSettingsSheetOpen) {
      SettingsBottomSheet(
        settings = uiState.settings,
        onUpdateSettings = { viewModel.updateSettings(it) },
        onTestJumaNotification = { viewModel.triggerTestJumaNotification() },
        onDismiss = { viewModel.toggleSettingsSheet(false) }
      )
    }
  }
}

/** "3 of 5 prayers" with five dots; turns green when all five are done. */
@Composable
internal fun DailyPrayedCounter(count: Int, isArabic: Boolean, onClick: () -> Unit = {}, restActive: Boolean = false) {
  val done = count.coerceIn(0, 5)
  val complete = done == 5
  androidx.compose.material3.Surface(
    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    color = if (complete && restActive) com.example.ui.theme.RestPink.copy(alpha = 0.08f) else if (complete) Color(0x2210B981) else com.example.ui.theme.SakeenCardBg,
    border = androidx.compose.foundation.BorderStroke(1.dp, if (complete && restActive) com.example.ui.theme.RestPink.copy(alpha = 0.35f) else if (complete) Color(0x6610B981) else com.example.ui.theme.SakeenCardBorder),
    modifier = Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp)).clickable(onClick = onClick).testTag("open_stats")
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = when {
          restActive -> com.example.ui.components.appStringResource(R.string.women_daily_tracking, isArabic, done.toString())
          complete -> com.example.ui.components.appStringResource(R.string.prayer_all_five_prayers_done_today, isArabic)
          else -> com.example.ui.components.appStringResource(R.string.prayer_done_of_five, isArabic, done.toString())
        },
        color = if (restActive && complete) com.example.ui.theme.RestPink else if (complete) Color(0xFF10B981) else TextWhite,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.weight(1f)
      )
      Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(5.dp)) {
        repeat(5) { i ->
          val on = i < done
          val c by androidx.compose.animation.animateColorAsState(
            if (on && restActive) com.example.ui.theme.RestPink else if (on) Color(0xFF10B981) else com.example.ui.theme.SurfaceChip, androidx.compose.animation.core.tween(300), label = "dot$i"
          )
          val sc by androidx.compose.animation.core.animateFloatAsState(
            if (on) 1f else 0.8f, androidx.compose.animation.core.spring(dampingRatio = 0.4f, stiffness = 400f), label = "dotScale$i"
          )
          androidx.compose.foundation.layout.Box(
            modifier = Modifier
              .size(9.dp)
              .graphicsLayer { scaleX = sc; scaleY = sc }
              .background(c, androidx.compose.foundation.shape.CircleShape)
          )
        }
      }
    }
  }
}
