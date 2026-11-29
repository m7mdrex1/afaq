package com.example.notification

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import com.example.R

object TakbirAudioPlayer {
  private var mediaPlayer: MediaPlayer? = null

  fun playSound(context: Context, customUriString: String? = null, onCompletion: (() -> Unit)? = null) {
    stopTakbir()
    try {
      val mp = if (!customUriString.isNullOrBlank()) {
        MediaPlayer().apply {
          setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_ALARM)
              .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
              .build()
          )
          setDataSource(context, Uri.parse(customUriString))
          prepare()
        }
      } else {
        MediaPlayer.create(context, R.raw.adhan_official).apply {
          setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_ALARM)
              .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
              .build()
          )
        }
      }

      mediaPlayer = mp?.apply {
        isLooping = false
        setOnCompletionListener {
          stopTakbir()
          onCompletion?.invoke()
        }
        start()
      }
    } catch (_: Exception) {
      stopTakbir()
    }
  }

  fun playTakbir(context: Context, onCompletion: (() -> Unit)? = null) {
    playSound(context, null, onCompletion)
  }

  fun stopTakbir() {
    try {
      mediaPlayer?.stop()
      mediaPlayer?.release()
    } catch (_: Exception) {
    } finally {
      mediaPlayer = null
    }
  }

  fun isPlaying(): Boolean = mediaPlayer?.isPlaying == true
}
