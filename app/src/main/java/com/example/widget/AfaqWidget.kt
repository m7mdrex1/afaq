package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.SizeF
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.SettingsStore
import com.example.data.calculator.PrayerTimeCalculator
import com.example.data.model.PrayerType
import com.example.notification.PrayerNotifications
import java.util.Calendar
import kotlinx.coroutines.launch

/**
 * Afaq home-screen widget — classic RemoteViews (works on every launcher incl. HyperOS/MIUI,
 * no background jobs, draws instantly).
 *
 *  - Live countdown to the next prayer: a Chronometer in count-down mode, ticked by the launcher
 *    itself — the app does NOT need to run for it to count.
 *  - The five prayer times with the next one highlighted.
 *  - Refreshes itself exactly when the next prayer starts (one alarm), plus whenever the app
 *    reschedules (new day, settings/city change, reboot, time-zone change).
 */
object AfaqWidget {

  private const val RC_REFRESH = 1105

  private val CELLS = listOf(
    Triple(R.id.cell0, R.id.name0, R.id.time0),
    Triple(R.id.cell1, R.id.name1, R.id.time1),
    Triple(R.id.cell2, R.id.name2, R.id.time2),
    Triple(R.id.cell3, R.id.name3, R.id.time3),
    Triple(R.id.cell4, R.id.name4, R.id.time4),
    Triple(R.id.cell5, R.id.name5, R.id.time5),
  )

  private data class Entry(val type: PrayerType, val millis: Long, val label: String, val dateKey: String = "", val prayed: Boolean = false)
  private data class Snapshot(
    val ar: Boolean, val entries: List<Entry>, val next: Entry, val is24h: Boolean = false,
    val gregorian: String, val hijri: String, val compactHijri: String, val showGregorian: Boolean = true, val showHijri: Boolean = true,
    val arabicDigits: Boolean = false, val style: String = "dark", val clockMode: String = "system",
    val clockSize: String = "standard", val clockBold: Boolean = true, val centered: Boolean = false
  )

  /** Redraw every placed Afaq widget (cheap no-op when none is placed). */
  fun requestUpdate(context: Context) {
    val app = context.applicationContext
    val mgr = AppWidgetManager.getInstance(app) ?: return
    val ids = mgr.getAppWidgetIds(ComponentName(app, AfaqWidgetReceiver::class.java))
    val minimal = mgr.getAppWidgetIds(ComponentName(app, AfaqMinimalWidgetReceiver::class.java))
    val strip = mgr.getAppWidgetIds(ComponentName(app, AfaqClockStripWidgetReceiver::class.java))
    if (ids.isEmpty() && minimal.isEmpty() && strip.isEmpty()) { cancelRefresh(app); cancelTick(app); return }
    refresh(app, mgr, ids, minimal, strip)
    if (ids.isEmpty() && strip.isEmpty()) cancelTick(app)
  }

  internal fun updateStrip(context: Context, mgr: AppWidgetManager, ids: IntArray) =
    refresh(context, mgr, strip = ids)

  /** Minimal widget: only the prayer cells, next prayer highlighted — no clock, no countdown. */
  internal fun updateMinimal(context: Context, mgr: AppWidgetManager, ids: IntArray) =
    refresh(context, mgr, minimal = ids)

  internal fun update(context: Context, mgr: AppWidgetManager, ids: IntArray) =
    refresh(context, mgr, ids)

  private fun refresh(
    context: Context, mgr: AppWidgetManager,
    main: IntArray = intArrayOf(), minimal: IntArray = intArrayOf(), strip: IntArray = intArrayOf()
  ) {
    if (main.isEmpty() && minimal.isEmpty() && strip.isEmpty()) return
    val snap = try { snapshot(context) } catch (_: Exception) { null } ?: return
    for (id in main) {
      mgr.updateAppWidget(id, buildViews(context, snap, mgr.getAppWidgetOptions(id)))
    }
    for (id in minimal) mgr.updateAppWidget(id, views(context, snap, R.layout.widget_afaq_minimal))
    for (id in strip) mgr.updateAppWidget(id, buildViews(context, snap, mgr.getAppWidgetOptions(id), strip = true))
    scheduleRefresh(context, snap.next.millis + 1_500)
    if (main.isNotEmpty() || strip.isNotEmpty()) {
      if (usesLiveViews(snap)) cancelTick(context) else scheduleTick(context)
    }
  }

  // ---- per-minute refresh, only when the app draws the clock itself ----
  // RTC (NOT wakeup): never wakes the phone; if it's due while the screen is off it fires as soon
  // as the phone wakes, so the clock is right when you look at it — no battery cost while asleep.
  private const val RC_TICK = 1106

  private fun widgetAlarmIntent(context: Context, code: Int, flag: Int): PendingIntent? = PendingIntent.getBroadcast(
    context, code,
    Intent(context, AfaqWidgetReceiver::class.java).setAction(AfaqWidgetReceiver.ACTION_REFRESH),
    flag or PendingIntent.FLAG_IMMUTABLE
  )

  private fun scheduleTick(context: Context) {
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val next = (System.currentTimeMillis() / 60_000 + 1) * 60_000 + 200 // next minute boundary
    val pi = widgetAlarmIntent(context, RC_TICK, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
    try {
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
        am.setExact(AlarmManager.RTC, next, pi); return
      }
    } catch (_: SecurityException) { }
    am.setWindow(AlarmManager.RTC, next, 5_000, pi)
  }

  private fun cancelTick(context: Context) = cancelWidgetAlarm(context, RC_TICK)

  private fun snapshot(context: Context, now: Calendar = Calendar.getInstance()): Snapshot {
    val appAr = SettingsStore.isArabic(context)
    // prayer names language: follow the app, or forced Arabic / English (widget editor)
    val ar = when (SettingsStore.widgetNamesLang(context)) { "ar" -> true; "en" -> false; else -> appAr }
    val loc = SettingsStore.loadLocation(context)
    val settings = SettingsStore.loadSettings(context)
    val withSunrise = SettingsStore.widgetShowSunrise(context)
    fun entries(day: Calendar, sunrise: Boolean = false) = PrayerTimeCalculator.calculateSchedule(loc, settings, day).prayers
      .filter { it.type.isObligatory || (sunrise && it.type == PrayerType.SUNRISE) }
      .map {
        val key = com.example.notification.PrayerPlanner.dateKey(it.time.timeInMillis, com.example.notification.PrayerPlanner.zone(loc))
        Entry(it.type, it.time.timeInMillis / 60_000L * 60_000L, it.formatTime(settings.is24HourFormat, ar), key)
      }
      .let { list ->
        // prayed marks (tiny local DB read, off the main thread)
        val key = list.firstOrNull()?.dateKey ?: return@let list
        val done = try {
          kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
            com.example.data.PrayerTracking.completedOn(context, key)
          }
        } catch (_: Exception) { emptySet() } // a DB problem must never break the widget
        list.map { e -> e.copy(prayed = e.type in done) }
      }
    // Cells = the current PRAYER DAY (Fajr → next Fajr), so Isha can still be marked after
    // midnight and the marks reset at Fajr. The countdown always targets the next prayer.
    // Cells = today's calendar date, exactly like the app's Mawaqit page (v18: before, the cells
    // followed the "prayer day" and showed YESTERDAY's times between midnight and Fajr).
    val todayList = entries(now)
    val list = if (withSunrise) entries(now, sunrise = true) else todayList
    val next = todayList.firstOrNull { it.millis > now.timeInMillis }
      ?: entries((now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }).first()
    // Widget date language: follow the app, or forced Arabic / English (Settings → Widget)
    fun langIsAr(pref: String) = when (pref) { "ar" -> true; "en" -> false; else -> appAr }
    val gregAr = langIsAr(SettingsStore.widgetGregorianLang(context))
    val hijriAr = langIsAr(SettingsStore.widgetHijriLang(context))
    val today = now
    val gregorian = if (gregAr)
      java.text.SimpleDateFormat("EEEE، d MMMM", java.util.Locale.forLanguageTag("ar-IQ-u-nu-latn")).format(today.time)
    else java.text.SimpleDateFormat("EEEE, d MMMM", java.util.Locale.US).format(today.time)
    val h = com.example.data.calculator.HijriCalendarHelper.fromGregorian(today, settings.hijriAdjustmentDays)
    val hijri = PrayerNotifications.langContext(context, hijriAr).getString(
      R.string.widget_hijri_date, h.day.toString(), if (hijriAr) h.monthNameArabic else h.monthNameEnglish, h.year.toString())
    return Snapshot(ar, list, next, settings.is24HourFormat, gregorian, hijri,
      "${h.day}/${h.month}/${h.year} " + (if (hijriAr) "هـ" else "AH"),
      SettingsStore.widgetShowGregorian(context), SettingsStore.widgetShowHijri(context),
      SettingsStore.widgetDigits(context) == "ar", SettingsStore.widgetStyle(context),
      SettingsStore.widgetClockMode(context), SettingsStore.widgetClockSize(context),
      SettingsStore.widgetClockBold(context), SettingsStore.widgetClockCentered(context))
  }

  /** Generate layouts for the host's actual portrait/landscape bounds; live clocks stay native. */
  private fun buildViews(context: Context, s: Snapshot, options: Bundle?, strip: Boolean = false): RemoteViews {
    val width = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 300)?.takeIf { it > 0 } ?: 300
    val height = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, if (strip) 80 else 168)
      ?.takeIf { it > 0 } ?: if (strip) 80 else 168
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      @Suppress("DEPRECATION")
      val exact = options?.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
        .orEmpty().filter { it.width > 0 && it.height > 0 }.distinct().take(16)
      val sizes = exact.ifEmpty {
        val otherWidth = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, width)?.takeIf { it > 0 } ?: width
        val otherHeight = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, height)?.takeIf { it > 0 } ?: height
        listOf(SizeF(width.toFloat(), height.toFloat()), SizeF(otherWidth.toFloat(), otherHeight.toFloat())).distinct()
      }
      return RemoteViews(sizes.associateWith { adaptiveViews(context, s, it.width, it.height, strip) })
    }
    return adaptiveViews(context, s, width.toFloat(), height.toFloat(), strip)
  }

  /** Use the host's real bounds, rather than stretching the smallest matching template. */
  private fun adaptiveViews(context: Context, s: Snapshot, width: Float, height: Float, strip: Boolean = false): RemoteViews {
    val center = !strip && height >= 145f && (s.centered || width < 240f)
    val short = !strip && height < 145f
    val tall = !strip && height >= if (center) 330f else 280f
    val grid = !strip && !tall && height >= 210f
    val compactGrid = grid && height < 240f
    val layout = when {
      strip -> R.layout.widget_afaq_strip
      tall && center -> R.layout.widget_afaq_large_center
      tall -> R.layout.widget_afaq_large
      compactGrid && center -> R.layout.widget_afaq_grid_compact_center
      compactGrid -> R.layout.widget_afaq_grid_compact
      grid && center -> R.layout.widget_afaq_grid_center
      grid -> R.layout.widget_afaq_grid
      short -> R.layout.widget_afaq_compact
      center -> R.layout.widget_afaq_center
      else -> R.layout.widget_afaq
    }
    val v = views(context, s, layout)
    val pad = if (short || (center && !grid && !tall)) 8f else 12f
    val cellsHeight = if (short || center) 38f else 44f
    val headerHeight = when {
      strip -> height
      tall -> if (center) 128f else 92f
      grid -> (height - 2 * pad - 8f) * 1.3f / 2.3f
      else -> height - 2 * pad - cellsHeight - (if (short || center) 6f else 8f)
    }
    val dateLines = if (center) { if (s.showGregorian || s.showHijri) 1 else 0 }
      else (if (s.showGregorian && !short) 1 else 0) + (if (s.showHijri) 1 else 0)
    val clockWidth = if (center) width - 2 * pad else (width - 2 * pad - 8f) * 1.2f / 2.2f
    val requested = when (s.clockSize) { "large" -> 54f; "extra_large" -> 64f; else -> 44f }
    val clockSize = if (strip) (requested * 30f / 44f).coerceAtMost(36f)
      else minOf(requested, clockWidth / 2.85f, (headerHeight - dateLines * 14f - if (center) 30f else 2f) / 1.2f)
        .coerceAtLeast(22f)
    val dip = android.util.TypedValue.COMPLEX_UNIT_DIP
    for (id in intArrayOf(R.id.clock, R.id.clock_text)) {
      v.setTextViewTextSize(id, dip, clockSize)
    }
    val nextWidth = if (center) width - 2 * pad else (width - 2 * pad - 8f) / 2.2f - 16f
    val countdownSize = if (strip) 22f else if (center) 18f else (nextWidth / 4.5f).coerceIn(14f, 24f)
    for (id in intArrayOf(R.id.countdown, R.id.countdown_text)) v.setTextViewTextSize(id, dip, countdownSize)
    if (short) {
      v.setViewVisibility(R.id.date, android.view.View.GONE)
      v.setViewVisibility(R.id.next_time, android.view.View.GONE)
      val density = context.resources.displayMetrics.density
      v.setViewPadding(R.id.next_box, (4 * density).toInt(), (2 * density).toInt(), (4 * density).toInt(), (2 * density).toInt())
    }
    if ((strip && width <= 320f) || (width < 260f && s.showGregorian && s.showHijri)) {
      v.setTextViewText(R.id.hijri, digits(s.compactHijri, s))
      v.setContentDescription(R.id.hijri, digits(s.hijri, s))
    }
    if (!strip) {
      val count = s.entries.size.coerceAtLeast(5)
      val cellWidth = if (grid) (width - 2 * pad - 8f) / 3f else (width - 2 * pad - (count - 1) * 4f) / count
      val rowHeight = (height - 2 * pad - headerHeight - 8f - (count - 1) * 4f) / count
      val timeCap = when { compactGrid || short || (center && !grid && !tall) -> 13f; grid -> 17f; else -> 16f }
      val timeSize = if (tall) minOf(18f, (rowHeight - 4f) / 1.2f).coerceAtLeast(12f)
        else (cellWidth / 3f).coerceIn(9f, timeCap)
      for (cell in CELLS) v.setTextViewTextSize(cell.third, dip, timeSize)
    }
    return v
  }

  private fun hasCells(layout: Int) = layout in setOf(R.layout.widget_afaq, R.layout.widget_afaq_center,
    R.layout.widget_afaq_large, R.layout.widget_afaq_large_center, R.layout.widget_afaq_grid,
    R.layout.widget_afaq_grid_center, R.layout.widget_afaq_grid_compact, R.layout.widget_afaq_grid_compact_center,
    R.layout.widget_afaq_compact, R.layout.widget_afaq_minimal)

  internal fun previewViews(context: Context, layout: Int): RemoteViews = views(context, snapshot(context), layout)
  internal fun previewScaled(context: Context, scale: Float): RemoteViews =
    adaptiveViews(context, snapshot(context), 347f, 180f * scale)
  internal fun previewForSize(context: Context, width: Int, height: Int, strip: Boolean = false, now: Calendar = Calendar.getInstance()): RemoteViews =
    adaptiveViews(context, snapshot(context, now), width.toFloat(), height.toFloat(), strip)

  private fun views(context: Context, s: Snapshot, layout: Int): RemoteViews {
    val v = RemoteViews(context.packageName, layout)
    val nextName = PrayerNotifications.prayerName(context, s.next.type, s.ar, isFridayDhuhr(s.next))

    // Digits: English (0-9) by default, Arabic (٠-٩) if chosen in Settings → Widget.
    // The live TextClock/Chronometer are drawn by the launcher in the PHONE's digits (and HyperOS
    // overrides widget fonts), so they are used only when the phone's digits == the chosen digits.
    // Otherwise the app draws clock + countdown itself (refreshed every minute, see scheduleTick).
    val live = usesLiveViews(s)
    val base = SystemClock.elapsedRealtime() + (s.next.millis - System.currentTimeMillis())
    v.setChronometer(R.id.countdown, base, null, live)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) v.setChronometerCountDown(R.id.countdown, true)
    val clockFmt = if (s.is24h) "HH:mm" else "h:mm"
    fun clockText(text: String): CharSequence = if (!s.clockBold) text else android.text.SpannableString(text).apply {
      setSpan(android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
    v.setCharSequence(R.id.clock, "setFormat12Hour", clockText(clockFmt))
    v.setCharSequence(R.id.clock, "setFormat24Hour", clockText(clockFmt))
    val on = android.view.View.VISIBLE; val off = android.view.View.GONE
    v.setViewVisibility(R.id.clock, if (live) on else off)
    v.setViewVisibility(R.id.countdown, if (live) on else off)
    v.setViewVisibility(R.id.clock_text, if (live) off else on)
    v.setViewVisibility(R.id.countdown_text, if (live) off else on)
    if (!live) {
      val now = Calendar.getInstance()
      val clock = java.text.SimpleDateFormat(clockFmt, java.util.Locale.US).format(now.time)
      v.setTextViewText(R.id.clock_text, clockText(digits(clock, s)))
      val mins = ((s.next.millis - now.timeInMillis + 59_999) / 60_000).coerceAtLeast(0)
      v.setTextViewText(R.id.countdown_text, digits(String.format(java.util.Locale.US, "%d:%02d", mins / 60, mins % 60), s))
    }

    v.setTextViewText(R.id.next_time, digits(s.next.label, s))
    v.setTextViewText(R.id.next_label, PrayerNotifications.langContext(context, s.ar).getString(R.string.widget_next_in, nextName))
    // Dates (language chosen in Settings → Widget), refreshed at midnight by the scheduler.
    v.setTextViewText(R.id.date, digits(s.gregorian, s))
    v.setInt(R.id.widget_root, "setBackgroundResource", when (s.style) {
      "glass" -> R.drawable.widget_bg_glass
      "blue" -> R.drawable.widget_bg_blue
      "black" -> R.drawable.widget_bg_black
      else -> R.drawable.widget_bg
    })
    v.setViewVisibility(R.id.date, if (s.showGregorian && hasCells(layout) && layout != R.layout.widget_afaq_minimal && layout != R.layout.widget_afaq_compact) android.view.View.VISIBLE else android.view.View.GONE)
    // 2×2: no room for the year — "1 Jumada al-Ula" reads cleaner than a squeezed full date
    val hijriText = if (layout == R.layout.widget_afaq_small) s.hijri.replace(Regex("\\s*[0-9٠-٩]{4}.*$"), "") else s.hijri
    v.setTextViewText(R.id.hijri, digits(hijriText, s))
    v.setViewVisibility(R.id.hijri, if (s.showHijri) android.view.View.VISIBLE else android.view.View.GONE)
    if (layout == R.layout.widget_afaq_minimal) {
      for (id in intArrayOf(R.id.clock, R.id.clock_text, R.id.countdown, R.id.countdown_text, R.id.hijri, R.id.date, R.id.next_label, R.id.next_time))
        v.setViewVisibility(id, android.view.View.GONE)
    }
    if (hasCells(layout)) {
      v.setViewVisibility(R.id.cell5, if (s.entries.size > 5) android.view.View.VISIBLE else android.view.View.GONE)
      s.entries.take(6).forEachIndexed { i, e ->
        val (cell, name, time) = CELLS[i]
        val isNext = e.type == s.next.type && e.millis / 60_000L == s.next.millis / 60_000L
        val label = PrayerNotifications.prayerName(context, e.type, s.ar, isFridayDhuhr(e))
        v.setTextViewText(name, if (e.prayed) "✓ $label" else label)
        // Tap a prayer to mark / unmark it as prayed (works once its time has come)
        v.setOnClickPendingIntent(cell, toggleIntent(context, e, i))
        v.setTextViewText(time, digits(e.label.removeSuffix(" AM").removeSuffix(" PM").removeSuffix(" ص").removeSuffix(" م"), s))
        v.setInt(cell, "setBackgroundResource", when {
          isNext -> R.drawable.widget_cell_next
          e.prayed -> R.drawable.widget_cell_done
          else -> R.drawable.widget_cell
        })
        v.setTextColor(name, when {
          isNext -> 0xFFFFFFFF.toInt()
          e.prayed -> 0xFF34D399.toInt()
          else -> 0xFFB7C2D6.toInt()
        })
      }
    }

    val open = PendingIntent.getActivity(
      context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    v.setOnClickPendingIntent(R.id.widget_root, open)
    return v
  }

  // Tap = start a tiny invisible activity (not a broadcast): Xiaomi/HyperOS and other OEM
  // "autostart"/battery managers silently DROP broadcasts to an app whose process was killed,
  // but a user tap that opens an activity is always delivered.
  private fun toggleIntent(context: Context, e: Entry, index: Int): PendingIntent = PendingIntent.getActivity(
    context, 1200 + index,
    Intent(context, WidgetToggleActivity::class.java).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
      action = AfaqWidgetReceiver.ACTION_TOGGLE
      data = android.net.Uri.parse("afaq://widget/toggle/${e.dateKey}/${e.type.name}")
      putExtra("type", e.type.name); putExtra("date", e.dateKey); putExtra("at", e.millis)
    },
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
  )

  private fun systemUsesArabicDigits() = java.text.DecimalFormatSymbols.getInstance().zeroDigit != '0'
  /**
   * "system" (default): the clock/countdown are drawn by the LAUNCHER (TextClock/Chronometer) —
   * always exact, zero battery, never frozen even if Android kills or restricts Afaq.
   * Digits then follow the phone's number setting.
   * "app": Afaq draws them with the chosen digits, refreshed each minute by an alarm — can pause
   * when battery saving restricts the app, so it's opt-in.
   */
  private fun usesLiveViews(s: Snapshot) = s.clockMode != "app" || s.arabicDigits == systemUsesArabicDigits()

  /** 0-9 → ٠-٩ when Arabic digits are chosen; otherwise unchanged (our text is built with 0-9). */
  private fun digits(text: String, s: Snapshot): String =
    if (!s.arabicDigits) text else buildString { text.forEach { c -> append(if (c in '0'..'9') ('\u0660' + (c - '0')) else c) } }

  private fun isFridayDhuhr(e: Entry): Boolean {
    if (e.type != PrayerType.DHUHR) return false
    return Calendar.getInstance().apply { timeInMillis = e.millis }.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
  }

  // ---- one alarm at the next prayer to move the highlight / restart the countdown ----

  private fun scheduleRefresh(context: Context, at: Long) {
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pi = widgetAlarmIntent(context, RC_REFRESH, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
    try {
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
        am.setExact(AlarmManager.RTC, at, pi); return
      }
    } catch (_: SecurityException) { }
    am.set(AlarmManager.RTC, at, pi)
  }

  private fun cancelRefresh(context: Context) = cancelWidgetAlarm(context, RC_REFRESH)

  private fun cancelWidgetAlarm(context: Context, code: Int) {
    val pi = widgetAlarmIntent(context, code, PendingIntent.FLAG_NO_CREATE) ?: return
    (context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.cancel(pi)
    pi.cancel()
  }
}

class AfaqWidgetReceiver : AppWidgetProvider() {
  companion object {
    const val ACTION_REFRESH = "com.example.widget.REFRESH"
    const val ACTION_TOGGLE = "com.example.widget.TOGGLE_PRAYED"
  }

  override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) =
    AfaqWidget.update(context, mgr, ids)

  override fun onAppWidgetOptionsChanged(context: Context, mgr: AppWidgetManager, id: Int, newOptions: Bundle) =
    AfaqWidget.update(context, mgr, intArrayOf(id))

  override fun onReceive(context: Context, intent: Intent) {
    when (intent.action) {
      ACTION_REFRESH -> AfaqWidget.requestUpdate(context)
      ACTION_TOGGLE -> {
        if (com.example.data.WomenMode.isActive(context)) {
          context.startActivity(Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
          return
        }
        val type = PrayerType.entries.firstOrNull { it.name == intent.getStringExtra("type") } ?: return
        if (!type.isObligatory) return // sunrise cell: nothing to mark
        val date = intent.getStringExtra("date") ?: return
        if (intent.getLongExtra("at", Long.MAX_VALUE) > System.currentTimeMillis()) return // not yet time
        val pending = goAsync()
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
          try {
            val nowPrayed = com.example.data.PrayerTracking.toggle(context, type, date)
            if (nowPrayed) com.example.notification.PrayerReminderReceiver.dismissReminderFor(context, type, date)
            AfaqWidget.requestUpdate(context)
          } finally { pending.finish() }
        }
      }
      else -> super.onReceive(context, intent)
    }
  }
}

/** Second widget ("Afaq – minimal"): prayer times only, next prayer highlighted. */
class AfaqMinimalWidgetReceiver : AppWidgetProvider() {
  override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) =
    AfaqWidget.updateMinimal(context, mgr, ids)
  override fun onAppWidgetOptionsChanged(context: Context, mgr: AppWidgetManager, id: Int, newOptions: Bundle) =
    AfaqWidget.updateMinimal(context, mgr, intArrayOf(id))
}

/** The approved clock/countdown strip has a fixed 4×1 home-screen footprint. */
class AfaqClockStripWidgetReceiver : AppWidgetProvider() {
  override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) =
    AfaqWidget.updateStrip(context, mgr, ids)
  override fun onAppWidgetOptionsChanged(context: Context, mgr: AppWidgetManager, id: Int, newOptions: Bundle) =
    AfaqWidget.updateStrip(context, mgr, intArrayOf(id))
}

/** Invisible trampoline for a widget cell tap: toggles the prayed mark, refreshes widgets, closes. */
class WidgetToggleActivity : android.app.Activity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val i = intent
    val type = PrayerType.entries.firstOrNull { it.name == i?.getStringExtra("type") }
    val date = i?.getStringExtra("date")
    val at = i?.getLongExtra("at", Long.MAX_VALUE) ?: Long.MAX_VALUE
    val app = applicationContext
    if (com.example.data.WomenMode.isActive(app)) {
      startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      finish()
      return
    }
    if (type != null && type.isObligatory && date != null && at <= System.currentTimeMillis()) {
      kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO).launch {
        try {
          val nowPrayed = com.example.data.PrayerTracking.toggle(app, type, date)
          if (nowPrayed) com.example.notification.PrayerReminderReceiver.dismissReminderFor(app, type, date)
          AfaqWidget.requestUpdate(app)
        } catch (_: Exception) { }
      }
    }
    finish()
    @Suppress("DEPRECATION") overridePendingTransition(0, 0)
  }
}
