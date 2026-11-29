package com.example

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.example.data.SettingsStore
import com.example.data.model.presetDhikrs
import com.example.ui.viewmodel.NavTab
import com.example.widget.DhikrCardWidget
import com.example.widget.WorshipShortcutsWidget
import com.example.widget.widgetDestination
import java.io.File
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28, 36], qualifiers = "en-w360dp-h800dp-xhdpi")
class WorshipWidgetTest {
  private val app = ApplicationProvider.getApplicationContext<Application>()

  private fun render(views: RemoteViews, width: Int, height: Int, name: String): View {
    val host = FrameLayout(app)
    val view = views.apply(app, host)
    host.addView(view)
    val d = app.resources.displayMetrics.density
    fun exact(dp: Int) = View.MeasureSpec.makeMeasureSpec((dp * d).toInt(), View.MeasureSpec.EXACTLY)
    host.measure(exact(width), exact(height))
    host.layout(0, 0, host.measuredWidth, host.measuredHeight)
    val image = Bitmap.createBitmap(host.width, host.height, Bitmap.Config.ARGB_8888)
    host.draw(Canvas(image))
    val directory = File("build/worship-widgets").apply { mkdirs() }
    File(directory, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    return view
  }

  @Test fun shortcutsRespectAppLanguageAndOpenTheRightScreen() {
    RuntimeEnvironment.setFontScale(1.3f)
    for (ar in listOf(false, true)) {
      SettingsStore.setArabic(app, ar)
      val view = render(WorshipShortcutsWidget().views(app), 200, 64, "shortcuts_$ar")
      val order = listOf(NavTab.QIBLA, NavTab.TASBIH, NavTab.DUAS)
      val ids = listOf(R.id.shortcut_qibla, R.id.shortcut_tasbih, R.id.shortcut_athkar)
      ids.zip(if (ar) order.reversed() else order).forEach { (id, expected) ->
        view.findViewById<View>(id).performClick()
        val intent = shadowOf(app).nextStartedActivity
        assertEquals(MainActivity::class.java.name, intent.component?.className)
        assertEquals(expected, widgetDestination(intent.action))
      }
    }
  }

  @Test fun dhikrCyclesIndependentlyAndFitsInBothLanguages() {
    RuntimeEnvironment.setFontScale(1.3f)
    val mgr = AppWidgetManager.getInstance(app)
    val receiver = DhikrCardWidget()
    val provider = ComponentName(app, DhikrCardWidget::class.java)
    val id = 41
    shadowOf(mgr).bindAppWidgetId(id, provider)
    shadowOf(mgr).bindAppWidgetId(42, provider)
    for (ar in listOf(false, true)) {
      SettingsStore.setArabic(app, ar)
      for ((index, phrase) in presetDhikrs.withIndex()) {
        val view = render(receiver.views(app, id), 250, 142, "dhikr_${ar}_$index")
        val words = view.findViewById<TextView>(R.id.dhikr_words)
        assertEquals(phrase.arabic, words.text.toString())
        val meaning = view.findViewById<TextView>(R.id.dhikr_meaning)
        assertEquals(if (ar) View.GONE else View.VISIBLE, meaning.visibility)
        assertTrue(words.layout.height <= words.height)
        if (!ar) assertTrue(meaning.layout.height <= meaning.height)
        assertTrue(view.findViewById<View>(R.id.dhikr_next).performClick())
        receiver.onReceive(app, shadowOf(app).broadcastIntents.last())
      }
    }
    assertEquals(presetDhikrs.first().arabic, receiver.views(app, 42).apply(app, FrameLayout(app)).findViewById<TextView>(R.id.dhikr_words).text)
    receiver.onDeleted(app, intArrayOf(id))
    assertFalse(app.getSharedPreferences("afaq_dhikr_widgets", Context.MODE_PRIVATE).contains(id.toString()))
  }
}
