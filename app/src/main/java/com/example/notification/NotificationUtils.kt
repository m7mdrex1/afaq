package com.example.notification

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat

object NotificationUtils {
  /**
   * Renders any VectorDrawable or XML drawable into a crisp Bitmap suitable for Android Notifications.
   */
  fun getVectorBitmap(context: Context, @DrawableRes drawableId: Int, sizeDp: Int = 64): Bitmap? {
    return try {
      val drawable = ContextCompat.getDrawable(context, drawableId) ?: return null
      val density = context.resources.displayMetrics.density
      val px = (sizeDp * density).toInt().coerceAtLeast(1)
      val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bitmap)
      drawable.setBounds(0, 0, px, px)
      drawable.draw(canvas)
      bitmap
    } catch (_: Exception) {
      null
    }
  }
}
