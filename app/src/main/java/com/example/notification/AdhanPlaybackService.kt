package com.example.notification

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.SettingsStore
import com.example.data.WomenMode
import com.example.data.model.CalculationSettings
import com.example.data.model.PrayerAlert

/**
 * Plays the Adhan audio while the app UI is closed.
 *
 * Lifecycle: started by [PrayerAlarmReceiver] at prayer time → immediately goes foreground
 * (mediaPlayback) with the prayer notification → plays once → stops itself and leaves the
 * prayer notification in the shade. It never runs outside Adhan playback (hard cap 7 min).
 */
class AdhanPlaybackService : Service() {

  companion object {
    /** In silent or vibrate mode, only the selected prayers may sound. */
    internal fun shouldPlay(context: Context, intent: Intent, settings: CalculationSettings = SettingsStore.loadSettings(context)): Boolean {
      if (WomenMode.isActive(context)) return false
      val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return true
      if (am.ringerMode == AudioManager.RINGER_MODE_NORMAL) return true
      val type = PrayerNotifications.prayerType(intent) ?: return false
      val dateKey = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_DATE_KEY)
      val prayer = PrayerAlert.forPrayer(type, PrayerNotifications.isFridayDhuhr(type, dateKey)) ?: return false
      return prayer in settings.adhanInSilentMode
    }

    const val ACTION_PLAY = "com.example.action.ADHAN_PLAY"
    const val ACTION_STOP = "com.example.action.ADHAN_STOP"
    const val EXTRA_SOUND_URI = "extra_sound_uri"
    private const val MAX_PLAY_MS = 7 * 60 * 1000L

    /** Returns false when Android refuses a background FGS start — caller then uses channel sound. */
    fun start(context: Context, prayerIntent: Intent, soundUri: String?): Boolean {
      if (com.example.data.WomenMode.isActive(context)) return false
      return try {
      val i = Intent(context, AdhanPlaybackService::class.java).apply {
        action = ACTION_PLAY
        putExtras(prayerIntent)
        putExtra(EXTRA_SOUND_URI, soundUri)
      }
      ContextCompat.startForegroundService(context, i)
      true
    } catch (_: Exception) {
      // ForegroundServiceStartNotAllowedException (Android 12+) or SecurityException
      false
    }
    }

    fun stopIntent(context: Context): PendingIntent = PendingIntent.getService(
      context, 7001,
      Intent(context, AdhanPlaybackService::class.java).setAction(ACTION_STOP),
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
  }

  private var player: MediaPlayer? = null
  private var focusRequest: AudioFocusRequest? = null
  private val handler = Handler(Looper.getMainLooper())
  private var notification: Notification? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP) {
      finish()
      return START_NOT_STICKY
    }
    // Must call startForeground promptly after startForegroundService.
    val alarmIntent = intent ?: Intent()
    val n = PrayerNotifications.buildAdhanNotification(
      this, alarmIntent, PrayerNotifications.CHANNEL_ADHAN_PLAYBACK, withStopAction = true
    )
    notification = n
    try {
      ServiceCompat.startForeground(
        this, PrayerNotifications.ADHAN_NOTIFICATION_ID, n,
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
      )
    } catch (_: Exception) {
      // Could not go foreground: show the notification with channel sound instead.
      PrayerNotifications.postFallback(this, alarmIntent)
      stopSelf()
      return START_NOT_STICKY
    }

    handler.removeCallbacksAndMessages(null) // a re-delivered start must not inherit the old 7-min cap
    stopPlayer()
    if (com.example.data.WomenMode.isActive(this)) {
      notification = null
      finish()
      return START_NOT_STICKY
    }
    // The phone may have entered silent mode after the receiver decided to start the service.
    if (!shouldPlay(this, alarmIntent)) {
      finish()
      return START_NOT_STICKY
    }
    val uriString = intent?.getStringExtra(EXTRA_SOUND_URI)
    if (!play(uriString)) {
      finish()
      return START_NOT_STICKY
    }
    handler.postDelayed({ finish() }, MAX_PLAY_MS)
    return START_NOT_STICKY
  }

  private fun play(uriString: String?): Boolean {
    val attrs = AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_ALARM)
      .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
      .build()
    val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(attrs).build().also { am.requestAudioFocus(it) }
    }
    val mp = MediaPlayer()
    return try {
      mp.setAudioAttributes(attrs)
      mp.setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
      val custom = uriString?.takeIf { it.isNotBlank() }
      if (custom != null) {
        try {
          mp.setDataSource(this, Uri.parse(custom))
        } catch (_: Exception) {
          mp.reset(); mp.setAudioAttributes(attrs)
          mp.setDataSource(this, rawAdhanUri(this)) // custom file gone → official Adhan
        }
      } else {
        mp.setDataSource(this, rawAdhanUri(this))
      }
      mp.setOnCompletionListener { finish() }
      mp.setOnErrorListener { _, _, _ -> finish(); true }
      mp.prepare()
      mp.start()
      player = mp
      true
    } catch (_: Exception) {
      mp.release()
      false
    }
  }

  private fun finish() {
    handler.removeCallbacksAndMessages(null)
    stopPlayer()
    // Keep the prayer notification visible, but without the Stop button and not ongoing.
    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    notification?.let {
      try {
        val quiet = PrayerNotifications.withoutStop(this, it)
        NotificationManagerCompat.from(this).notify(PrayerNotifications.ADHAN_NOTIFICATION_ID, quiet)
      } catch (_: SecurityException) { }
    }
    notification = null
    stopSelf()
  }

  private fun stopPlayer() {
    try { player?.stop() } catch (_: Exception) { }
    player?.release()
    player = null
    val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) focusRequest?.let { am.abandonAudioFocusRequest(it) }
    focusRequest = null
  }

  override fun onDestroy() {
    handler.removeCallbacksAndMessages(null)
    stopPlayer()
    super.onDestroy()
  }
}

fun rawAdhanUri(context: Context): Uri =
  Uri.parse("android.resource://${context.packageName}/${R.raw.adhan_official}")
