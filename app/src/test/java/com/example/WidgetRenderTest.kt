package com.example

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.example.data.SettingsStore
import com.example.data.model.UserLocation
import com.example.widget.AfaqWidgetReceiver
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetRenderTest {
  private val ctx: Context = ApplicationProvider.getApplicationContext()

  private fun render(sdkWide: Boolean, name: String, w: Int, h: Int, ar: Boolean, layout: Int? = null) {
    TimeZone.setDefault(TimeZone.getTimeZone("Asia/Baghdad"))
    SettingsStore.saveLocation(ctx, UserLocation.DEFAULT)
    SettingsStore.setArabic(ctx, ar)
    val mgr = AppWidgetManager.getInstance(ctx)
    val id = shadowOf(mgr).createWidget(AfaqWidgetReceiver::class.java, R.layout.widget_afaq)
    AfaqWidgetReceiver().onUpdate(ctx, mgr, intArrayOf(id))
    val views = if (layout != null) com.example.widget.AfaqWidget.previewViews(ctx, layout).apply(ctx, FrameLayout(ctx))
      else if (sdkWide) com.example.widget.AfaqWidget.previewViews(ctx, R.layout.widget_afaq).apply(ctx, FrameLayout(ctx))
      else com.example.widget.AfaqWidget.previewViews(ctx, R.layout.widget_afaq_small).apply(ctx, FrameLayout(ctx))
    assertNotNull("widget must be drawn (no loading placeholder)", views)
    // Render the actual layout the launcher would show
    val host = FrameLayout(ctx)
    // Apply the same RemoteViews content onto a fresh inflate of the chosen size
    host.addView(views)
    host.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
    host.layout(0, 0, w, h)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    Canvas(bmp).apply { drawColor(0xFF6E7B8C.toInt()); host.draw(this) }
    File("build/widget-previews").mkdirs()
    File("build/widget-previews/$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    val texts = mutableListOf<String>()
    fun walk(v: View) { if (v.visibility != View.VISIBLE) return; if (v is android.widget.TextView) texts += v.text.toString(); if (v is android.view.ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i)) }
    walk(views)
    File("build/widget-previews/$name.txt").writeText(texts.joinToString(" | "))
    assertTrue(texts.any { it.contains(":") })
  }

  @Config(sdk = [36]) @Test fun wideArabic() = render(true, "wide_ar", 1000, 440, true)
  @Config(sdk = [36]) @Test fun wideEnglish() = render(true, "wide_en", 1000, 440, false)
  @Config(sdk = [36]) @Test fun largeArabic() = render(false, "large_ar", 600, 820, true, R.layout.widget_afaq_large)
  @Config(sdk = [36]) @Test fun compactSquare() = render(false, "small_square_ar", 500, 470, true, R.layout.widget_afaq_small)
  @Config(sdk = [36]) @Test fun stripBar() = render(false, "strip_ar", 1000, 230, true, R.layout.widget_afaq_strip)

  @Config(sdk = [28, 33, 36])
  @Test fun adaptiveClockInflatesWithLayoutGravity() {
    for (centered in listOf(false, true)) {
      SettingsStore.setWidgetClockCentered(ctx, centered)
      val view = com.example.widget.AfaqWidget.previewForSize(ctx, 330, 180).apply(ctx, FrameLayout(ctx))
      val expected = if (centered) Gravity.CENTER_HORIZONTAL else Gravity.START
      for (id in listOf(R.id.clock, R.id.clock_text)) {
        assertEquals(expected, view.findViewById<TextView>(id).gravity and Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK)
      }
    }
    val strip = com.example.widget.AfaqWidget.previewForSize(ctx, 330, 80, strip = true).apply(ctx, FrameLayout(ctx))
    assertNotNull(strip.findViewById<TextView>(R.id.clock))
  }
  @Config(sdk = [36]) @Test fun wideWithSunrise() {
    SettingsStore.setWidgetShowSunrise(ctx, true)
    render(true, "wide_sunrise_ar", 1000, 440, true)
    val txt = File("build/widget-previews/wide_sunrise_ar.txt").readText()
    assertTrue("sunrise cell: $txt", txt.contains("الشروق"))
    // the next prayer's cell must still be highlighted (blue) with sunrise on — v18 bug
    val bmp = android.graphics.BitmapFactory.decodeFile("build/widget-previews/wide_sunrise_ar.png")
    // The prayer row sits at the bottom; 75% height can be empty space on a tall host.
    val blue = (bmp.height * 2 / 3 until bmp.height step 4).any { y ->
      (0 until bmp.width step 8).any { x -> val c = bmp.getPixel(x, y)
        android.graphics.Color.blue(c) > 200 && android.graphics.Color.red(c) < 160 }
    }
    // Use the actual schedule rather than assuming Isha is always after 18:00.
    val now = java.util.Calendar.getInstance()
    val nextIsToday = com.example.data.calculator.PrayerTimeCalculator.calculateSchedule(
      UserLocation.DEFAULT, SettingsStore.loadSettings(ctx), now
    ).prayers.any { it.type.isObligatory && it.time.timeInMillis > now.timeInMillis }
    org.junit.Assert.assertEquals("next cell highlighted with sunrise when the next prayer is today", nextIsToday, blue)
    SettingsStore.setWidgetShowSunrise(ctx, false)
  }
  /** Xiaomi 17 Pro 4×2 ≈ 350×125 dp: every prayer time must be fully visible. */
  @Config(sdk = [36], qualifiers = "ar-rIQ-mdpi") @Test fun compactShortWide() {
    render(false, "compact_ar", 350, 125, true, R.layout.widget_afaq_compact)
    val host = FrameLayout(ctx)
    val v = com.example.widget.AfaqWidget.previewViews(ctx, R.layout.widget_afaq_compact).apply(ctx, host)
    host.addView(v)
    host.measure(View.MeasureSpec.makeMeasureSpec(350, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(125, View.MeasureSpec.EXACTLY))
    host.layout(0, 0, 350, 125)
    for (id in listOf(R.id.time0, R.id.time2, R.id.time4)) {
      val t = v.findViewById<View>(id); val loc = IntArray(2)
      var y = 0; var p: View? = t; while (p != null && p !== host) { y += p.top; p = p.parent as? View }
      assertTrue("time fully visible: bottom ${y + t.height}", t.height > 0 && y + t.height <= 125)
    }
  }
  /** Same original design, scaled for short 4×2 cells (Xiaomi 17T Pro ≈ 350×110 dp). */
  @Config(sdk = [36], qualifiers = "ar-rIQ-mdpi") @Test fun scaledOriginalShort() {
    TimeZone.setDefault(TimeZone.getTimeZone("Asia/Baghdad"))
    for ((h, sc) in listOf(110 to 0.62f, 130 to 0.72f, 190 to 1f)) {
      val host = FrameLayout(ctx)
      val v = com.example.widget.AfaqWidget.previewScaled(ctx, sc).apply(ctx, host)
      host.addView(v)
      host.measure(View.MeasureSpec.makeMeasureSpec(350, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
      host.layout(0, 0, 350, h)
      val bmp = android.graphics.Bitmap.createBitmap(350, h, android.graphics.Bitmap.Config.ARGB_8888)
      android.graphics.Canvas(bmp).apply { drawColor(0xFF6E7B8C.toInt()); host.draw(this) }
      File("build/widget-previews").mkdirs()
      File("build/widget-previews/scaled_$h.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
      for (id in listOf(R.id.time0, R.id.time4)) {
        val t = v.findViewById<View>(id)
        var y = 0; var p: View? = t; while (p != null && p !== host) { y += p.top; p = p.parent as? View }
        assertTrue("h=$h time visible bottom=${y + t.height}", t.height > 0 && y + t.height <= h)
      }
    }
  }
  @Config(sdk = [36]) @Test fun minimalWidget() {
    render(false, "minimal_ar", 1000, 230, true, R.layout.widget_afaq_minimal)
    val txt = File("build/widget-previews/minimal_ar.txt").readText()
    assertTrue("only prayer cells: $txt", txt.contains("الفجر") && !txt.contains("بعد"))
  }
  @Config(sdk = [36]) @Test fun englishNamesOnArabicApp() {
    SettingsStore.setWidgetNamesLang(ctx, "en")
    render(true, "wide_en_names", 1000, 440, true)
    val txt = File("build/widget-previews/wide_en_names.txt").readText()
    assertTrue("English names: $txt", txt.contains("Fajr") && txt.contains("Isha"))
    SettingsStore.setWidgetNamesLang(ctx, "app")
  }
  @Config(sdk = [36]) @Test fun styles() {
    for (st in listOf("glass", "blue", "black", "dark")) {
      SettingsStore.setWidgetStyle(ctx, st)
      render(true, "wide_style_$st", 1000, 440, true)
    }
  }
  @Config(sdk = [36]) @Test fun smallArabic() = render(false, "small_ar", 440, 440, true)
  @Config(sdk = [36]) @Test fun separateDateLanguages() {
    SettingsStore.setWidgetOptions(ctx, hijriLang = "ar", gregorianLang = "en", showHijri = true, showGregorian = true)
    render(true, "wide_mixed_dates", 1000, 480, false)
    val txt = File("build/widget-previews/wide_mixed_dates.txt").readText()
    assertTrue("Hijri in Arabic: $txt", txt.contains("هـ"))
    assertTrue("Gregorian in English: $txt", Regex("(Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday), ").containsMatchIn(txt))
    SettingsStore.setWidgetOptions(ctx, "app", "app", true, true)
  }
  /** Poco X8 Pro case: Arabic phone, default English digits, real 4×2 size (~385×190 dp). */
  @Config(sdk = [36], qualifiers = "ar-rIQ-mdpi") @Test fun arabicPhoneEnglishDigitsNoClipping() {
    SettingsStore.setWidgetDigits(ctx, "en")
    SettingsStore.setWidgetClockMode(ctx, "app") // custom-digits mode (default "system" follows the phone)
    render(true, "x8_ar_phone_en_digits", 385, 190, true)
    val txt = File("build/widget-previews/x8_ar_phone_en_digits.txt").readText()
    assertTrue("no Arabic-Indic digits anywhere by default: $txt", txt.none { it in '\u0660'..'\u0669' })
    // every prayer time fully inside the widget (not cut at the bottom)
    val host = FrameLayout(ctx)
    val v = com.example.widget.AfaqWidget.previewViews(ctx, R.layout.widget_afaq).apply(ctx, host)
    host.addView(v)
    host.measure(View.MeasureSpec.makeMeasureSpec(385, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(190, View.MeasureSpec.EXACTLY))
    host.layout(0, 0, 385, 190)
    for (id in listOf(R.id.time0, R.id.time2, R.id.time4)) {
      val t = v.findViewById<View>(id)
      val loc = IntArray(2); var y = 0; var p: View? = t
      while (p != null && p !== host) { y += p.top; p = p.parent as? View }
      assertTrue("prayer time clipped: bottom=${y + t.height} > 190", y + t.height <= 190 - 4)
    }
  }
  @Config(sdk = [36], qualifiers = "ar-rIQ") @Test fun arabicDigitsOption() {
    SettingsStore.setWidgetDigits(ctx, "ar")
    render(true, "ar_digits_option", 1000, 480, true)
    val txt = File("build/widget-previews/ar_digits_option.txt").readText()
    assertTrue("Arabic digits when chosen: $txt", txt.contains('\u0664'))
    SettingsStore.setWidgetDigits(ctx, "en")
  }
  @Config(sdk = [36], qualifiers = "ar-rIQ") @Test fun wideArabicPhone() = render(true, "wide_ar_phone", 1000, 480, true)
}
