package com.example.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build

/** Result of the PackageInstaller session started by [AppUpdater]. */
class UpdateInstallReceiver : BroadcastReceiver() {
  companion object {
    const val ACTION = "com.example.update.INSTALL_STATUS"
    const val EXTRA_VERSION = "extra_version"
  }

  override fun onReceive(context: Context, intent: Intent) {
    val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
    val version = intent.getIntExtra(EXTRA_VERSION, 0)
    when (status) {
      PackageInstaller.STATUS_PENDING_USER_ACTION -> {
        // Android wants one confirmation. Hand it to the UI (foreground) — starting an activity
        // from this background receiver is blocked on Android 14+ and got lost after Play
        // Protect's scan dialog.
        val confirm = if (Build.VERSION.SDK_INT >= 33) {
          intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        } else {
          @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_INTENT)
        }
        if (confirm != null) AppUpdater.setState(AppUpdater.State.NeedsConfirmation(confirm, version))
        else AppUpdater.setState(AppUpdater.State.Error("install_failed"))
      }
      PackageInstaller.STATUS_SUCCESS -> AppUpdater.setState(AppUpdater.State.Installed(version))
      PackageInstaller.STATUS_FAILURE_ABORTED, PackageInstaller.STATUS_FAILURE, PackageInstaller.STATUS_FAILURE_BLOCKED -> {
        // Typical first time: Play Protect scan / install dialog interrupted the session.
        // Silently open a new session with the same verified file (max 2 retries).
        if (AppUpdater.attempts < 2) {
          AppUpdater.attempts++
          if (AppUpdater.retryInstall(context)) return
        }
        AppUpdater.setState(AppUpdater.State.Error("install_failed"))
      }
      else -> AppUpdater.setState(AppUpdater.State.Error("install_failed"))
    }
  }
}
