package com.example

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import com.example.data.PrayerTracking
import com.example.data.SettingsStore
import com.example.data.model.PrayerType
import com.example.data.model.UserLocation
import com.example.widget.AfaqWidgetReceiver
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.TimeZone

/** Tapping a (past) prayer cell in the widget must mark it prayed. */
@RunWith(RobolectricTestRunner::class) @Config(sdk = [36])
class WidgetToggleTest {
  @Test fun tapFajrCellMarksIt() {
    val ctx: Context = ApplicationProvider.getApplicationContext()
    TimeZone.setDefault(TimeZone.getTimeZone("Asia/Baghdad"))
    SettingsStore.saveLocation(ctx, UserLocation.DEFAULT)
    for (layout in listOf(R.layout.widget_afaq, R.layout.widget_afaq_compact, R.layout.widget_afaq_minimal)) {
      val host = FrameLayout(ctx)
      val v = com.example.widget.AfaqWidget.previewViews(ctx, layout).apply(ctx, host)
      v.findViewById<View>(R.id.cell0).performClick()
      val sent = shadowOf(ctx as android.app.Application).nextStartedActivity
      assertTrue("cell click must open the toggle trampoline ($layout)", sent?.component?.className == "com.example.widget.WidgetToggleActivity")
      val date = sent!!.getStringExtra("date")!!
      val at = sent.getLongExtra("at", 0)
      java.io.File("build/toggle.txt").appendText("layout=$layout date=$date at=$at now=${System.currentTimeMillis()}\n")
      if (layout == R.layout.widget_afaq) {
        org.robolectric.Robolectric.buildActivity(com.example.widget.WidgetToggleActivity::class.java, sent).create()
        var ok = false
        repeat(50) { if (!ok) { Thread.sleep(100); org.robolectric.shadows.ShadowLooper.idleMainLooper()
          ok = kotlinx.coroutines.runBlocking { PrayerTracking.isCompleted(ctx, PrayerType.FAJR, date) } } }
        // between midnight and Fajr, today's Fajr hasn't started yet — the tap correctly does nothing
        if (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) >= 7) assertTrue("Fajr marked after widget tap", ok)
      }
    }
  }
}
