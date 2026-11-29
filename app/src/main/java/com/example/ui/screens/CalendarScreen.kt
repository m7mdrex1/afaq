package com.example.ui.screens

import com.example.R

import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.calculator.HijriCalendarHelper
import com.example.data.model.IslamicEvent
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldMedium
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MidnightDark
import com.example.ui.viewmodel.PrayerUiState
import com.example.ui.viewmodel.PrayerViewModel
import java.util.Calendar

@Composable
fun CalendarScreen(
  uiState: PrayerUiState,
  viewModel: PrayerViewModel,
  modifier: Modifier = Modifier
) {
  val todayHijri = HijriCalendarHelper.fromGregorian(Calendar.getInstance(), uiState.settings.hijriAdjustmentDays)

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MidnightDark)
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp)
    ) {
      // Header
      item {
        Text(
          text = stringResource(R.string.calendar_title),
          fontSize = 22.sp,
          fontWeight = FontWeight.Bold,
          color = com.example.ui.theme.TextWhite
        )
        Text(
          text = stringResource(R.string.calendar_subtitle),
          fontSize = 13.sp,
          color = GoldLight
        )
        Spacer(modifier = Modifier.height(16.dp))
      }

      // Today's Hijri Card
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = Color(0xFF0C2B22)),
          border = androidx.compose.foundation.BorderStroke(1.2.dp, EmeraldMedium)
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = GoldLight, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = todayHijri.formattedArabic,
              fontSize = 24.sp,
              fontWeight = FontWeight.Bold,
              color = GoldLight
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = todayHijri.formattedEnglish,
              fontSize = 16.sp,
              fontWeight = FontWeight.SemiBold,
              color = Color.White
            )
            Text(
              text = uiState.schedule?.gregorianDateFormatted ?: "",
              fontSize = 13.sp,
              color = Color.White.copy(alpha = 0.7f)
            )
          }
        }
        Spacer(modifier = Modifier.height(20.dp))
      }

      // Important Islamic Dates
      item {
        Text(
          text = stringResource(R.string.calendar_key_dates),
          fontSize = 17.sp,
          fontWeight = FontWeight.Bold,
          color = com.example.ui.theme.TextWhite
        )
        Spacer(modifier = Modifier.height(10.dp))
      }

      items(viewModel.islamicEvents) { event ->
        EventCard(event = event, currentHijriMonth = todayHijri.month)
        Spacer(modifier = Modifier.height(10.dp))
      }
    }
  }
}

@Composable
private fun EventCard(
  event: IslamicEvent,
  currentHijriMonth: Int
) {
  val isUpcomingSoon = (event.hijriMonthIndex - currentHijriMonth + 12) % 12 in 0..2

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MidnightCard),
    border = androidx.compose.foundation.BorderStroke(
      1.dp,
      if (isUpcomingSoon) GoldPrimary.copy(alpha = 0.6f) else com.example.ui.theme.SakeenCardBorder
    )
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .background(
            if (isUpcomingSoon) GoldPrimary.copy(alpha = 0.2f) else Color(0x22FFFFFF),
            CircleShape
          ),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = if (isUpcomingSoon) Icons.Default.Star else Icons.Default.Event,
          contentDescription = null,
          tint = if (isUpcomingSoon) GoldLight else EmeraldLight,
          modifier = Modifier.size(22.dp)
        )
      }

      Spacer(modifier = Modifier.width(14.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = event.name,
            color = com.example.ui.theme.TextWhite,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
          )
          Text(
            text = event.arabicName,
            color = GoldLight,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
          )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text = "${event.hijriDay} ${event.hijriMonthName}",
          color = if (isUpcomingSoon) EmeraldLight else com.example.ui.theme.TextMuted,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
          text = event.description,
          color = com.example.ui.theme.TextMuted,
          fontSize = 11.sp,
          lineHeight = 15.sp
        )
      }
    }
  }
}
