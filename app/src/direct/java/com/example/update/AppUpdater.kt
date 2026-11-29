package com.example.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * In-app updater for the directly shared APK ("direct" flavor).
 *
 * Release channel: GitHub Releases of [BuildConfig.UPDATE_REPO]. Each release carries
 *   - Afaq-vN.apk
 *   - update.json: {"versionCode":N,"versionName":"N","apkUrl":"…","sha256":"…","notes":"…"}
 * The stable URL …/releases/latest/download/update.json always points at the newest release.
 *
 * Install: PackageInstaller session with USER_ACTION_NOT_REQUIRED. Android lets an app update
 * itself silently when it is the "installer of record" (Android 12+). The very first update
 * (app originally installed from a file manager) still shows one system confirmation, and the
 * user must allow "Install unknown apps" for Afaq once. Android verifies the signature: an APK
 * signed with a different key is refused.
 */
object AppUpdater {

  const val SUPPORTED = true

  sealed interface State {
    data object Idle : State
    data object Checking : State
    data class UpToDate(val version: Int) : State
    /** A newer version exists — waiting for the user to tap "Download & install". */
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
  val state: StateFlow<State> = _state.asStateFlow()

  val isConfigured: Boolean get() = BuildConfig.UPDATE_REPO.isNotBlank()

  private fun manifestUrl() = "https://github.com/${BuildConfig.UPDATE_REPO}/releases/latest/download/update.json"

  internal fun setState(s: State) { _state.value = s }

  private fun busy() = _state.value.let {
    it is State.Checking || it is State.Downloading || it is State.Installing
  }

  /** Step 1: only CHECK. Shows "version N available" — nothing is downloaded yet. */
  suspend fun check(context: Context) {
    if (!isConfigured) { _state.value = State.Error("not_configured"); return }
    if (busy()) return
    _state.value = State.Checking
    try {
      val release = withContext(Dispatchers.IO) { fetchRelease() }
      _state.value = if (release.versionCode > BuildConfig.VERSION_CODE) State.Available(release)
        else State.UpToDate(BuildConfig.VERSION_CODE)
    } catch (e: Exception) {
      _state.value = State.Error(e.message ?: e.javaClass.simpleName)
    }
  }

  /** Step 2 (user tapped "Download & install"): download with progress → verify → install. */
  suspend fun downloadAndInstall(context: Context, release: Release) {
    val app = context.applicationContext
    if (busy()) return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !app.packageManager.canRequestPackageInstalls()) {
      _state.value = State.NeedsInstallPermission(release); return
    }
    try {
      attempts = 0
      _state.value = State.Downloading(release.versionCode, 0f)
      val apk = withContext(Dispatchers.IO) { download(app, release) }
      _state.value = State.Installing
      withContext(Dispatchers.IO) { install(app, apk, release.versionCode) }
    } catch (e: Exception) {
      _state.value = State.Error(e.message ?: e.javaClass.simpleName)
    }
  }

  /** After returning from the "install unknown apps" screen: continue automatically if allowed. */
  suspend fun resumeAfterPermission(context: Context) {
    val s = _state.value
    if (s is State.NeedsInstallPermission &&
      (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls())) {
      _state.value = State.Available(s.release)
      downloadAndInstall(context, s.release)
    }
  }

  fun installPermissionIntent(context: Context): Intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
    } else Intent(Settings.ACTION_SECURITY_SETTINGS)

  // ---------------------------------------------------------------------------------------------

  private fun open(url: String): HttpURLConnection {
    var current = url
    repeat(6) { // follow GitHub → objects.githubusercontent.com redirects (incl. https→https hosts)
      val c = (URL(current).openConnection() as HttpURLConnection).apply {
        instanceFollowRedirects = false
        connectTimeout = 15_000
        readTimeout = 30_000
        setRequestProperty("User-Agent", "Afaq-Android/${BuildConfig.VERSION_CODE}")
        setRequestProperty("Accept", "*/*")
      }
      when (c.responseCode) {
        in 300..399 -> { current = c.getHeaderField("Location") ?: error("redirect"); c.disconnect() }
        in 200..299 -> return c
        404 -> { c.disconnect(); error("no_release") }
        else -> { val code = c.responseCode; c.disconnect(); error("http_$code") }
      }
    }
    error("too_many_redirects")
  }

  private fun fetchRelease(): Release {
    val c = open(manifestUrl())
    val json = c.inputStream.bufferedReader().use { it.readText() }
    c.disconnect()
    val o = JSONObject(json)
    return Release(
      versionCode = o.getInt("versionCode"),
      versionName = o.optString("versionName", o.getInt("versionCode").toString()),
      apkUrl = o.getString("apkUrl"),
      sha256 = o.optString("sha256").takeIf { it.isNotBlank() },
      notes = o.optString("notes", "")
    )
  }

  private fun download(context: Context, r: Release): File {
    val dir = File(context.cacheDir, "updates").apply { mkdirs() }
    dir.listFiles()?.forEach { it.delete() }
    val out = File(dir, "Afaq-v${r.versionCode}.apk")
    val c = open(r.apkUrl)
    val total = c.contentLengthLong.takeIf { it > 0 } ?: -1L
    val md = MessageDigest.getInstance("SHA-256")
    c.inputStream.use { input ->
      out.outputStream().use { output ->
        val buf = ByteArray(64 * 1024)
        var done = 0L
        var lastEmit = 0L
        while (true) {
          val n = input.read(buf)
          if (n < 0) break
          output.write(buf, 0, n); md.update(buf, 0, n)
          done += n
          if (done - lastEmit > 128 * 1024 || done == total) {
            lastEmit = done
            _state.value = State.Downloading(r.versionCode, if (total > 0) done.toFloat() / total else -1f)
          }
        }
      }
    }
    c.disconnect()
    val hash = md.digest().joinToString("") { "%02x".format(it) }
    if (r.sha256 != null && !hash.equals(r.sha256, ignoreCase = true)) {
      out.delete(); error("checksum")
    }
    return out
  }

  // Last verified APK — lets us re-open a fresh install session without downloading again
  // (e.g. Play Protect's "scan app" interrupted the first session → it comes back ABORTED).
  @Volatile private var lastApk: File? = null
  @Volatile private var lastVersion = 0
  @Volatile internal var attempts = 0

  /** The UI launched the system confirmation screen. */
  fun confirmationShown() { if (_state.value is State.NeedsConfirmation) _state.value = State.Installing }

  /** Re-commit the already downloaded APK in a new session. Returns false if nothing to retry. */
  fun retryInstall(context: Context): Boolean {
    val apk = lastApk?.takeIf { it.exists() } ?: return false
    _state.value = State.Installing
    Thread {
      try { install(context.applicationContext, apk, lastVersion) }
      catch (e: Exception) { _state.value = State.Error("install_failed") }
    }.start()
    return true
  }

  private fun install(context: Context, apk: File, versionCode: Int) {
    lastApk = apk; lastVersion = versionCode
    val installer = context.packageManager.packageInstaller
    val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
      setAppPackageName(context.packageName)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) setSize(apk.length())
    }
    val sessionId = installer.createSession(params)
    installer.openSession(sessionId).use { session ->
      session.openWrite("afaq.apk", 0, apk.length()).use { out ->
        apk.inputStream().use { it.copyTo(out) }
        session.fsync(out)
      }
      val intent = Intent(context, UpdateInstallReceiver::class.java)
        .setAction(UpdateInstallReceiver.ACTION)
        .putExtra(UpdateInstallReceiver.EXTRA_VERSION, versionCode)
      val flags = PendingIntent.FLAG_UPDATE_CURRENT or
        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
      val pi = PendingIntent.getBroadcast(context, sessionId, intent, flags)
      session.commit(pi.intentSender)
    }
  }
}
