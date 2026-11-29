package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.example.data.SettingsStore
import com.example.widget.AfaqWidget
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w393dp-h873dp-xxhdpi")
class WidgetDesignTest {
  private val context: Context = ApplicationProvider.getApplicationContext()

  private fun render(width: Int, height: Int, tag: String): View {
    val density = context.resources.displayMetrics.density
    val host = FrameLayout(context)
    val content = AfaqWidget.previewForSize(context, width, height, strip = height < 100).apply(context, host)
    host.addView(content)
    val w = (width * density).toInt(); val h = (height * density).toInt()
    host.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
    host.layout(0, 0, w, h)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    Canvas(bitmap).apply { drawColor(0xFF33475B.toInt()); host.draw(this) }
    val directory = File("build/widget-redesign").apply { mkdirs() }
    File(directory, "$tag.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    bitmap.recycle()
    val problems = mutableListOf<String>()
    checkWidgetText(host, host, tag, problems)
    assertTrue(problems.joinToString("\n"), problems.isEmpty())
    return content
  }

  @Test fun appearanceOptionsAndLayouts() {
    SettingsStore.setArabic(context, true)
    SettingsStore.setWidgetClockBold(context, true)
    SettingsStore.setWidgetShowSunrise(context, false)
    SettingsStore.setWidgetOptions(context, "app", "app", true, true)
    SettingsStore.setWidgetStyle(context, "dark")
    val sizes = listOf("4x2" to (347 to 168), "4x3" to (347 to 256), "4x4" to (347 to 344),
      "3x3" to (250 to 256), "short_4x2" to (347 to 110), "4x1" to (347 to 80))
    for (center in listOf(false, true)) for (size in listOf("standard", "extra_large")) {
      SettingsStore.setWidgetClockCentered(context, center)
      SettingsStore.setWidgetClockSize(context, size)
      for ((name, bounds) in sizes) render(bounds.first, bounds.second, "ar_${name}_${if (center) "center" else "side"}_$size")
    }
    SettingsStore.setWidgetClockCentered(context, false)
    SettingsStore.setWidgetClockSize(context, "standard")
    val standard = render(347, 168, "standard_check").findViewById<TextView>(R.id.clock).textSize
    SettingsStore.setWidgetClockSize(context, "extra_large")
    val larger = render(347, 168, "larger_check").findViewById<TextView>(R.id.clock).textSize
    assertTrue("Clock size option must make the clock bigger", larger > standard + 2)
    SettingsStore.setWidgetClockCentered(context, true)
    val centered = render(347, 256, "center_check")
    val date = centered.findViewById<TextView>(R.id.date)
    val clock = centered.findViewById<TextView>(R.id.clock)
    fun top(view: View): Int { var y = view.top; var parent = view.parent; while (parent is View && parent !== centered) { y += parent.top; parent = parent.parent }; return y }
    assertTrue("Centered dates must be above the clock", top(date) < top(clock))
    SettingsStore.setArabic(context, false)
    SettingsStore.setWidgetShowSunrise(context, true)
    for ((name, bounds) in sizes) render(bounds.first, bounds.second, "en_six_${name}_center_xl")
    createOverview()
  }

  private fun createOverview() {
    val samples = listOf(
      "4x2 · Default" to "ar_4x2_side_standard", "4x2 · Centered / XL" to "ar_4x2_center_extra_large",
      "4x3 · Balanced grid" to "ar_4x3_side_standard", "3x3 · Centered / XL" to "ar_3x3_center_extra_large",
      "4x4 · Prayer rows" to "ar_4x4_side_standard", "4x4 · Centered / XL" to "ar_4x4_center_extra_large",
      "4x1 · Fixed clock" to "ar_4x1_side_standard", "Short 4x2 · Compact" to "ar_short_4x2_side_standard"
    )
    val directory = File("build/widget-redesign")
    val overview = Bitmap.createBitmap(1000, 1510, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(overview).apply { drawColor(0xFF263449.toInt()) }
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.WHITE; textSize = 20f; typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    var top = 20
    for (row in 0..3) {
      var rowHeight = 0
      for (column in 0..1) {
        val (title, file) = samples[row * 2 + column]
        canvas.drawText(title, (24 + column * 500).toFloat(), (top + 23).toFloat(), paint)
        val image = android.graphics.BitmapFactory.decodeFile(File(directory, "$file.png").path)
        val width = (image.width / context.resources.displayMetrics.density * 1.3f).toInt()
        val height = (image.height / context.resources.displayMetrics.density * 1.3f).toInt()
        val left = column * 500 + (500 - width) / 2
        canvas.drawBitmap(image, null, android.graphics.Rect(left, top + 36, left + width, top + 36 + height), null)
        image.recycle()
        rowHeight = maxOf(rowHeight, height)
      }
      top += rowHeight + 66
    }
    File(directory, "overview.png").outputStream().use { overview.compress(Bitmap.CompressFormat.PNG, 100, it) }
    overview.recycle()
  }

  @Test fun clockOptionsPersistAndInvalidSizesRecover() {
    SettingsStore.setWidgetClockSize(context, "large")
    SettingsStore.setWidgetClockBold(context, false)
    SettingsStore.setWidgetClockCentered(context, true)
    assertEquals("large", SettingsStore.widgetClockSize(context))
    assertFalse(SettingsStore.widgetClockBold(context))
    assertTrue(SettingsStore.widgetClockCentered(context))
    SettingsStore.setWidgetClockSize(context, "invalid")
    assertEquals("standard", SettingsStore.widgetClockSize(context))
  }

  @Test fun countdownCardUsesTheSameOuterInsetsAsThePrayerTiles() {
    SettingsStore.setWidgetClockCentered(context, false)
    SettingsStore.setWidgetShowSunrise(context, false)
    SettingsStore.setWidgetOptions(context, "app", "app", true, true)
    for (arabic in listOf(true, false)) for (clock in listOf("standard", "extra_large")) {
      SettingsStore.setArabic(context, arabic)
      SettingsStore.setWidgetClockSize(context, clock)
      for ((width, height) in listOf(347 to 168, 385 to 190, 347 to 256, 347 to 344)) {
        val tag = "insets_${width}_${height}_${arabic}_$clock"
        val root = render(width, height, tag) as ViewGroup
        fun bounds(id: Int): android.graphics.Rect {
          val view = root.findViewById<View>(id)
          return android.graphics.Rect(0, 0, view.width, view.height).also { root.offsetDescendantRectToMyCoords(view, it) }
        }
        val countdown = bounds(R.id.next_box)
        val isha = bounds(R.id.cell4)
        assertEquals("$tag: countdown is anchored to the top inset", root.paddingTop, countdown.top)
        assertEquals("$tag: top and right widget margins match", countdown.top, root.width - countdown.right)
        assertEquals("$tag: countdown and Isha use the same right edge", countdown.right, isha.right)
        assertEquals("$tag: top and bottom widget margins match", countdown.top, root.height - isha.bottom)
      }
    }
  }

  @Test fun prayerTilesFollowTheActualHeaderContentWithoutAnEmptyBand() {
    val density = context.resources.displayMetrics.density
    SettingsStore.setWidgetShowSunrise(context, false)
    for (arabic in listOf(true, false)) for (center in listOf(false, true)) {
      SettingsStore.setArabic(context, arabic)
      SettingsStore.setWidgetClockCentered(context, center)
      for (clock in listOf("standard", "extra_large")) for (dates in listOf(true, false)) {
        SettingsStore.setWidgetClockSize(context, clock)
        SettingsStore.setWidgetOptions(context, "app", "app", dates, dates)
        for ((width, height) in listOf(347 to 110, 347 to 168, 385 to 190, 347 to 230, 347 to 256, 347 to 344, 250 to 256)) {
          val tag = "content_gap_${width}_${height}_${arabic}_${center}_${clock}_$dates"
          val root = render(width, height, tag) as ViewGroup
          fun bounds(id: Int): android.graphics.Rect {
            val view = root.findViewById<View>(id)
            return android.graphics.Rect(0, 0, view.width, view.height).also { root.offsetDescendantRectToMyCoords(view, it) }
          }
          val contentBottom = maxOf(bounds(R.id.clock_group).bottom, bounds(R.id.next_box).bottom)
          val prayers = bounds(R.id.prayer_cells)
          val smallGap = height < 145 || (center && height < 210)
          val expectedGap = ((if (smallGap) 6 else 8) * density).toInt()
          assertEquals("$tag: only the intended gutter separates content and prayer tiles", expectedGap, prayers.top - contentBottom)
          assertEquals("$tag: remaining height belongs to prayer tiles, with no empty bottom band", root.height - root.paddingBottom, prayers.bottom)
          assertTrue("$tag: header leaves readable space for prayer tiles", prayers.height() >= 38 * density)
        }
      }
    }
  }
}
