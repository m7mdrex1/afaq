package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.SettingsStore
import com.example.data.model.presetDhikrs
import com.example.notification.PrayerNotifications
import com.example.ui.viewmodel.NavTab

private data class Shortcut(val tab: NavTab, val label: Int, val icon: Int) {
  val action = "com.example.widget.OPEN_" + tab.name
}

private val shortcuts = listOf(
  Shortcut(NavTab.QIBLA, R.string.nav_qibla, R.drawable.widget_icon_qibla),
  Shortcut(NavTab.TASBIH, R.string.home_tasbih, R.drawable.widget_icon_tasbih),
  Shortcut(NavTab.DUAS, R.string.nav_athkar, R.drawable.widget_icon_athkar)
)

internal fun widgetDestination(action: String?): NavTab? = shortcuts.firstOrNull { it.action == action }?.tab

class WorshipShortcutsWidget : AppWidgetProvider() {
  override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
    if (ids.isEmpty()) return
    mgr.updateAppWidget(ids, views(context))
  }

  internal fun views(context: Context): RemoteViews {
    val ar = SettingsStore.isArabic(context)
    val localized = PrayerNotifications.langContext(context, ar)
    val cells = listOf(R.id.shortcut_qibla, R.id.shortcut_tasbih, R.id.shortcut_athkar)
    val order = if (ar) shortcuts.asReversed() else shortcuts
    return RemoteViews(context.packageName, R.layout.widget_shortcuts).apply {
      for ((cell, item) in cells.zip(order)) {
        setTextViewText(cell, localized.getString(item.label))
        setTextViewCompoundDrawables(cell, 0, item.icon, 0, 0)
        val launch = Intent(context, MainActivity::class.java).setAction(item.action)
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        setOnClickPendingIntent(cell, PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_IMMUTABLE))
      }
    }
  }
}

class DhikrCardWidget : AppWidgetProvider() {
  private fun prefs(context: Context) = context.getSharedPreferences("afaq_dhikr_widgets", Context.MODE_PRIVATE)

  internal fun views(context: Context, id: Int): RemoteViews {
    val ar = SettingsStore.isArabic(context)
    val localized = PrayerNotifications.langContext(context, ar)
    val index = prefs(context).getInt(id.toString(), 0).mod(presetDhikrs.size)
    val item = presetDhikrs[index]
    return RemoteViews(context.packageName, R.layout.widget_dhikr).apply {
      setTextViewText(R.id.dhikr_words, item.arabic)
      setTextViewText(R.id.dhikr_meaning, item.translation)
      setViewVisibility(R.id.dhikr_meaning, if (ar) View.GONE else View.VISIBLE)
      setTextViewText(R.id.dhikr_next, localized.getString(R.string.home_dhikr_next))
      val next = Intent(context, DhikrCardWidget::class.java).setAction(NEXT)
        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
      setOnClickPendingIntent(R.id.dhikr_next, PendingIntent.getBroadcast(context, id, next, PendingIntent.FLAG_IMMUTABLE))
    }
  }

  override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
    for (id in ids) mgr.updateAppWidget(id, views(context, id))
  }

  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != NEXT) {
      super.onReceive(context, intent)
      return
    }
    val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
    val mgr = AppWidgetManager.getInstance(context)
    if (id !in mgr.getAppWidgetIds(ComponentName(context, DhikrCardWidget::class.java))) return
    val store = prefs(context)
    val next = (store.getInt(id.toString(), 0) + 1).mod(presetDhikrs.size)
    store.edit().putInt(id.toString(), next).apply()
    mgr.updateAppWidget(id, views(context, id))
  }

  override fun onDeleted(context: Context, ids: IntArray) {
    val edit = prefs(context).edit()
    ids.forEach { edit.remove(it.toString()) }
    edit.apply()
  }

  private companion object { const val NEXT = "com.example.widget.NEXT_DHIKR" }
}

internal fun refreshWorshipWidgets(context: Context) {
  val mgr = AppWidgetManager.getInstance(context)
  for (provider in listOf(WorshipShortcutsWidget(), DhikrCardWidget())) {
    val ids = mgr.getAppWidgetIds(ComponentName(context, provider.javaClass))
    if (ids.isNotEmpty()) provider.onUpdate(context, mgr, ids)
  }
}
