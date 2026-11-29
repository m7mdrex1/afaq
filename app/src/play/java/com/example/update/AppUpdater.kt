package com.example.update

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Google Play build: apps from Play must be updated by Play only (Device and Network Abuse
 * policy), so the self-updater is absent. Same API as the "direct" flavor so the UI compiles;
 * the UI hides the button when [SUPPORTED] is false.
 */
object AppUpdater {
  const val SUPPORTED = false

  sealed interface State {
    data object Idle : State
    data object Checking : State
    data class UpToDate(val version: Int) : State
    data class Available(val release: Release) : State
    data class Downloading(val version: Int, val progress: Float) : State
    data object Installing : State
    data class NeedsInstallPermission(val release: Release) : State
    data class Error(val message: String) : State
    data class Installed(val version: Int) : State
    /** Android asks the user to confirm the install: the UI (foreground) launches [intent]. */
    data class NeedsConfirmation(val intent: Intent, val version: Int) : State
  }

  data class Release(val versionCode: Int, val versionName: String, val apkUrl: String, val sha256: String?, val notes: String)

  private val _state = MutableStateFlow<State>(State.Idle)
  val state: StateFlow<State> = _state

  val isConfigured: Boolean get() = false
  suspend fun check(context: Context) {}
  suspend fun downloadAndInstall(context: Context, release: Release) {}
  suspend fun resumeAfterPermission(context: Context) {}
  fun installPermissionIntent(context: Context): Intent = Intent()
  fun confirmationShown() {}
  fun retryInstall(context: Context): Boolean = false
}
