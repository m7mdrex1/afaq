package com.example.ui.components

import com.example.R

import androidx.compose.ui.res.stringResource

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.update.AppUpdater
import com.example.ui.theme.SakeenBlue
import com.example.ui.theme.SakeenEmerald
import com.example.ui.theme.SakeenGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import kotlinx.coroutines.launch

/** App version + "Check for updates" (direct APK build only; hidden in the Play build). */
@Composable
fun UpdateCard(isArabic: Boolean, modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val state by AppUpdater.state.collectAsState()

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = com.example.ui.theme.SakeenCardBg),
    border = BorderStroke(1.dp, SakeenBlue.copy(alpha = 0.3f)),
    modifier = modifier.fillMaxWidth()
  ) {
    Column(Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.update_app_version), color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(
          BuildConfig.VERSION_NAME,
          color = SakeenBlue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
        )
      }
      if (!AppUpdater.SUPPORTED) return@Column // Play build: updates come from Google Play

      // Returning from the "install unknown apps" screen → continue by itself.
      androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        scope.launch { AppUpdater.resumeAfterPermission(context) }
        onPauseOrDispose { }
      }

      // System confirmation needed → open it from the foreground UI (reliable on all Android versions)
      androidx.compose.runtime.LaunchedEffect(state) {
        val s = state
        if (s is AppUpdater.State.NeedsConfirmation) {
          try { context.startActivity(s.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); AppUpdater.confirmationShown() } catch (_: Exception) {}
        }
      }

      Spacer(Modifier.height(10.dp))
      AnimatedContent(targetState = state, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "updateState") { s ->
        Column {
          when (s) {
            AppUpdater.State.Idle -> {}
            AppUpdater.State.Checking ->
              StatusLine(stringResource(R.string.update_checking_for_updates), TextMuted)
            is AppUpdater.State.UpToDate ->
              StatusLine(stringResource(R.string.update_you_re_up_to_date), SakeenEmerald)
            is AppUpdater.State.Available -> {
              Text(
                stringResource(R.string.update_new_available, s.release.versionName),
                color = SakeenBlue, fontSize = 14.sp, fontWeight = FontWeight.Bold
              )
              if (s.release.notes.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(s.release.notes.trim(), color = TextMuted, fontSize = 12.sp, lineHeight = 17.sp)
              }
            }
            is AppUpdater.State.NeedsInstallPermission ->
              StatusLine(
                stringResource(R.string.update_first_time_only_allow_afaq),
                SakeenGold
              )
            is AppUpdater.State.Downloading -> {
              val pct = if (s.progress >= 0f) " ${(s.progress * 100).toInt()}%" else ""
              StatusLine(stringResource(R.string.update_downloading) + pct, SakeenBlue)
              Spacer(Modifier.height(8.dp))
              if (s.progress >= 0f) {
                LinearProgressIndicator(progress = { s.progress }, color = SakeenBlue, trackColor = com.example.ui.theme.SurfaceChip, modifier = Modifier.fillMaxWidth())
              } else {
                LinearProgressIndicator(color = SakeenBlue, trackColor = com.example.ui.theme.SurfaceChip, modifier = Modifier.fillMaxWidth())
              }
            }
            AppUpdater.State.Installing ->
              StatusLine(stringResource(R.string.update_installing_the_app_will_close), SakeenBlue)
            is AppUpdater.State.NeedsConfirmation ->
              StatusLine(stringResource(R.string.update_tap_install_in_the_system), SakeenBlue)
            is AppUpdater.State.Installed ->
              StatusLine(stringResource(R.string.update_updated_to), SakeenEmerald)
            is AppUpdater.State.Error -> StatusLine(
              when (s.message) {
                "not_configured" -> stringResource(R.string.update_update_source_not_configured_yet)
                "no_release" -> stringResource(R.string.update_no_published_updates_yet)
                "install_failed" -> stringResource(R.string.update_install_didn_t_finish_tap)
                "checksum" -> stringResource(R.string.update_update_file_corrupted_try_again)
                else -> stringResource(R.string.update_couldn_t_connect_check_the)
              },
              SakeenGold
            )
          }
        }
      }

      Spacer(Modifier.height(12.dp))
      val st = state
      val busy = st is AppUpdater.State.Checking || st is AppUpdater.State.Downloading || st is AppUpdater.State.Installing
      val (label, action) = when (st) {
        is AppUpdater.State.Available ->
          (stringResource(R.string.update_download_install)) to { scope.launch { AppUpdater.downloadAndInstall(context, st.release) }; Unit }
        is AppUpdater.State.NeedsInstallPermission ->
          (stringResource(R.string.update_allow_installing)) to {
            try { context.startActivity(AppUpdater.installPermissionIntent(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
            Unit
          }
        is AppUpdater.State.NeedsConfirmation ->
          (stringResource(R.string.update_confirm_install)) to {
            try { context.startActivity(st.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); AppUpdater.confirmationShown() } catch (_: Exception) {}
            Unit
          }
        is AppUpdater.State.Error ->
          if (st.message == "install_failed")
            (stringResource(R.string.update_install_now)) to { if (!AppUpdater.retryInstall(context)) scope.launch { AppUpdater.check(context) }; Unit }
          else (stringResource(R.string.update_check_for_updates)) to { scope.launch { AppUpdater.check(context) }; Unit }
        else ->
          (stringResource(R.string.update_check_for_updates)) to { scope.launch { AppUpdater.check(context) }; Unit }
      }
      Button(
        onClick = action,
        enabled = !busy,
        colors = ButtonDefaults.buttonColors(
          containerColor = if (st is AppUpdater.State.Available) SakeenEmerald else SakeenBlue
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(label, color = Color.White, fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
private fun StatusLine(text: String, color: Color) {
  Text(text, color = color, fontSize = 12.sp, lineHeight = 17.sp)
}
