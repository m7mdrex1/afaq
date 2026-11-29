package com.example.donate

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PrayerTracking
import com.example.ui.theme.SakeenCardBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

private val Heart = Color(0xFFE11D48)

private fun Context.findActivity(): Activity? {
  var c: Context? = this
  while (c is ContextWrapper) { if (c is Activity) return c; c = c.baseContext }
  return null
}

/** Settings → About: "Support Afaq ❤" (Play build only; nothing at all in the direct build). */
@Composable
fun SupportAfaqCard(modifier: Modifier = Modifier) {
  if (!Donations.isAvailable) return
  val context = LocalContext.current
  var open by remember { mutableStateOf(false) }
  var supporter by remember { mutableStateOf(DonationPrefs.isSupporter(context)) }
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = SakeenCardBg),
    border = BorderStroke(1.dp, Heart.copy(alpha = 0.35f)),
    modifier = modifier.fillMaxWidth().testTag("support_afaq")
  ) {
    Column(Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Favorite, null, tint = Heart, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.donate_title), color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        if (supporter) Text(stringResource(R.string.donate_supporter_badge), color = Heart, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
      }
      Spacer(Modifier.height(6.dp))
      Text(stringResource(R.string.donate_about_text), color = TextMuted, fontSize = 13.sp, lineHeight = 19.sp)
      Spacer(Modifier.height(12.dp))
      Button(
        onClick = { open = true },
        colors = ButtonDefaults.buttonColors(containerColor = Heart),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
      ) { Text(stringResource(R.string.donate_button), color = Color.White) }
    }
  }
  if (open) DonationDialog(onClose = { open = false; supporter = DonationPrefs.isSupporter(context) })
}

/** Amount picker + purchase result (pending / thank-you / error). */
@Composable
fun DonationDialog(onClose: () -> Unit) {
  if (!Donations.isAvailable) return
  val context = LocalContext.current
  val state by Donations.state.collectAsState()
  LaunchedEffect(Unit) { Donations.connect(context) }
  val close = { Donations.clearResult(); onClose() }
  when (val s = state) {
    DonationState.ThankYou -> AlertDialog(
      onDismissRequest = close,
      icon = { Icon(Icons.Default.Favorite, null, tint = Heart) },
      title = { Text(stringResource(R.string.donate_thanks_title), textAlign = TextAlign.Center) },
      text = { Text(stringResource(R.string.donate_thanks_text), textAlign = TextAlign.Center) },
      confirmButton = { TextButton(onClick = close) { Text(stringResource(R.string.donate_close)) } }
    )
    else -> AlertDialog(
      onDismissRequest = close,
      icon = { Icon(Icons.Default.Favorite, null, tint = Heart) },
      title = { Text(stringResource(R.string.donate_title)) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          when (s) {
            DonationState.Idle, DonationState.Loading ->
              Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { CircularProgressIndicator(Modifier.size(28.dp)) }
            is DonationState.Ready -> {
              Text(stringResource(R.string.donate_pick), fontSize = 13.sp)
              s.options.forEach { o ->
                OutlinedButton(
                  onClick = { context.findActivity()?.let { Donations.purchase(it, o.productId) } },
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth().testTag("donate_${o.productId}")
                ) { Text(o.formattedPrice, fontWeight = FontWeight.Bold) }
              }
              Text(stringResource(R.string.donate_note), fontSize = 11.sp, color = TextMuted)
            }
            DonationState.Pending -> Text(stringResource(R.string.donate_pending))
            DonationState.Unavailable -> Text(stringResource(R.string.donate_unavailable))
            is DonationState.Error -> Text(stringResource(R.string.donate_error, s.code))
            DonationState.ThankYou -> {}
          }
        }
      },
      confirmButton = { TextButton(onClick = close) { Text(stringResource(R.string.donate_close)) } }
    )
  }
}

/**
 * The single, dismissible prayer-screen nudge: shown at most once ever, only after
 * ≥ 21 distinct days of use and ≥ 30 marked prayers. "Later" or "Support" hides it forever.
 */
@Composable
fun SupportNudgeCard(modifier: Modifier = Modifier) {
  if (!Donations.isAvailable) return
  val context = LocalContext.current
  var visible by remember { mutableStateOf(false) }
  var open by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    DonationPrefs.recordUse(context)
    if (DonationPrefs.nudgeDismissed(context) || DonationPrefs.isSupporter(context)) return@LaunchedEffect
    val marked = try { PrayerTracking.totalMarked(context) } catch (_: Exception) { 0 }
    visible = DonationRules.nudgeEligible(true, DonationPrefs.distinctDays(context), marked,
      DonationPrefs.nudgeDismissed(context), DonationPrefs.isSupporter(context))
  }
  if (visible) Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = SakeenCardBg),
    border = BorderStroke(1.dp, Heart.copy(alpha = 0.3f)),
    modifier = modifier.fillMaxWidth().padding(vertical = 6.dp).testTag("support_nudge")
  ) {
    Column(Modifier.padding(14.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Favorite, null, tint = Heart, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.donate_title), color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
      }
      Spacer(Modifier.height(4.dp))
      Text(stringResource(R.string.donate_nudge_text), color = TextMuted, fontSize = 12.sp, lineHeight = 18.sp)
      Spacer(Modifier.height(8.dp))
      Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
        TextButton(onClick = { DonationPrefs.dismissNudge(context); visible = false }) {
          Text(stringResource(R.string.donate_later), color = TextMuted)
        }
        Spacer(Modifier.width(4.dp))
        Button(
          onClick = { DonationPrefs.dismissNudge(context); visible = false; open = true },
          colors = ButtonDefaults.buttonColors(containerColor = Heart), shape = RoundedCornerShape(12.dp)
        ) { Text(stringResource(R.string.donate_support_short), color = Color.White) }
      }
    }
  }
  if (open) DonationDialog(onClose = { open = false })
}
