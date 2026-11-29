package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.RemoteViews
import androidx.test.core.app.ApplicationProvider
import com.example.data.SettingsStore
import com.example.data.model.UserLocation
import com.example.widget.AfaqWidget
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.TimeZone

/**
 * The widget on the home screens of different phone makers. What differs between Xiaomi / Poco /
 * Redmi (HyperOS), Samsung (One UI), Oppo / Realme (ColorOS), OnePlus (OxygenOS) and Pixel is the
 * size the launcher gives a widget cell, the screen density and the user's font size.
 * Each case picks the layout exactly like Android 12+ does (best size that fits), draws it, and
 * fails if any text is cut off or spills out of the widget.
 * Images + report: app/build/widget-devices/
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetDeviceMatrixTest {
  private val ctx: Context = ApplicationProvider.getApplicationContext()

  /** launcher name → widget sizes (dp) it gives for 2×2, 4×1, 4×2, 4×3, 4×4 */
  private val launchers = linkedMapOf(
    "xiaomi_hyperos" to listOf("2x2" to (164 to 168), "4x1" to (347 to 80), "4x2" to (347 to 168), "4x3" to (347 to 256), "4x4" to (347 to 344)),
    "samsung_oneui_4x5" to listOf("2x2" to (170 to 186), "4x1" to (348 to 90), "4x2" to (348 to 186), "4x3" to (348 to 282), "4x4" to (348 to 378)),
    "samsung_oneui_5x5" to listOf("2x2" to (134 to 170), "4x1" to (284 to 82), "4x2" to (284 to 170), "4x3" to (284 to 258), "4x4" to (284 to 346)),
    "oppo_realme_coloros" to listOf("2x2" to (158 to 160), "4x1" to (330 to 76), "4x2" to (330 to 160), "4x3" to (330 to 244), "4x4" to (330 to 328)),
    "oneplus_oxygenos" to listOf("2x2" to (170 to 176), "4x1" to (360 to 84), "4x2" to (360 to 176), "4x3" to (360 to 268), "4x4" to (360 to 360)),
    "pixel" to listOf("2x2" to (160 to 150), "4x1" to (338 to 70), "4x2" to (338 to 150), "4x3" to (338 to 230), "4x4" to (338 to 310)),
    "small_phone" to listOf("2x2" to (146 to 140), "4x1" to (300 to 66), "4x2" to (300 to 140), "4x3" to (300 to 214), "4x4" to (300 to 290)),
  )

  // Exercise the same size selection and typography that the launcher receives.
  private fun pick(wDp: Int, hDp: Int): Pair<String, () -> RemoteViews> =
    (if (hDp < 100) "clock_4x1" else "adaptive") to {
      // A long weekday and Hijri month previously clipped on narrow launchers.
      val date = java.util.Calendar.getInstance().apply { set(2026, java.util.Calendar.NOVEMBER, 26) }
      AfaqWidget.previewForSize(ctx, wDp, hDp, strip = hDp < 100, now = date)
    }

  private fun run(device: String, fontScale: Float, style: String = "glass") {
    TimeZone.setDefault(TimeZone.getTimeZone("Asia/Baghdad"))
    SettingsStore.saveLocation(ctx, UserLocation.DEFAULT)
    SettingsStore.setWidgetStyle(ctx, style)
    RuntimeEnvironment.setFontScale(fontScale)
    val d = ctx.resources.displayMetrics.density
    val problems = mutableListOf<String>()
    val dir = File("build/widget-devices").apply { mkdirs() }
    for (ar in listOf(true, false)) {
      SettingsStore.setArabic(ctx, ar)
      for ((launcher, oldSizes) in launchers) {
        val medium = oldSizes.first { it.first == "4x3" }.second
        val sizes = oldSizes.filterNot { it.first == "2x2" } + ("3x3" to ((medium.first * 0.73f).toInt() to medium.second))
        for ((cell, sz) in sizes) {
        val (wDp, hDp) = sz
        val (name, make) = pick(wDp, hDp)
        val w = (wDp * d).toInt(); val h = (hDp * d).toInt()
        val host = FrameLayout(ctx)
        val v = make().apply(ctx, host)
        host.addView(v)
        host.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        host.layout(0, 0, w, h)
        val tag = "${device}_fs${(fontScale * 100).toInt()}_${if (ar) "ar" else "en"}_${launcher}_$cell($name)"
        checkWidgetText(host, host, tag, problems)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(bmp).apply { drawColor(0xFF33475B.toInt()); host.draw(this) }
        File(dir, "$tag.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
        bmp.recycle()
        }
      }
    }
    File(dir, "report_${device}_fs${(fontScale * 100).toInt()}.txt").writeText(if (problems.isEmpty()) "OK\n" else problems.joinToString("\n"))
    assertTrue("Widget problems:\n" + problems.joinToString("\n"), problems.isEmpty())
  }

  // Xiaomi / Redmi / Poco (HyperOS): 393dp @ xxhdpi; users often raise font size
  @Config(sdk = [36], qualifiers = "w393dp-h873dp-xxhdpi") @Test fun xiaomi() = run("xiaomi", 1f)
  @Config(sdk = [36], qualifiers = "w393dp-h873dp-xxhdpi") @Test fun xiaomiBigFont() = run("xiaomi", 1.3f)
  @Config(sdk = [36], qualifiers = "w393dp-h873dp-xxhdpi") @Test fun xiaomiHugeFont() = run("xiaomi", 1.5f)
  // Samsung Galaxy (360dp default display size)
  @Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi") @Test fun samsung() = run("samsung", 1f)
  @Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi") @Test fun samsungBigFont() = run("samsung", 1.3f)
  // Oppo / Realme (ColorOS), lower density budget phones
  @Config(sdk = [36], qualifiers = "w360dp-h800dp-xhdpi") @Test fun realme() = run("realme", 1.15f)
  // OnePlus 12 (xxxhdpi)
  @Config(sdk = [36], qualifiers = "w412dp-h915dp-xxxhdpi") @Test fun onePlus() = run("oneplus", 1f)
  // small / old phone
  @Config(sdk = [36], qualifiers = "w320dp-h640dp-hdpi") @Test fun small() = run("small", 1.15f)
}

internal fun checkWidgetText(root: View, v: View, tag: String, out: MutableList<String>) {
    if (v.visibility != View.VISIBLE) return
    if (v is TextView && v.text.isNotEmpty() && v.width > 0) {
      val loc = IntArray(2); var x = 0; var y = 0; var p: View? = v
      while (p != null && p !== root) { x += p.left; y += p.top; p = p.parent as? View }
      val avail = v.width - v.totalPaddingLeft - v.totalPaddingRight
      val need = v.paint.measureText(v.text.toString())
      val name = runCatching { v.resources.getResourceEntryName(v.id) }.getOrDefault("?")
      val l = v.layout
      val ellipsized = l != null && (0 until l.lineCount).any { l.getEllipsisCount(it) > 0 }
      val lines = l?.lineCount ?: 1
      if (v.maxLines == 1 && need > avail + 1) out += "$tag: '$name' cut off (needs ${need.toInt()}px, has ${avail}px) text='${v.text}'"
      else if (ellipsized) out += "$tag: '$name' ellipsized text='${v.text}'"
      if (lines > 1 && l != null && l.height > v.height - v.totalPaddingTop - v.totalPaddingBottom + 2) out += "$tag: '$name' wraps & clipped vertically"
      val textH = (v.paint.fontMetrics.let { it.descent - it.ascent })
      if (v.height - v.totalPaddingTop - v.totalPaddingBottom + 2 < textH * 0.9f) out += "$tag: '$name' too short for its text (${v.height}px < ${textH.toInt()}px)"
      if (x < -1 || y < -1 || x + v.width > root.width + 1 || y + v.height > root.height + 1) out += "$tag: '$name' outside the widget"
    }
    if (v is ViewGroup) for (i in 0 until v.childCount) checkWidgetText(root, v.getChildAt(i), tag, out)
  }
