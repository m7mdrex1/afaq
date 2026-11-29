package com.example.ui.components

import androidx.compose.ui.res.stringResource

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldMedium
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary

@Composable
fun JumaSalahCard(
  isFriday: Boolean,
  isJumaPrayed: Boolean,
  isArabic: Boolean,
  onLogJuma: (Boolean) -> Unit,
  onTestNotification: () -> Unit,
  modifier: Modifier = Modifier
) {
  val cardBorderColor by animateColorAsState(
    targetValue = if (isJumaPrayed) EmeraldLight else GoldPrimary,
    animationSpec = tween(500),
    label = "jumaBorderColor"
  )

  Card(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 18.dp)
      .testTag("juma_salah_card"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = Color(0xFF091E19)),
    border = androidx.compose.foundation.BorderStroke(1.2.dp, cardBorderColor.copy(alpha = 0.8f))
  ) {
    Column {
      // Header Banner with generated artwork
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(130.dp)
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_juma_banner),
          contentDescription = stringResource(R.string.a11y_juma_prayer),
          modifier = Modifier.fillMaxWidth().height(130.dp),
          contentScale = ContentScale.Crop
        )

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .background(
              Brush.verticalGradient(
                colors = listOf(
                  Color(0x66041712),
                  Color(0xD9051E17),
                  Color(0xFF091E19)
                )
              )
            )
        )

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp)
            .align(Alignment.BottomStart)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Mosque,
                contentDescription = null,
                tint = GoldLight,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.juma_holy_jum_a_prayer),
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
              )
            }

            Surface(
              shape = RoundedCornerShape(8.dp),
              color = if (isFriday) Color(0x3310B981) else Color(0x33E6B450),
              border = androidx.compose.foundation.BorderStroke(
                0.8.dp,
                if (isFriday) EmeraldLight.copy(alpha = 0.5f) else GoldLight.copy(alpha = 0.5f)
              )
            ) {
              Text(
                text = if (isFriday) (stringResource(R.string.juma_friday_today)) else (stringResource(R.string.juma_next_friday)),
                color = if (isFriday) EmeraldLight else GoldLight,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
              )
            }
          }
        }
      }

      // Card Content
      Column(modifier = Modifier.padding(16.dp)) {
        // Status Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = if (isJumaPrayed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
              contentDescription = null,
              tint = if (isJumaPrayed) EmeraldLight else Color.Gray,
              modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = if (isJumaPrayed) {
                  stringResource(R.string.juma_prayed_jum_a_al_hamdulillah)
                } else {
                  stringResource(R.string.juma_have_you_prayed_jum_a)
                },
                color = if (isJumaPrayed) EmeraldLight else Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = if (isJumaPrayed) {
                  stringResource(R.string.juma_logged_in_prayer_history)
                } else {
                  stringResource(R.string.juma_10_min_pre_adhan_interactive)
                },
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 11.sp
              )
            }
          }

          // Toggle / Log Button
          Button(
            onClick = { onLogJuma(!isJumaPrayed) },
            colors = ButtonDefaults.buttonColors(
              containerColor = if (isJumaPrayed) Color(0xFF13362C) else EmeraldMedium,
              contentColor = if (isJumaPrayed) EmeraldLight else Color.White
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("log_juma_button")
          ) {
            Text(
              text = if (isJumaPrayed) {
                stringResource(R.string.juma_prayed)
              } else {
                stringResource(R.string.juma_log_prayed)
              },
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }
    }
  }
}
