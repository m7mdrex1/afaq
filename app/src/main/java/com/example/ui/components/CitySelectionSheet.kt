package com.example.ui.components

import com.example.R

import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationSearching
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserLocation
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldMedium
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MidnightDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitySelectionSheet(
  currentLocation: UserLocation,
  isGpsLoading: Boolean,
  onSelectCity: (UserLocation) -> Unit,
  onRequestGps: () -> Unit,
  onDismiss: () -> Unit
) {
  val isArabic = com.example.data.SettingsStore.isArabic(androidx.compose.ui.platform.LocalContext.current)
  var searchQuery by remember { mutableStateOf("") }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  val filteredCities = remember(searchQuery) {
    if (searchQuery.isBlank()) {
      UserLocation.PRESET_CITIES
    } else {
      UserLocation.PRESET_CITIES.filter {
        it.matchesQuery(searchQuery)
      }
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = com.example.ui.theme.SakeenCardBg,
    contentColor = com.example.ui.theme.TextWhite
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 32.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = stringResource(R.string.city_select_location),
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold,
          color = com.example.ui.theme.TextWhite
        )
        IconButton(onClick = onDismiss) {
          Icon(Icons.Default.Close, contentDescription = stringResource(R.string.city_close), tint = com.example.ui.theme.IconMuted)
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Use GPS Button
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .clickable(enabled = !isGpsLoading, onClick = onRequestGps)
          .testTag("use_gps_button"),
        shape = RoundedCornerShape(14.dp),
        color = MidnightCard,
        border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldMedium.copy(alpha = 0.5f))
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .background(EmeraldMedium.copy(alpha = 0.2f), CircleShape),
            contentAlignment = Alignment.Center
          ) {
            if (isGpsLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = EmeraldLight,
                strokeWidth = 2.dp
              )
            } else {
              Icon(
                imageVector = Icons.Default.MyLocation,
                contentDescription = null,
                tint = EmeraldLight,
                modifier = Modifier.size(20.dp)
              )
            }
          }
          Spacer(modifier = Modifier.width(14.dp))
          Column {
            Text(
              text = if (isGpsLoading) stringResource(R.string.city_detecting_gps) else stringResource(R.string.city_use_gps),
              fontWeight = FontWeight.SemiBold,
              fontSize = 15.sp,
              color = com.example.ui.theme.TextWhite
            )
            Text(
              text = stringResource(R.string.city_use_gps_desc),
              fontSize = 12.sp,
              color = com.example.ui.theme.TextMuted
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Search field
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.city_search_hint), color = com.example.ui.theme.TextMuted) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = GoldLight) },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("city_search_input"),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MidnightCard,
          unfocusedContainerColor = MidnightCard,
          focusedBorderColor = EmeraldMedium,
          unfocusedBorderColor = com.example.ui.theme.SakeenCardBorder,
          focusedTextColor = com.example.ui.theme.TextWhite,
          unfocusedTextColor = com.example.ui.theme.TextWhite
        ),
        singleLine = true
      )

      Spacer(modifier = Modifier.height(14.dp))

      Text(
        text = stringResource(R.string.city_major_cities),
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = GoldLight,
        modifier = Modifier.padding(vertical = 4.dp)
      )

      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .height(300.dp)
      ) {
        items(filteredCities) { city ->
          val isSelected = city.cityName == currentLocation.cityName && city.countryName == currentLocation.countryName
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onSelectCity(city) }
              .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = city.localizedCityName(isArabic),
                fontSize = 16.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) EmeraldLight else com.example.ui.theme.TextWhite
              )
              Text(
                text = city.localizedCountryName(isArabic),
                fontSize = 12.sp,
                color = com.example.ui.theme.TextMuted
              )
            }
            if (isSelected) {
              Icon(
                imageVector = Icons.Default.Check,
                contentDescription = stringResource(R.string.city_selected),
                tint = EmeraldLight,
                modifier = Modifier.size(20.dp)
              )
            }
          }
          HorizontalDivider(color = com.example.ui.theme.SakeenCardBorder, thickness = 0.5.dp)
        }
      }
    }
  }
}
