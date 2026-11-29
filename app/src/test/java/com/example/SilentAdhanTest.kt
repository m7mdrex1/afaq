package com.example

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import com.example.data.SettingsStore
import com.example.data.model.AdhanSound
import com.example.data.model.CalculationSettings
import com.example.data.model.PrayerAlert
import com.example.data.model.PrayerType
import com.example.data.model.UserLocation
import com.example.notification.AdhanPlaybackService
import com.example.notification.PrayerAlarmReceiver
import com.example.notification.PrayerAlarmScheduler
import com.example.notification.PrayerNotifications
import com.example.notification.PrayerPlanner
import com.example.notification.rawAdhanUri
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowMediaPlayer
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SilentAdhanTest {
  private val app: Application = ApplicationProvider.getApplicationContext()
  private val audio get() = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
  private val notifications get() = app.getSystemService(NotificationManager::class.java)
  private val prefs get() = app.getSharedPreferences("nur_prayer_settings", Context.MODE_PRIVATE)

  @Before fun freshInstall() {
    prefs.edit().clear().commit()
    audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
    shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
  }

  @Test fun `fresh install is quiet in silent and vibrate modes but plays in normal mode`() {
    assertTrue(CalculationSettings().adhanInSilentMode.isEmpty())
    assertTrue(SettingsStore.loadSettings(app).adhanInSilentMode.isEmpty())
    for (mode in listOf(AudioManager.RINGER_MODE_SILENT, AudioManager.RINGER_MODE_VIBRATE)) {
      audio.ringerMode = mode
      assertFalse(AdhanPlaybackService.shouldPlay(app, alarm(PrayerType.DHUHR)))
    }
    audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
    assertTrue(AdhanPlaybackService.shouldPlay(app, alarm(PrayerType.DHUHR)))
  }

  @Test fun `older settings without a silent mode preference also default to off`() {
    prefs.edit().putString("s_method", CalculationSettings().method.name).commit()
    assertTrue(SettingsStore.loadSettings(app).adhanInSilentMode.isEmpty())
    audio.ringerMode = AudioManager.RINGER_MODE_SILENT
    assertFalse(AdhanPlaybackService.shouldPlay(app, alarm(PrayerType.DHUHR)))
  }

  @Test fun `legacy on applies to every prayer and an explicitly empty selection stays off`() {
    prefs.edit().putString("s_method", CalculationSettings().method.name).putBoolean("s_adhan_silent", true).commit()
    val migrated = SettingsStore.loadSettings(app)
    assertEquals(PrayerAlert.entries.toSet(), migrated.adhanInSilentMode)
    SettingsStore.saveSettings(app, migrated.copy(adhanInSilentMode = emptySet()))
    assertTrue(SettingsStore.loadSettings(app).adhanInSilentMode.isEmpty())
  }

  @Test fun `each prayer including Friday can independently allow sound while muted`() {
    val allowed = PrayerAlert.entries.toSet() - PrayerAlert.DHUHR
    SettingsStore.saveSettings(app, CalculationSettings(adhanInSilentMode = allowed))
    assertEquals(allowed, SettingsStore.loadSettings(app).adhanInSilentMode)
    for (mode in listOf(AudioManager.RINGER_MODE_SILENT, AudioManager.RINGER_MODE_VIBRATE)) {
      audio.ringerMode = mode
      for (prayer in PrayerAlert.entries) {
        val date = if (prayer == PrayerAlert.FRIDAY) "2026-10-23" else "2026-10-22"
        assertEquals(prayer.name, prayer in allowed, AdhanPlaybackService.shouldPlay(app, alarm(prayer.prayerType, date)))
      }
    }
    assertFalse(AdhanPlaybackService.shouldPlay(app, Intent()))
    audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
    assertTrue(AdhanPlaybackService.shouldPlay(app, alarm(PrayerType.DHUHR)))
  }

  @Test fun `muted fallback is quiet for every sound choice and preserves custom channels`() {
    val uri = "content://afaq.test/adhan"
    val customChannel = PrayerNotifications.ensureSoundChannel(app, AdhanSound.CUSTOM, uri)
    for (mode in listOf(AudioManager.RINGER_MODE_SILENT, AudioManager.RINGER_MODE_VIBRATE)) {
      audio.ringerMode = mode
      for (sound in AdhanSound.entries) {
        SettingsStore.saveSettings(app, CalculationSettings(adhanSound = sound, customAdhanUri = uri))
        PrayerNotifications.postFallback(app, alarm(PrayerType.DHUHR))
        val notification = shadowOf(notifications).getNotification(PrayerNotifications.ADHAN_NOTIFICATION_ID)
        assertNotNull(notification)
        assertEquals(PrayerNotifications.CHANNEL_ADHAN_PLAYBACK, notification.channelId)
        assertNull(notifications.getNotificationChannel(notification.channelId).sound)
        assertNull(notification.sound)
        assertNull(notification.vibrate)
        assertEquals(sound, SettingsStore.loadSettings(app).adhanSound)
        assertNotNull(notifications.getNotificationChannel(customChannel))
      }
    }
  }

  @Test fun `normal mode fallback keeps the selected adhan sound`() {
    PrayerNotifications.postFallback(app, alarm(PrayerType.DHUHR))
    val notification = shadowOf(notifications).getNotification(PrayerNotifications.ADHAN_NOTIFICATION_ID)
    assertEquals("adhan_official_v3", notification.channelId)
    assertEquals(rawAdhanUri(app), notifications.getNotificationChannel(notification.channelId).sound)
  }

  @Test fun `explicit opt in also permits audible fallback while muted`() {
    SettingsStore.saveSettings(app, CalculationSettings(adhanInSilentMode = setOf(PrayerAlert.FAJR)))
    audio.ringerMode = AudioManager.RINGER_MODE_SILENT
    PrayerNotifications.postFallback(app, alarm(PrayerType.FAJR))
    val notification = shadowOf(notifications).getNotification(PrayerNotifications.ADHAN_NOTIFICATION_ID)
    assertEquals("adhan_official_v3", notification.channelId)
    assertEquals(rawAdhanUri(app), notifications.getNotificationChannel(notification.channelId).sound)
    PrayerNotifications.postFallback(app, alarm(PrayerType.DHUHR))
    assertEquals(PrayerNotifications.CHANNEL_ADHAN_PLAYBACK,
      shadowOf(notifications).getNotification(PrayerNotifications.ADHAN_NOTIFICATION_ID).channelId)
  }

  @Test fun `receiver applies the prayer selection to both scheduled Adhan and Iqama`() {
    val location = UserLocation.DEFAULT
    val settings = CalculationSettings(iqamaEnabled = true, adhanInSilentMode = setOf(PrayerAlert.MAGHRIB))
    SettingsStore.saveSettings(app, settings)
    val day = Calendar.getInstance(PrayerPlanner.zone(location)).apply { clear(); set(2026, Calendar.OCTOBER, 22, 12, 0, 0) }
    val prayers = PrayerPlanner.occurrences(location, settings, day.timeInMillis, 0, 0)
    val receiver = PrayerAlarmReceiver()
    audio.ringerMode = AudioManager.RINGER_MODE_SILENT

    for (choice in listOf(PrayerAlert.DHUHR, PrayerAlert.MAGHRIB)) {
      val prayer = prayers.single { it.type == choice.prayerType }
      for (isIqama in listOf(false, true)) {
        val action = if (isIqama) PrayerAlarmScheduler.ACTION_IQAMA else PrayerAlarmScheduler.ACTION_ADHAN
        val target = prayer.timeMillis + if (isIqama) settings.iqamaDelay(choice) * 60_000L else 0L
        val intent = alarm(prayer.type, prayer.dateKey).setAction(action)
          .putExtra(PrayerAlarmScheduler.EXTRA_TARGET_MILLIS, target)
        receiver.handle(app, intent, target)
        val started = shadowOf(app).nextStartedService
        if (choice == PrayerAlert.MAGHRIB) {
          assertEquals(AdhanPlaybackService.ACTION_PLAY, started?.action)
          assertEquals(isIqama, started?.getBooleanExtra(PrayerAlarmScheduler.EXTRA_IS_IQAMA, false))
        } else {
          assertNull(started)
          assertEquals(PrayerNotifications.CHANNEL_ADHAN_PLAYBACK,
            shadowOf(notifications).getNotification(PrayerNotifications.ADHAN_NOTIFICATION_ID).channelId)
        }
      }
    }
  }

  @Test fun `service rechecks silent mode before opening the audio file`() {
    var openedAudioFiles = 0
    ShadowMediaPlayer.setMediaInfoProvider {
      openedAudioFiles++
      ShadowMediaPlayer.MediaInfo(180_000, 0)
    }
    SettingsStore.saveSettings(app, CalculationSettings(adhanInSilentMode = setOf(PrayerAlert.FAJR)))
    audio.ringerMode = AudioManager.RINGER_MODE_SILENT
    val controller = Robolectric.buildService(AdhanPlaybackService::class.java,
      alarm(PrayerType.DHUHR).setClass(app, AdhanPlaybackService::class.java).setAction(AdhanPlaybackService.ACTION_PLAY)).create()
    controller.startCommand(0, 1)
    assertTrue(shadowOf(controller.get()).isStoppedBySelf)
    assertEquals(0, openedAudioFiles)
    controller.destroy()
  }

  private fun alarm(type: PrayerType, date: String = "2026-10-22") = Intent()
    .putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TYPE, type.name)
    .putExtra(PrayerAlarmScheduler.EXTRA_DATE_KEY, date)
}
